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
import dev.lscythe.app.timbre.core.model.Album
import dev.lscythe.app.timbre.core.model.AlbumId
import dev.lscythe.app.timbre.core.model.Artist
import dev.lscythe.app.timbre.core.model.ArtistId
import dev.lscythe.app.timbre.core.model.Playlist
import dev.lscythe.app.timbre.core.model.PlaylistId
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.model.TrackId
import kotlinx.coroutines.flow.Flow

interface LibraryRepository : TrackLookup, ScopableSourceLookup {
    fun observeTracks(scope: SourceScope = SourceScope.All): Flow<List<Track>>

    fun observeAlbums(scope: SourceScope = SourceScope.All): Flow<List<Album>>

    fun observeArtists(scope: SourceScope = SourceScope.All): Flow<List<Artist>>

    fun observePlaylists(): Flow<List<Playlist>>

    fun observeTracksByPlaylist(playlistId: PlaylistId): Flow<List<Track>>

    fun observeTracksByAlbum(
        albumId: AlbumId,
        scope: SourceScope = SourceScope.All,
    ): Flow<List<Track>>

    fun observeTracksByArtist(
        artistId: ArtistId,
        scope: SourceScope = SourceScope.All,
    ): Flow<List<Track>>

    fun searchTracks(query: String, scope: SourceScope = SourceScope.All): Flow<List<Track>>

    suspend fun createPlaylist(
        name: String,
        primaryGenre: String? = null,
        subgenre: String? = null,
        description: String? = null,
        artworkUri: String? = null,
    ): Either<AppError.Storage, PlaylistId>

    suspend fun syncSource(sourceId: SourceId): Either<AppError, SyncSummary>

    suspend fun removeSourceCatalog(sourceId: SourceId): Either<AppError.Storage, Int>

    suspend fun toggleFavorite(trackId: TrackId): Either<AppError.Storage, Unit>
}
