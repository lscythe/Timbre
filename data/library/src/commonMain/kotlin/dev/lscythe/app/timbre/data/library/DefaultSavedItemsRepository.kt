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
import dev.lscythe.app.timbre.core.model.AlbumId
import dev.lscythe.app.timbre.core.model.ArtistId
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.domain.library.SavedItemsRepository
import kotlin.time.Clock
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class DefaultSavedItemsRepository(
    database: TimbreDatabase,
    private val dispatchers: AppDispatchers,
    private val clockEpochMs: () -> Long = { Clock.System.now().toEpochMilliseconds() },
) : SavedItemsRepository {
    private val queries = database.timbreDatabaseQueries

    override fun observeSavedAlbumIds(): Flow<Set<AlbumId>> =
        observeIds(SavedItemKind.ALBUM, ::AlbumId)

    override fun observeFollowedArtistIds(): Flow<Set<ArtistId>> =
        observeIds(SavedItemKind.ARTIST, ::ArtistId)

    override fun observePinnedTrackIds(): Flow<Set<TrackId>> =
        observeIds(SavedItemKind.PINNED_TRACK, ::TrackId)

    override suspend fun toggleSavedAlbum(albumId: AlbumId): Either<AppError.Storage, Boolean> =
        toggle(SavedItemKind.ALBUM, albumId.value)

    override suspend fun toggleFollowedArtist(
        artistId: ArtistId,
    ): Either<AppError.Storage, Boolean> = toggle(SavedItemKind.ARTIST, artistId.value)

    override suspend fun togglePinnedTrack(trackId: TrackId): Either<AppError.Storage, Boolean> =
        toggle(SavedItemKind.PINNED_TRACK, trackId.value)

    private fun <T> observeIds(kind: SavedItemKind, toId: (String) -> T): Flow<Set<T>> =
        queries
            .selectSavedItemIds(kind.name)
            .asFlow()
            .mapToList(dispatchers.io)
            .map<List<String>, Set<T>> { ids -> ids.mapTo(LinkedHashSet(), toId) }
            .flowOn(dispatchers.default)

    private suspend fun toggle(
        kind: SavedItemKind,
        itemId: String,
    ): Either<AppError.Storage, Boolean> =
        withContext(dispatchers.io) {
            Either.catch {
                    queries.transactionWithResult {
                        val isSaved = queries.countSavedItem(kind.name, itemId).executeAsOne() > 0
                        if (isSaved) {
                            queries.deleteSavedItem(kind.name, itemId)
                        } else {
                            queries.insertSavedItem(kind.name, itemId, clockEpochMs())
                        }
                        !isSaved
                    }
                }
                .mapLeft { throwable ->
                    AppError.Storage.DatabaseFailure(
                        message = "Failed to update saved ${kind.name.lowercase()}",
                        cause = throwable,
                    )
                }
        }

    private enum class SavedItemKind {
        ALBUM,
        ARTIST,
        PINNED_TRACK,
    }
}
