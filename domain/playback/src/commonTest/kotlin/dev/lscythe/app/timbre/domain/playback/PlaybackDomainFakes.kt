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

package dev.lscythe.app.timbre.domain.playback

import arrow.core.Either
import arrow.core.right
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.model.Album
import dev.lscythe.app.timbre.core.model.AlbumId
import dev.lscythe.app.timbre.core.model.Artist
import dev.lscythe.app.timbre.core.model.ArtistId
import dev.lscythe.app.timbre.core.model.PlaybackOrigin
import dev.lscythe.app.timbre.core.model.PlaybackState
import dev.lscythe.app.timbre.core.model.Playlist
import dev.lscythe.app.timbre.core.model.PlaylistId
import dev.lscythe.app.timbre.core.model.RepeatMode
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.domain.library.LibraryRepository
import dev.lscythe.app.timbre.domain.library.ScopableSource
import dev.lscythe.app.timbre.domain.library.SourceScope
import dev.lscythe.app.timbre.domain.library.SyncSummary
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf

internal class FakeLibraryRepository(private val tracks: List<Track>) : LibraryRepository {
    override fun observeTracks(scope: SourceScope): Flow<List<Track>> = flowOf(tracks)

    override fun observeAlbums(scope: SourceScope): Flow<List<Album>> = emptyFlow()

    override fun observeArtists(scope: SourceScope): Flow<List<Artist>> = emptyFlow()

    override fun observeScopableSources(): Flow<List<ScopableSource>> = emptyFlow()

    override fun observePlaylists(): Flow<List<Playlist>> = emptyFlow()

    override fun observeTracksByPlaylist(playlistId: PlaylistId): Flow<List<Track>> = emptyFlow()

    override fun observeTracksByAlbum(albumId: AlbumId, scope: SourceScope): Flow<List<Track>> =
        emptyFlow()

    override fun observeTracksByArtist(artistId: ArtistId, scope: SourceScope): Flow<List<Track>> =
        emptyFlow()

    override fun searchTracks(query: String, scope: SourceScope): Flow<List<Track>> = emptyFlow()

    override suspend fun createPlaylist(
        name: String,
        primaryGenre: String?,
        subgenre: String?,
        description: String?,
        artworkUri: String?,
    ): Either<AppError.Storage, PlaylistId> = PlaylistId(name).right()

    override suspend fun syncSource(sourceId: SourceId): Either<AppError, SyncSummary> =
        SyncSummary(scannedCount = 0, addedCount = 0, removedCount = 0).right()

    override suspend fun removeSourceCatalog(sourceId: SourceId): Either<AppError.Storage, Int> =
        0.right()

    override suspend fun toggleFavorite(trackId: TrackId): Either<AppError.Storage, Unit> =
        Unit.right()

    override suspend fun findTracksByIds(
        ids: List<TrackId>,
    ): Either<AppError.Storage, List<Track>> = tracks.filter { track -> track.id in ids }.right()
}

internal data class EnqueueCall(val tracks: List<Track>, val isPlayNext: Boolean)

internal data class PlayQueueCall(
    val tracks: List<Track>,
    val startIndex: Int,
    val origin: PlaybackOrigin,
)

internal class RecordingPlaybackController(currentTrack: Track? = null) : PlaybackController {
    val enqueueCalls = mutableListOf<EnqueueCall>()
    val playQueueCalls = mutableListOf<PlayQueueCall>()

    override val state = MutableStateFlow(PlaybackState(currentTrack = currentTrack))
    override val errors: Flow<AppError.Playback> = emptyFlow()
    override val queuePlayRequests = MutableSharedFlow<Unit>()
    override var autoplayProvider: (() -> AutoplayContinuation?)? = null

    override fun playQueue(tracks: List<Track>, startIndex: Int, origin: PlaybackOrigin) {
        playQueueCalls += PlayQueueCall(tracks, startIndex, origin)
    }

    override fun enqueueTracks(tracks: List<Track>, playNext: Boolean) {
        enqueueCalls += EnqueueCall(tracks, playNext)
    }

    override fun skipNext() = Unit

    override fun skipPrevious() = Unit

    override fun jumpToQueueIndex(index: Int) = Unit

    override fun setRepeatMode(mode: RepeatMode) = Unit

    override fun cycleRepeatMode() = Unit

    override fun toggleShuffle() = Unit

    override fun playNext(track: Track) = Unit

    override fun moveQueueItem(fromIndex: Int, toIndex: Int) = Unit

    override fun removeFromQueue(index: Int) = Unit

    override suspend fun restoreSavedQueue() = Unit

    override fun play() = Unit

    override fun pause() = Unit

    override fun togglePlayPause() = Unit

    override fun seekTo(positionMs: Long) = Unit

    override fun stop() = Unit
}
