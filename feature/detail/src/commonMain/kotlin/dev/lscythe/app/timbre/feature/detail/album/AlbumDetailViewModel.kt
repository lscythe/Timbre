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

package dev.lscythe.app.timbre.feature.detail.album

import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.lscythe.app.timbre.core.common.AppDispatchers
import dev.lscythe.app.timbre.core.model.AlbumId
import dev.lscythe.app.timbre.core.model.PlaybackOrigin
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.ui.EffectChannel
import dev.lscythe.app.timbre.core.ui.launchUiStateTransform
import dev.lscythe.app.timbre.domain.library.LibraryRepository
import dev.lscythe.app.timbre.domain.library.PlaylistRepository
import dev.lscythe.app.timbre.domain.library.SavedItemsRepository
import dev.lscythe.app.timbre.domain.playback.PlaybackController
import dev.lscythe.app.timbre.domain.playback.addTracksToQueue
import dev.lscythe.app.timbre.domain.playback.enqueuePlayNext
import dev.lscythe.app.timbre.feature.detail.album.helper.AlbumCatalogSnapshot
import dev.lscythe.app.timbre.feature.detail.album.helper.buildAlbumDetailUiState
import dev.lscythe.app.timbre.feature.detail.album.helper.buildAlbumMix
import dev.lscythe.app.timbre.feature.detail.album.helper.launchAddTracksToPlaylists
import dev.lscythe.app.timbre.feature.detail.album.helper.launchCreatePlaylistWithTracks
import dev.lscythe.app.timbre.feature.detail.album.helper.sortAlbumTracks
import dev.lscythe.app.timbre.feature.detail.common.DetailDefaultLocalSourceId
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

