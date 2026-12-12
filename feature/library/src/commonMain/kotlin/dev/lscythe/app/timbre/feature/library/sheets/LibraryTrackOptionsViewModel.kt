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

package dev.lscythe.app.timbre.feature.library.sheets

import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.lscythe.app.timbre.core.common.AppDispatchers
import dev.lscythe.app.timbre.core.model.Playlist
import dev.lscythe.app.timbre.core.model.PlaylistId
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.ui.TrackOptionAction
import dev.lscythe.app.timbre.core.ui.launchUiStateTransform
import dev.lscythe.app.timbre.core.ui.model.TrackUi
import dev.lscythe.app.timbre.core.ui.model.toUi
import dev.lscythe.app.timbre.core.ui.playlist.PlaylistFormDraft
import dev.lscythe.app.timbre.core.ui.trackoptions.TrackOptionsUiState
import dev.lscythe.app.timbre.domain.library.LibraryRepository
import dev.lscythe.app.timbre.domain.library.PlaylistRepository
import dev.lscythe.app.timbre.domain.library.SavedItemsRepository
import dev.lscythe.app.timbre.domain.playback.QueuePosition
import dev.lscythe.app.timbre.domain.playback.QueueTrackUseCase
import dev.lscythe.app.timbre.domain.playback.StartTrackMixUseCase
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableSet
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@ContributesIntoMap(AppScope::class)
@ViewModelKey
class LibraryTrackOptionsViewModel
internal constructor(
    private val libraryRepository: LibraryRepository,
    private val playlistRepository: PlaylistRepository,
    private val savedItemsRepository: SavedItemsRepository,
    private val queueTrack: QueueTrackUseCase,
    private val startTrackMix: StartTrackMixUseCase,
    dispatchers: AppDispatchers,
    scope: CoroutineScope? = null,
) : ViewModel() {
    private val activeScope: CoroutineScope = scope ?: viewModelScope

    val uiState: State<TrackOptionsUiState> =
        launchUiStateTransform(
            scope = activeScope,
            dispatcher = dispatchers.default,
            initialValue = TrackOptionsUiState(),
        ) {
            val playlists by
                remember(libraryRepository) { libraryRepository.observePlaylists() }
                    .collectAsState(initial = emptyList())
            val pinnedIds by
                remember(savedItemsRepository) { savedItemsRepository.observePinnedTrackIds() }
                    .collectAsState(initial = emptySet())

            remember(playlists, pinnedIds) {
                TrackOptionsUiState(
                    playlists = playlists.map(Playlist::toUi).toImmutableList(),
                    pinnedTrackIds = pinnedIds.toImmutableSet(),
                )
            }
        }

    @Inject
    constructor(
        libraryRepository: LibraryRepository,
        playlistRepository: PlaylistRepository,
        savedItemsRepository: SavedItemsRepository,
        queueTrack: QueueTrackUseCase,
        startTrackMix: StartTrackMixUseCase,
        dispatchers: AppDispatchers,
    ) : this(
        libraryRepository = libraryRepository,
        playlistRepository = playlistRepository,
        savedItemsRepository = savedItemsRepository,
        queueTrack = queueTrack,
        startTrackMix = startTrackMix,
        dispatchers = dispatchers,
        scope = null,
    )

    fun onTrackOption(action: TrackOptionAction, track: TrackUi, onMessage: (String) -> Unit) {
        when (action) {
            TrackOptionAction.PLAY_NEXT -> queue(track.id, QueuePosition.NEXT, onMessage)
            TrackOptionAction.ADD_TO_QUEUE -> queue(track.id, QueuePosition.LAST, onMessage)
            TrackOptionAction.START_MIX -> startMix(track.id, onMessage)
            TrackOptionAction.TOGGLE_SAVE_TO_LIBRARY -> toggleFavorite(track, onMessage)
            TrackOptionAction.PIN_TO_SPEED_DIAL -> togglePin(track.id, track.title, onMessage)
            TrackOptionAction.SHARE -> onMessage("Share ${track.title} coming soon")
            TrackOptionAction.DOWNLOAD -> onMessage("Offline downloads coming soon")
            TrackOptionAction.SAVE_TO_PLAYLIST,
            TrackOptionAction.GO_TO_ALBUM,
            TrackOptionAction.GO_TO_ARTIST,
            TrackOptionAction.REMOVE_FROM_PLAYLIST -> Unit
        }
    }

    fun saveTrackToPlaylists(
        trackId: TrackId,
        playlistIds: List<PlaylistId>,
        onMessage: (String) -> Unit,
    ) {
        if (playlistIds.isEmpty()) return
        activeScope.launch {
            var addedCount = 0
            playlistIds.forEach { playlistId ->
                playlistRepository.addTracksToPlaylist(playlistId, listOf(trackId)).onRight { added
                    ->
                    addedCount += added
                }
            }
            onMessage(savedToPlaylistsMessage(addedCount))
        }
    }

    fun createPlaylistWithTrack(
        draft: PlaylistFormDraft,
        trackId: TrackId,
        onMessage: (String) -> Unit,
    ) {
        activeScope.launch {
            playlistRepository
                .createPlaylistWithTracks(
                    name = draft.name,
                    trackIds = listOf(trackId),
                    description = draft.description,
                    artworkUri = draft.artworkUri,
                    primaryGenre = draft.primaryGenre,
                    subgenre = draft.subgenre,
                )
                .fold(
                    ifLeft = { error -> onMessage(error.message) },
                    ifRight = { onMessage("Created '${draft.name}'") },
                )
        }
    }

    private fun queue(trackId: TrackId, position: QueuePosition, onMessage: (String) -> Unit) {
        activeScope.launch {
            val queued = queueTrack(trackId, position) ?: return@launch
            val label =
                when {
                    queued.hasStartedPlayback -> "Playing"
                    position == QueuePosition.NEXT -> "Playing next:"
                    else -> "Added to queue:"
                }
            onMessage("$label ${queued.title}")
        }
    }

    private fun startMix(trackId: TrackId, onMessage: (String) -> Unit) {
        activeScope.launch {
            val seed = startTrackMix(trackId) ?: return@launch
            onMessage("Started mix from ${seed.title}")
        }
    }

    private fun toggleFavorite(track: TrackUi, onMessage: (String) -> Unit) {
        activeScope.launch {
            libraryRepository
                .toggleFavorite(track.id)
                .fold(
                    ifLeft = { error -> onMessage(error.message) },
                    ifRight = {
                        onMessage(
                            if (track.isFavorite) {
                                "Removed from liked songs"
                            } else {
                                "Saved to liked songs"
                            },
                        )
                    },
                )
        }
    }

    private fun togglePin(trackId: TrackId, title: String, onMessage: (String) -> Unit) {
        activeScope.launch {
            savedItemsRepository
                .togglePinnedTrack(trackId)
                .fold(
                    ifLeft = { error -> onMessage(error.message) },
                    ifRight = { isPinned ->
                        onMessage(
                            if (isPinned) "Pinned $title to speed dial" else "Unpinned $title",
                        )
                    },
                )
        }
    }
}

private fun savedToPlaylistsMessage(addedCount: Int): String =
    when (addedCount) {
        0 -> "Already in selected playlists"
        1 -> "Saved to playlist"
        else -> "Saved to $addedCount playlists"
    }
