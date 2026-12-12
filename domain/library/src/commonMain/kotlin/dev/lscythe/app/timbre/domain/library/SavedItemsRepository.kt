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
import dev.lscythe.app.timbre.core.model.AlbumId
import dev.lscythe.app.timbre.core.model.ArtistId
import dev.lscythe.app.timbre.core.model.TrackId
import kotlinx.coroutines.flow.Flow

interface SavedItemsRepository {
    fun observeSavedAlbumIds(): Flow<Set<AlbumId>>

    fun observeFollowedArtistIds(): Flow<Set<ArtistId>>

    fun observePinnedTrackIds(): Flow<Set<TrackId>>

    suspend fun toggleSavedAlbum(albumId: AlbumId): Either<AppError.Storage, Boolean>

    suspend fun toggleFollowedArtist(artistId: ArtistId): Either<AppError.Storage, Boolean>

    suspend fun togglePinnedTrack(trackId: TrackId): Either<AppError.Storage, Boolean>
}