@ContributesIntoMap(AppScope::class)
@ViewModelKey
class AlbumDetailViewModel
internal constructor(
    libraryRepository: LibraryRepository,
    private val playlistRepository: PlaylistRepository,
    private val savedItemsRepository: SavedItemsRepository,
    private val playbackController: PlaybackController,
    private val dispatchers: AppDispatchers,
    localSourceId: SourceId = DetailDefaultLocalSourceId,
    scope: CoroutineScope? = null,
) : ViewModel() {

    private val activeScope: CoroutineScope = scope ?: viewModelScope
    private val selectedAlbumIdState = MutableStateFlow<AlbumId?>(null)
    private val orderedAlbumTracks = MutableStateFlow<List<Track>>(emptyList())
    private val allDomainTracks = MutableStateFlow<List<Track>>(emptyList())

    private val effectChannel = EffectChannel<AlbumDetailEffect>()
    val effects: Flow<AlbumDetailEffect> = effectChannel.effects

    val uiState: State<AlbumDetailUiState> =
        launchUiStateTransform(
            scope = activeScope,
            dispatcher = dispatchers.default,
            initialValue = AlbumDetailUiState(),
        ) {
            val albumId by selectedAlbumIdState.collectAsState()
            val albums by
                remember(libraryRepository) { libraryRepository.observeAlbums() }
                    .collectAsState(initial = emptyList())
            val artists by
                remember(libraryRepository) { libraryRepository.observeArtists() }
                    .collectAsState(initial = emptyList())
            val tracks by
                remember(libraryRepository) { libraryRepository.observeTracks() }
                    .collectAsState(initial = emptyList())
            val playlists by
                remember(libraryRepository) { libraryRepository.observePlaylists() }
                    .collectAsState(initial = emptyList())
            val bookmarkedIds by
                remember(savedItemsRepository) { savedItemsRepository.observeSavedAlbumIds() }
                    .collectAsState(initial = emptySet())
            val currentlyPlayingTrackId by
                remember(playbackController) {
                        playbackController.state
                            .map { playbackState -> playbackState.currentTrack?.id }
                            .distinctUntilChanged()
                    }
                    .collectAsState(initial = null)

            allDomainTracks.value = tracks
            val targetId = albumId ?: return@launchUiStateTransform AlbumDetailUiState()
            orderedAlbumTracks.value =
                sortAlbumTracks(tracks.filter { track -> track.albumId == targetId })

            buildAlbumDetailUiState(
                AlbumCatalogSnapshot(
                    albumId = targetId,
                    allAlbums = albums,
                    allArtists = artists,
                    allTracks = tracks,
                    allPlaylists = playlists,
                    isBookmarked = targetId in bookmarkedIds,
                    currentlyPlayingTrackId = currentlyPlayingTrackId,
                    localSourceId = localSourceId,
                ),
            )
        }

    @Inject
    constructor(
        libraryRepository: LibraryRepository,
        playlistRepository: PlaylistRepository,
        savedItemsRepository: SavedItemsRepository,
        playbackController: PlaybackController,
        dispatchers: AppDispatchers,
    ) : this(
        libraryRepository = libraryRepository,
        playlistRepository = playlistRepository,
        savedItemsRepository = savedItemsRepository,
        playbackController = playbackController,
        dispatchers = dispatchers,
        localSourceId = DetailDefaultLocalSourceId,
        scope = null,
    )

    fun bindAlbum(albumId: AlbumId) {
        if (selectedAlbumIdState.value != albumId) {
            selectedAlbumIdState.value = albumId
        }
    }

    fun onAction(action: AlbumDetailAction) {
        when (action) {
            is AlbumDetailAction.Playback -> handlePlaybackAction(action)
            is AlbumDetailAction.Catalog -> handleCatalogAction(action)
        }
    }

    private fun handlePlaybackAction(action: AlbumDetailAction.Playback) {
        when (action) {
            AlbumDetailAction.PlayAll -> playAlbumTracks(startIndex = 0, isShuffled = false)
            AlbumDetailAction.ShuffleAll -> playAlbumTracks(startIndex = 0, isShuffled = true)
            AlbumDetailAction.StartAlbumMix -> startAlbumMix()
            AlbumDetailAction.PlayNext -> enqueueAlbum(isPlayNext = true)
            AlbumDetailAction.AddToQueue -> enqueueAlbum(isPlayNext = false)
            is AlbumDetailAction.PlayTrack -> playTrackById(action.trackId)
            is AlbumDetailAction.PlayRelatedAlbum -> playRelatedAlbumById(action.albumId)
        }
    }

    private fun handleCatalogAction(action: AlbumDetailAction.Catalog) {
        when (action) {
            AlbumDetailAction.ToggleBookmark -> toggleBookmarkCurrentAlbum()
            AlbumDetailAction.DownloadAlbum -> handleDownloadAction()
            AlbumDetailAction.AddToPlaylist -> Unit
            is AlbumDetailAction.SaveToPlaylists ->
                launchAddTracksToPlaylists(
                    scope = activeScope,
                    playlistRepository = playlistRepository,
                    playlistIds = action.playlistIds,
                    trackIds = orderedAlbumTracks.value.map(Track::id),
                    onMessage = ::sendMessage,
                )
            is AlbumDetailAction.CreatePlaylistWithAlbum ->
                launchCreatePlaylistWithTracks(
                    scope = activeScope,
                    playlistRepository = playlistRepository,
                    action = action,
                    trackIds = orderedAlbumTracks.value.map(Track::id),
                    onMessage = ::sendMessage,
                )
            AlbumDetailAction.ShareAlbum ->
                sendMessage("Share ${uiState.value.title.ifBlank { "Album" }} coming soon")
            AlbumDetailAction.ViewCredits ->
                sendMessage(
                    "Album credits for ${uiState.value.title.ifBlank { "Album" }} coming soon",
                )
        }
    }

    private fun playAlbumTracks(
        startIndex: Int,
        isShuffled: Boolean,
    ) {
        val tracks = orderedAlbumTracks.value
        if (tracks.isEmpty()) {
            sendMessage("No playable songs in this album")
            return
        }
        val queue = if (isShuffled) tracks.shuffled() else tracks
        val state = uiState.value
        playbackController.playQueue(
            tracks = queue,
            startIndex = startIndex.coerceIn(0, queue.lastIndex),
            origin = PlaybackOrigin.Album(albumId = state.albumId, title = state.title),
        )
    }

    private fun playTrackById(trackId: TrackId) {
        val index = orderedAlbumTracks.value.indexOfFirst { track -> track.id == trackId }
        if (index < 0) return
        playAlbumTracks(startIndex = index, isShuffled = false)
    }

    private fun playRelatedAlbumById(albumId: AlbumId) {
        val tracks =
            sortAlbumTracks(allDomainTracks.value.filter { track -> track.albumId == albumId })
        if (tracks.isEmpty()) {
            sendMessage("No playable songs in this release")
            return
        }
        val title =
            uiState.value.moreByArtist.firstOrNull { it.id == albumId }?.title
                ?: tracks.first().albumTitle.orEmpty()
        playbackController.playQueue(
            tracks = tracks,
            startIndex = 0,
            origin = PlaybackOrigin.Album(albumId = albumId, title = title),
        )
    }

    private fun startAlbumMix() {
        val mixQueue =
            buildAlbumMix(
                albumTracks = orderedAlbumTracks.value,
                allTracks = allDomainTracks.value,
                artistId = uiState.value.artistId,
            )
        if (mixQueue.isEmpty()) {
            sendMessage("No playable songs for a mix")
            return
        }
        val title = uiState.value.title.ifBlank { "Album" }
        playbackController.playQueue(
            tracks = mixQueue,
            startIndex = 0,
            origin = PlaybackOrigin.Autoplay(reason = "$title mix"),
        )
        sendMessage("Started $title mix")
    }

    private fun enqueueAlbum(isPlayNext: Boolean) {
        val tracks = orderedAlbumTracks.value
        if (tracks.isEmpty()) {
            sendMessage("No playable songs in this album")
            return
        }
        val title = uiState.value.title.ifBlank { "Album" }
        if (playbackController.state.value.currentTrack == null) {
            playAlbumTracks(startIndex = 0, isShuffled = false)
        } else if (isPlayNext) {
            playbackController.enqueuePlayNext(tracks)
            sendMessage("Playing $title next")
        } else {
            playbackController.addTracksToQueue(tracks)
            sendMessage("Added $title to queue")
        }
    }

    private fun toggleBookmarkCurrentAlbum() {
        val albumId = selectedAlbumIdState.value ?: return
        val title = uiState.value.title.ifBlank { "album" }
        activeScope.launch {
            savedItemsRepository
                .toggleSavedAlbum(albumId)
                .fold(
                    ifLeft = { error -> sendMessage(error.message) },
                    ifRight = { isSaved ->
                        sendMessage(
                            if (isSaved) "Saved $title to library" else "Removed $title from saved",
                        )
                    },
                )
        }
    }

    private fun handleDownloadAction() {
        val state = uiState.value
        if (state.isLocalAlbum) {
            sendMessage("${state.title} is already stored on this device")
        } else {
            sendMessage("Offline downloads coming soon")
        }
    }

    private fun sendMessage(message: String) {
        activeScope.launch(dispatchers.default) {
            effectChannel.send(AlbumDetailEffect.ShowMessage(message))
        }
    }
}
