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

import arrow.core.Either
import arrow.core.left
import arrow.core.raise.either
import arrow.core.right
import dev.lscythe.app.timbre.core.common.AppDispatchers
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.database.TimbreDatabase
import dev.lscythe.app.timbre.core.model.PlaylistId
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.domain.library.PlaylistRepository
import kotlin.time.Clock
import kotlinx.coroutines.withContext

class DefaultPlaylistRepository(
    database: TimbreDatabase,
    private val dispatchers: AppDispatchers,
    private val clockEpochMs: () -> Long = { Clock.System.now().toEpochMilliseconds() },
) : PlaylistRepository {
    private val queries = database.timbreDatabaseQueries

    override suspend fun createPlaylist(
        name: String,
        description: String?,
        artworkUri: String?,
        primaryGenre: String?,
        subgenre: String?,
    ): Either<AppError.Storage, PlaylistId> {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) {
            return AppError.Storage.DatabaseFailure("Playlist name cannot be blank").left()
        }
        val now = clockEpochMs()
        val id = PlaylistId("pl_${now}_${cleanName.lowercase().hashCode().toUInt()}")
        return withContext(dispatchers.io) {
            Either.catch {
                    queries.upsertPlaylist(
                        id = id.value,
                        name = cleanName,
                        description = description?.trim()?.takeIf(String::isNotEmpty),
                        artwork_uri = artworkUri?.trim()?.takeIf(String::isNotEmpty),
                        primary_genre = primaryGenre?.trim()?.takeIf(String::isNotEmpty),
                        subgenre = subgenre?.trim()?.takeIf(String::isNotEmpty),
                        is_smart = 0L,
                        created_at = now,
                        updated_at = now,
                    )
                    id
                }
                .mapLeft { throwable ->
                    AppError.Storage.DatabaseFailure(
                        message = "Failed to create playlist '$cleanName'",
                        cause = throwable,
                    )
                }
        }
    }

    override suspend fun createPlaylistWithTracks(
        name: String,
        trackIds: List<TrackId>,
        description: String?,
        artworkUri: String?,
        primaryGenre: String?,
        subgenre: String?,
    ): Either<AppError.Storage, PlaylistId> = either {
        val playlistId =
            createPlaylist(name, description, artworkUri, primaryGenre, subgenre).bind()
        addTracksToPlaylist(playlistId, trackIds)
            .onLeft { deletePlaylist(playlistId) }
            .map { playlistId }
            .bind()
    }

    override suspend fun updatePlaylist(
        playlistId: PlaylistId,
        name: String,
        description: String?,
        artworkUri: String?,
        primaryGenre: String?,
        subgenre: String?,
    ): Either<AppError.Storage, Unit> {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) {
            return AppError.Storage.DatabaseFailure("Playlist name cannot be blank").left()
        }
        val now = clockEpochMs()
        return withContext(dispatchers.io) {
            Either.catch {
                    queries.transaction {
                        queries.updatePlaylistMetadata(
                            name = cleanName,
                            description = description?.trim()?.takeIf(String::isNotEmpty),
                            artwork_uri = artworkUri?.trim()?.takeIf(String::isNotEmpty),
                            primary_genre = primaryGenre?.trim()?.takeIf(String::isNotEmpty),
                            subgenre = subgenre?.trim()?.takeIf(String::isNotEmpty),
                            updated_at = now,
                            id = playlistId.value,
                        )
                        queries.detachImportedPlaylist(playlistId.value)
                    }
                }
                .map {}
                .mapLeft { throwable ->
                    AppError.Storage.DatabaseFailure(
                        message = "Failed to update playlist '${playlistId.value}'",
                        cause = throwable,
                    )
                }
        }
    }

    override suspend fun addTracksToPlaylist(
        playlistId: PlaylistId,
        trackIds: List<TrackId>,
    ): Either<AppError.Storage, Int> {
        if (trackIds.isEmpty()) return 0.right()
        val now = clockEpochMs()
        return withContext(dispatchers.io) {
            Either.catch {
                    queries.transactionWithResult {
                        val existing =
                            queries
                                .selectTrackIdsByPlaylistId(playlistId.value)
                                .executeAsList()
                                .toSet()
                        val toAdd = trackIds.distinct().filterNot { id -> id.value in existing }
                        var nextPos =
                            queries
                                .selectMaxPlaylistTrackPosition(playlistId.value)
                                .executeAsOne() + 1L
                        toAdd.forEach { trackId ->
                            queries.insertPlaylistTrack(
                                playlist_id = playlistId.value,
                                track_id = trackId.value,
                                position = nextPos,
                                added_at = now,
                            )
                            nextPos += 1L
                        }
                        queries.detachImportedPlaylist(playlistId.value)
                        toAdd.size
                    }
                }
                .mapLeft { throwable ->
                    AppError.Storage.DatabaseFailure(
                        message = "Failed to add tracks to playlist '${playlistId.value}'",
                        cause = throwable,
                    )
                }
        }
    }

    override suspend fun removeTrackFromPlaylist(
        playlistId: PlaylistId,
        trackId: TrackId,
    ): Either<AppError.Storage, Unit> =
        withContext(dispatchers.io) {
            Either.catch {
                    queries.transaction {
                        queries.deletePlaylistTrack(
                            playlist_id = playlistId.value,
                            track_id = trackId.value,
                        )
                        queries.detachImportedPlaylist(playlistId.value)
                    }
                }
                .map {}
                .mapLeft { throwable ->
                    AppError.Storage.DatabaseFailure(
                        message = "Failed to remove track from playlist '${playlistId.value}'",
                        cause = throwable,
                    )
                }
        }

    override suspend fun reorderPlaylistTracks(
        playlistId: PlaylistId,
        orderedTrackIds: List<TrackId>,
    ): Either<AppError.Storage, Unit> {
        if (orderedTrackIds.isEmpty()) return Unit.right()
        return withContext(dispatchers.io) {
            Either.catch {
                    queries.transaction {
                        orderedTrackIds.forEachIndexed { index, trackId ->
                            queries.updatePlaylistTrackPosition(
                                position = index.toLong(),
                                playlist_id = playlistId.value,
                                track_id = trackId.value,
                            )
                        }
                        queries.detachImportedPlaylist(playlistId.value)
                    }
                }
                .mapLeft { throwable ->
                    AppError.Storage.DatabaseFailure(
                        message = "Failed to reorder tracks in playlist '${playlistId.value}'",
                        cause = throwable,
                    )
                }
        }
    }

    override suspend fun deletePlaylist(playlistId: PlaylistId): Either<AppError.Storage, Unit> =
        withContext(dispatchers.io) {
            Either.catch {
                    queries.transaction {
                        queries.detachImportedPlaylist(playlistId.value)
                        queries.deletePlaylistById(playlistId.value)
                    }
                }
                .map {}
                .mapLeft { throwable ->
                    AppError.Storage.DatabaseFailure(
                        message = "Failed to delete playlist '${playlistId.value}'",
                        cause = throwable,
                    )
                }
        }
}
