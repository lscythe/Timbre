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

package dev.lscythe.app.timbre.domain.library

import arrow.core.Either
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.model.PlaylistId
import dev.lscythe.app.timbre.core.model.TrackId

interface PlaylistRepository {
    suspend fun createPlaylist(
        name: String,
        description: String? = null,
        artworkUri: String? = null,
        primaryGenre: String? = null,
        subgenre: String? = null,
    ): Either<AppError.Storage, PlaylistId>

    suspend fun createPlaylistWithTracks(
        name: String,
        trackIds: List<TrackId>,
        description: String? = null,
        artworkUri: String? = null,
        primaryGenre: String? = null,
        subgenre: String? = null,
    ): Either<AppError.Storage, PlaylistId>

    suspend fun updatePlaylist(
        playlistId: PlaylistId,
        name: String,
        description: String? = null,
        artworkUri: String? = null,
        primaryGenre: String? = null,
        subgenre: String? = null,
    ): Either<AppError.Storage, Unit>

    suspend fun addTracksToPlaylist(
        playlistId: PlaylistId,
        trackIds: List<TrackId>,
    ): Either<AppError.Storage, Int>

    suspend fun removeTrackFromPlaylist(
        playlistId: PlaylistId,
        trackId: TrackId,
    ): Either<AppError.Storage, Unit>

    suspend fun reorderPlaylistTracks(
        playlistId: PlaylistId,
        orderedTrackIds: List<TrackId>,
    ): Either<AppError.Storage, Unit>

    suspend fun deletePlaylist(playlistId: PlaylistId): Either<AppError.Storage, Unit>
}
