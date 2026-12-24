/*
 * Copyright (C) 2026 Lscythe
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package dev.lscythe.app.timbre.data.library

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import arrow.core.Either
import arrow.core.getOrElse
import dev.lscythe.app.timbre.core.common.AppDispatchers
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.database.TimbreDatabase
import dev.lscythe.app.timbre.core.database.Track as DbTrack
import dev.lscythe.app.timbre.core.database.Track_source as DbTrackSource
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.domain.library.PossibleDuplicate
import dev.lscythe.app.timbre.domain.library.TrackMergeRepository
import dev.lscythe.app.timbre.domain.library.TrackMergeResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext

class DefaultTrackMergeRepository(
    database: TimbreDatabase,
    private val dispatchers: AppDispatchers,
    private val providerOrder: suspend () -> List<SourceId> = { emptyList() },
) : TrackMergeRepository {
    private val queries = database.timbreDatabaseQueries

    override fun observePossibleDuplicates(): Flow<List<PossibleDuplicate>> =
        combine(
                observeHydratedTracks(
                    queries = queries,
                    dispatchers = dispatchers,
                    trackRowsFlow = queries.selectAllTracks().asFlow().mapToList(dispatchers.io),
                ),
                queries.selectDuplicateCandidates().asFlow().mapToList(dispatchers.io),
                queries.selectAllTrackDistinctPairs().asFlow().mapToList(dispatchers.io),
                PossibleDuplicateFinder::find,
            )
            .flowOn(dispatchers.default)

    override suspend fun mergeTracks(
        first: TrackId,
        second: TrackId,
    ): Either<AppError.Storage, TrackMergeResult> {
        val order = Either.catch { providerOrder() }.getOrElse { emptyList() }
        return inTransaction("Failed to merge '${first.value}' with '${second.value}'") {
            mergeTracksInTransaction(first.value, second.value, order)
        }
    }

    override suspend fun unmergeSource(
        trackId: TrackId,
        sourceId: SourceId,
    ): Either<AppError.Storage, TrackId?> =
        inTransaction("Failed to unmerge '${sourceId.value}' from '${trackId.value}'") {
            unmergeSourceInTransaction(trackId.value, sourceId.value)?.let(::TrackId)
        }

    override suspend fun dismissPossibleDuplicate(
        first: TrackId,
        second: TrackId,
    ): Either<AppError.Storage, Unit> =
        inTransaction("Failed to dismiss '${first.value}' and '${second.value}'") {
            insertDistinctPair(first.value, second.value)
        }

    private suspend fun <T> inTransaction(
        failureMessage: String,
        block: () -> T,
    ): Either<AppError.Storage, T> =
        withContext(dispatchers.io) {
            Either.catch { queries.transactionWithResult { block() } }
                .mapLeft { throwable ->
                    AppError.Storage.DatabaseFailure(message = failureMessage, cause = throwable)
                }
        }

    private fun mergeTracksInTransaction(
        firstId: String,
        secondId: String,
        order: List<SourceId>,
    ): TrackMergeResult {
        val first = queries.selectTrackById(firstId).executeAsOneOrNull()
        val second = queries.selectTrackById(secondId).executeAsOneOrNull()
        if (firstId == secondId || first == null || second == null) {
            return TrackMergeResult.Unchanged
        }
        val sources =
            queries.selectTrackSourcesByTrackId(firstId).executeAsList() to
                queries.selectTrackSourcesByTrackId(secondId).executeAsList()
        if (sources.first.sharesSourceWith(sources.second)) return TrackMergeResult.SharesSource

        val survivor = olderOf(first, second)
        val loser = if (survivor === first) second else first
        (sources.first + sources.second).forEach { source ->
            queries.upsertTrackLink(source.source_id, source.provider_track_id, survivor.id)
        }
        val orphans = OrphanPruner(queries)
        TrackMerger.merge(
            queries,
            SourceRanking(queries, order),
            winnerId = survivor.id,
            loserId = loser.id,
        )
        orphans.prune()
        rebuildSearchIndex()
        return TrackMergeResult.Merged(TrackId(survivor.id))
    }

    private fun unmergeSourceInTransaction(trackId: String, sourceId: String): String? {
        val sources = queries.selectTrackSourcesByTrackId(trackId).executeAsList()
        val moving = sources.filter { source -> source.source_id == sourceId }
        if (moving.isEmpty() || moving.size == sources.size) return null

        val newTrackId =
            SourceTrackIds.firstFree(
                queries,
                SourceTrackIds.forSourceTrack(sourceId, moving.first().provider_track_id),
            )
        TrackSplitter.split(queries, trackId, newTrackId, sourceId)
        moving.forEach { source ->
            queries.upsertTrackLink(source.source_id, source.provider_track_id, null)
        }
        insertDistinctPair(trackId, newTrackId)
        rebuildSearchIndex()
        return newTrackId
    }

    private fun insertDistinctPair(first: String, second: String) {
        val (lower, higher) = orderedTrackPair(first, second)
        queries.insertTrackDistinctPair(first_track_id = lower, second_track_id = higher)
    }

    private fun rebuildSearchIndex() {
        queries.clearTrackFts()
        queries.rebuildTrackFts()
    }

    private fun olderOf(first: DbTrack, second: DbTrack): DbTrack =
        if (compareValuesBy(first, second, DbTrack::added_at, DbTrack::id) <= 0) first else second

    private fun List<DbTrackSource>.sharesSourceWith(other: List<DbTrackSource>): Boolean {
        val otherSourceIds = other.mapTo(HashSet(), DbTrackSource::source_id)
        return any { source -> source.source_id in otherSourceIds }
    }
}
