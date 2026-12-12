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

package dev.lscythe.app.timbre.feature.detail.playlist

import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.lscythe.app.timbre.core.common.AppDispatchers
import dev.lscythe.app.timbre.core.model.PlaybackOrigin
import dev.lscythe.app.timbre.core.model.PlaylistId
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.ui.EffectChannel
import dev.lscythe.app.timbre.core.ui.launchUiStateTransform
import dev.lscythe.app.timbre.domain.library.LibraryRepository
import dev.lscythe.app.timbre.domain.library.PlaylistRepository
import dev.lscythe.app.timbre.domain.playback.PlaybackController
import dev.lscythe.app.timbre.domain.playback.addTracksToQueue
import dev.lscythe.app.timbre.domain.playback.enqueuePlayNext
import dev.lscythe.app.timbre.feature.detail.common.DetailDefaultLocalSourceId
import dev.lscythe.app.timbre.feature.detail.playlist.helper.PlaylistCatalogSnapshot
import dev.lscythe.app.timbre.feature.detail.playlist.helper.buildPlaylistDetailUiState
import dev.lscythe.app.timbre.feature.detail.playlist.helper.effectivePlaylistSubgenre
import dev.lscythe.app.timbre.feature.detail.playlist.helper.filterAndSortPlaylistTracks
import dev.lscythe.app.timbre.feature.detail.playlist.helper.resolvePlaylistTracks
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@ContributesIntoMap(AppScope::class)
@ViewModelKey
class PlaylistDetailViewModel
internal constructor(
    libraryRepository: LibraryRepository,
    private val playlistRepository: PlaylistRepository,
    private val playbackController: PlaybackController,
    private val dispatchers: AppDispatchers,
    localSourceId: SourceId = DetailDefaultLocalSourceId,
    scope: CoroutineScope? = null,
) : ViewModel() {

    private val activeScope: CoroutineScope = scope ?: viewModelScope
    private val selectedPlaylistIdState = MutableStateFlow<PlaylistId?>(null)
    private val selectedSubgenreState = MutableStateFlow<String?>(null)
    private val sortOrderState = MutableStateFlow(PlaylistSortOrder.CUSTOM_ORDER)
    private val searchQueryState = MutableStateFlow("")
    private val visibleDomainTracks = MutableStateFlow<List<Track>>(emptyList())
    private val allDomainTracks = MutableStateFlow<List<Track>>(emptyList())

    private val effectChannel = EffectChannel<PlaylistDetailEffect>()
    val effects: Flow<PlaylistDetailEffect> = effectChannel.effects

    val uiState: State<PlaylistDetailUiState> =
        launchUiStateTransform(
            scope = activeScope,
            dispatcher = dispatchers.default,
            initialValue = PlaylistDetailUiState(),
        ) {
            val playlistId by selectedPlaylistIdState.collectAsState()
            val playlists by
                remember(libraryRepository) { libraryRepository.observePlaylists() }
                    .collectAsState(initial = emptyList())
            val tracks by
                remember(libraryRepository) { libraryRepository.observeTracks() }
                    .collectAsState(initial = emptyList())
            val selectedSubgenre by selectedSubgenreState.collectAsState()
            val sortOrder by sortOrderState.collectAsState()
            val searchQuery by searchQueryState.collectAsState()
            val currentlyPlayingTrackId by
                remember(playbackController) {
                        playbackController.state
                            .map { playbackState -> playbackState.currentTrack?.id }
                            .distinctUntilChanged()
                    }
                    .collectAsState(initial = null)

            allDomainTracks.value = tracks
            val targetId = playlistId ?: return@launchUiStateTransform PlaylistDetailUiState()
            val playlist = playlists.firstOrNull { candidate -> candidate.id == targetId }
            visibleDomainTracks.value =
                if (playlist == null) {
                    emptyList()
                } else {
                    val playlistTracks = resolvePlaylistTracks(playlist, tracks)
                    filterAndSortPlaylistTracks(
                        playlistTracks = playlistTracks,
                        selectedSubgenre =
                            effectivePlaylistSubgenre(selectedSubgenre, playlistTracks),
                        searchQuery = searchQuery,
                        sortOrder = sortOrder,
                    )
                }

            buildPlaylistDetailUiState(
                PlaylistCatalogSnapshot(
                    playlistId = targetId,
                    allPlaylists = playlists,
                    allTracks = tracks,
                    selectedSubgenre = selectedSubgenre,
                    sortOrder = sortOrder,
                    searchQuery = searchQuery,
                    currentlyPlayingTrackId = currentlyPlayingTrackId,
                    localSourceId = localSourceId,
                ),
            )
        }

    @Inject
    constructor(
        libraryRepository: LibraryRepository,
        playlistRepository: PlaylistRepository,
        playbackController: PlaybackController,
        dispatchers: AppDispatchers,
    ) : this(
        libraryRepository = libraryRepository,
        playlistRepository = playlistRepository,
        playbackController = playbackController,
        dispatchers = dispatchers,
        localSourceId = DetailDefaultLocalSourceId,
        scope = null,
    )

    fun bindPlaylist(playlistId: PlaylistId) {
        if (selectedPlaylistIdState.value != playlistId) {
            selectedPlaylistIdState.value = playlistId
            selectedSubgenreState.value = null
            searchQueryState.value = ""
            sortOrderState.value = PlaylistSortOrder.CUSTOM_ORDER
        }
    }

    fun onAction(action: PlaylistDetailAction) {
        when (action) {
            is PlaylistDetailAction.Playback -> handlePlaybackAction(action)
            is PlaylistDetailAction.Catalog -> handleCatalogAction(action)
        }
    }

    private fun handlePlaybackAction(action: PlaylistDetailAction.Playback) {
        when (action) {
            PlaylistDetailAction.PlayAll -> playPlaylistTracks(isShuffled = false)
            PlaylistDetailAction.ShuffleAll -> playPlaylistTracks(isShuffled = true)
            PlaylistDetailAction.StartMix -> startPlaylistMix()
            PlaylistDetailAction.PlayNext -> enqueuePlaylist(isPlayNext = true)
            PlaylistDetailAction.AddToQueue -> enqueuePlaylist(isPlayNext = false)
            is PlaylistDetailAction.PlayTrack ->
                playPlaylistTracks(startTrackId = action.trackId, isShuffled = false)
        }
    }

    private fun handleCatalogAction(action: PlaylistDetailAction.Catalog) {
        when (action) {
            is PlaylistDetailAction.SelectSubgenre -> selectedSubgenreState.value = action.subgenre
            PlaylistDetailAction.CycleSortOrder -> sortOrderState.update(PlaylistSortOrder::next)
            is PlaylistDetailAction.SelectSortOrder -> sortOrderState.value = action.sortOrder
            is PlaylistDetailAction.UpdateSearchQuery -> searchQueryState.value = action.query
            is PlaylistDetailAction.Mutation -> handlePlaylistMutation(action)
            PlaylistDetailAction.DownloadPlaylist ->
                sendMessage(
                    if (uiState.value.isLocalOnly) {
                        "${uiState.value.name} is already stored on this device"
                    } else {
                        "Offline downloads coming soon"
                    },
                )
            PlaylistDetailAction.SharePlaylist ->
                sendMessage("Share ${uiState.value.name.ifBlank { "playlist" }} coming soon")
        }
    }

    private fun handlePlaylistMutation(action: PlaylistDetailAction.Mutation) {
        val playlistId = selectedPlaylistIdState.value ?: return
        when (action) {
            is PlaylistDetailAction.AddTracks ->
                launchMutation {
                    playlistRepository
                        .addTracksToPlaylist(playlistId, action.trackIds)
                        .fold(
                            ifLeft = { error -> sendMessage(error.message) },
                            ifRight = { addedCount ->
                                val suffix = if (addedCount == 1) "song" else "songs"
                                sendMessage("Added $addedCount $suffix to playlist")
                            },
                        )
                }
            is PlaylistDetailAction.RemoveTrack ->
                launchMutation {
                    playlistRepository
                        .removeTrackFromPlaylist(playlistId, action.trackId)
                        .fold(
                            ifLeft = { error -> sendMessage(error.message) },
                            ifRight = { sendMessage("Removed song from playlist") },
                        )
                }
            is PlaylistDetailAction.MoveTrack ->
                moveTrack(playlistId, action.fromIndex, action.toIndex)
            is PlaylistDetailAction.EditPlaylist -> editPlaylist(playlistId, action)
            PlaylistDetailAction.DeletePlaylist ->
                launchMutation {
                    playlistRepository
                        .deletePlaylist(playlistId)
                        .fold(
                            ifLeft = { error -> sendMessage(error.message) },
                            ifRight = { effectChannel.send(PlaylistDetailEffect.PlaylistDeleted) },
                        )
                }
        }
    }

    private fun editPlaylist(playlistId: PlaylistId, action: PlaylistDetailAction.EditPlaylist) {
        launchMutation {
            playlistRepository
                .updatePlaylist(
                    playlistId = playlistId,
                    name = action.name,
                    primaryGenre = action.primaryGenre,
                    subgenre = action.subgenre,
                    description = action.description,
                    artworkUri = action.artworkUri,
                )
                .fold(
                    ifLeft = { error -> sendMessage(error.message) },
                    ifRight = { sendMessage("Updated playlist") },
                )
        }
    }

    private fun playPlaylistTracks(
        startTrackId: TrackId? = null,
        isShuffled: Boolean,
    ) {
        val tracks = visibleDomainTracks.value
        if (tracks.isEmpty()) {
            sendMessage("Add songs to this playlist to start playback")
            return
        }
        val startIndex =
            if (startTrackId == null) {
                0
            } else {
                tracks
                    .indexOfFirst { track -> track.id == startTrackId }
                    .also { index ->
                        if (index < 0) return
                    }
            }
        val queue = if (isShuffled) tracks.shuffled() else tracks
        val state = uiState.value
        playbackController.playQueue(
            tracks = queue,
            startIndex = startIndex.coerceIn(0, queue.lastIndex),
            origin = PlaybackOrigin.Playlist(playlistId = state.playlistId, name = state.name),
        )
    }

    private fun startPlaylistMix() {
        val seedTracks = visibleDomainTracks.value.shuffled()
        val seedIds = seedTracks.map(Track::id).toSet()
        val extraTracks = allDomainTracks.value.filter { track -> track.id !in seedIds }.shuffled()
        val mixQueue = seedTracks + extraTracks
        if (mixQueue.isEmpty()) {
            sendMessage("No playable songs for a mix")
            return
        }
        val name = uiState.value.name.ifBlank { "Playlist" }
        playbackController.playQueue(
            tracks = mixQueue,
            startIndex = 0,
            origin = PlaybackOrigin.Autoplay(reason = "$name mix"),
        )
        sendMessage("Started $name mix")
    }

    private fun enqueuePlaylist(isPlayNext: Boolean) {
        val tracks = visibleDomainTracks.value
        if (tracks.isEmpty()) {
            sendMessage("No playable songs in this playlist")
            return
        }
        val name = uiState.value.name.ifBlank { "Playlist" }
        if (playbackController.state.value.currentTrack == null) {
            playPlaylistTracks(isShuffled = false)
        } else if (isPlayNext) {
            playbackController.enqueuePlayNext(tracks)
            sendMessage("Playing $name next")
        } else {
            playbackController.addTracksToQueue(tracks)
            sendMessage("Added $name to queue")
        }
    }

    private fun launchMutation(block: suspend () -> Unit) {
        activeScope.launch(dispatchers.default) { block() }
    }

    private fun moveTrack(playlistId: PlaylistId, fromIndex: Int, toIndex: Int) {
        val current = visibleDomainTracks.value
        if (fromIndex == toIndex || fromIndex !in current.indices || toIndex !in current.indices) {
            return
        }
        val reordered = current.map(Track::id).toMutableList()
        val moved = reordered.removeAt(fromIndex)
        reordered.add(toIndex, moved)
        launchMutation {
            playlistRepository.reorderPlaylistTracks(playlistId, reordered).onLeft { error ->
                sendMessage(error.message)
            }
        }
    }

    private fun sendMessage(message: String) {
        activeScope.launch(dispatchers.default) {
            effectChannel.send(PlaylistDetailEffect.ShowMessage(message))
        }
    }
}
