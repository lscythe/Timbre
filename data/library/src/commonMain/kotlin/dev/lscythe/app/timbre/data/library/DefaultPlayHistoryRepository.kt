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
import dev.lscythe.app.timbre.core.common.AppDispatchers
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.database.TimbreDatabase
import dev.lscythe.app.timbre.core.model.PlayEvent
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.domain.library.PlayHistoryRepository
import dev.lscythe.app.timbre.domain.library.TrackPlayAggregate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class DefaultPlayHistoryRepository(
    database: TimbreDatabase,
    private val dispatchers: AppDispatchers,
) : PlayHistoryRepository {
    private val queries = database.timbreDatabaseQueries

    override suspend fun recordPlayEvent(event: PlayEvent): Either<AppError.Storage, Unit> =
        withContext(dispatchers.io) {
            Either.catch {
                    queries.transaction {
                        queries.insertPlayEvent(
                            track_id = event.trackId.value,
                            source_id = event.sourceId.value,
                            started_at = event.startedAtEpochMs,
                            played_duration_ms = event.playedDurationMs,
                            is_completed = if (event.isCompleted) SQLITE_TRUE else SQLITE_FALSE,
                            is_skipped = if (event.isSkipped) SQLITE_TRUE else SQLITE_FALSE,
                        )
                    }
                }
                .mapLeft { throwable ->
                    AppError.Storage.DatabaseFailure(
                        message = "Failed to record play event for track '${event.trackId.value}'",
                        cause = throwable,
                    )
                }
        }

    override fun observeRecentPlayEvents(limit: Long): Flow<List<PlayEvent>> =
        queries
            .selectRecentPlayEvents(limit)
            .asFlow()
            .mapToList(dispatchers.io)
            .map { rows ->
                rows.map { row ->
                    PlayEvent(
                        id = row.id,
                        trackId = TrackId(row.track_id),
                        sourceId = SourceId(row.source_id),
                        startedAtEpochMs = row.started_at,
                        playedDurationMs = row.played_duration_ms,
                        isCompleted = row.is_completed != SQLITE_FALSE,
                        isSkipped = row.is_skipped != SQLITE_FALSE,
                    )
                }
            }
            .flowOn(dispatchers.default)

    override fun observeTrackPlayAggregates(
        recentCutoffEpochMs: Long,
        beforeDayStartEpochMs: Long,
    ): Flow<List<TrackPlayAggregate>> =
        queries
            .selectTrackPlayAggregates(
                recent_cutoff = recentCutoffEpochMs,
                before_day_start = beforeDayStartEpochMs,
            )
            .asFlow()
            .mapToList(dispatchers.io)
            .map { rows ->
                rows.map { row ->
                    TrackPlayAggregate(
                        trackId = TrackId(row.track_id),
                        totalPlays = row.total_plays.toInt(),
                        nonSkippedPlays = row.non_skipped_plays.toInt(),
                        recentNonSkippedPlays = row.recent_non_skipped_plays.toInt(),
                        playsBeforeDayStart = row.plays_before_day_start.toInt(),
                        lastNonSkippedAtEpochMs = row.last_non_skipped_at,
                    )
                }
            }
            .flowOn(dispatchers.default)

    override suspend fun clearPlayHistory(): Either<AppError.Storage, Unit> =
        withContext(dispatchers.io) {
            Either.catch { queries.transaction { queries.clearPlayHistory() } }
                .mapLeft { throwable ->
                    AppError.Storage.DatabaseFailure(
                        message = "Failed to clear play history",
                        cause = throwable,
                    )
                }
        }

    private companion object {
        const val SQLITE_FALSE = 0L
        const val SQLITE_TRUE = 1L
    }
}
