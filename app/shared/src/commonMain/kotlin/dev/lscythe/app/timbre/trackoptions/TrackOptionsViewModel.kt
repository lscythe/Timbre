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

package dev.lscythe.app.timbre.trackoptions

import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.lscythe.app.timbre.core.common.AppDispatchers
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.library_message_added_to_queue_track
import dev.lscythe.app.timbre.core.i18n.library_message_already_in_playlists
import dev.lscythe.app.timbre.core.i18n.library_message_created_named
import dev.lscythe.app.timbre.core.i18n.library_message_downloads_coming_soon
import dev.lscythe.app.timbre.core.i18n.library_message_pinned_to_speed_dial
import dev.lscythe.app.timbre.core.i18n.library_message_playing_next_track
import dev.lscythe.app.timbre.core.i18n.library_message_playing_track
import dev.lscythe.app.timbre.core.i18n.library_message_removed_from_liked
import dev.lscythe.app.timbre.core.i18n.library_message_saved_to_liked
import dev.lscythe.app.timbre.core.i18n.library_message_saved_to_playlist
import dev.lscythe.app.timbre.core.i18n.library_message_saved_to_playlists
import dev.lscythe.app.timbre.core.i18n.library_message_share_coming_soon
import dev.lscythe.app.timbre.core.i18n.library_message_started_mix
import dev.lscythe.app.timbre.core.i18n.library_message_unpinned_from_speed_dial
import dev.lscythe.app.timbre.core.model.Playlist
import dev.lscythe.app.timbre.core.model.PlaylistId
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.ui.i18n.sourceLabels
import dev.lscythe.app.timbre.core.ui.model.TrackUi
import dev.lscythe.app.timbre.core.ui.model.toUi
import dev.lscythe.app.timbre.core.ui.playlist.PlaylistFormDraft
import dev.lscythe.app.timbre.core.ui.state.launchUiStateTransform
import dev.lscythe.app.timbre.core.ui.trackoptions.TrackMergeMessages
import dev.lscythe.app.timbre.core.ui.trackoptions.TrackOptionAction
import dev.lscythe.app.timbre.core.ui.trackoptions.TrackOptionsController
import dev.lscythe.app.timbre.core.ui.trackoptions.TrackOptionsUiState
import dev.lscythe.app.timbre.domain.library.LibraryRepository
import dev.lscythe.app.timbre.domain.library.PlaylistRepository
import dev.lscythe.app.timbre.domain.library.SavedItemsRepository
import dev.lscythe.app.timbre.domain.library.TrackMergeRepository
import dev.lscythe.app.timbre.domain.library.TrackMergeResult
import dev.lscythe.app.timbre.domain.library.searchMergeCandidates
import dev.lscythe.app.timbre.domain.playback.QueuePosition
import dev.lscythe.app.timbre.domain.playback.TrackPlaybackActions
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableSet
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
@ViewModelKey
class TrackOptionsViewModel
internal constructor(
    private val libraryRepository: LibraryRepository,
    private val playlistRepository: PlaylistRepository,
    private val savedItemsRepository: SavedItemsRepository,
    private val trackMergeRepository: TrackMergeRepository,
    private val playbackActions: TrackPlaybackActions,
    dispatchers: AppDispatchers,
    scope: CoroutineScope? = null,
) : ViewModel(), TrackOptionsController {
    private val activeScope: CoroutineScope = scope ?: viewModelScope
    private val mergeQueryState = MutableStateFlow("")

    override val uiState: State<TrackOptionsUiState> =
        launchUiStateTransform(
            scope = activeScope,
            dispatchers = dispatchers,
            initialValue = TrackOptionsUiState(),
        ) {
            val playlists by
                remember(libraryRepository) { libraryRepository.observePlaylists() }
                    .collectAsState(initial = emptyList())
            val pinnedIds by
                remember(savedItemsRepository) { savedItemsRepository.observePinnedTrackIds() }
                    .collectAsState(initial = emptySet())
            val sources by
                remember(libraryRepository) { libraryRepository.observeScopableSources() }
                    .collectAsState(initial = emptyList())
            val mergeQuery by mergeQueryState.collectAsState()
            val mergeResults by
                remember(libraryRepository, mergeQuery) {
                        libraryRepository
                            .searchMergeCandidates(mergeQuery)
                            .map { tracks -> tracks.map(Track::toUi).toImmutableList() }
                            .flowOn(dispatchers.default)
                    }
                    .collectAsState(initial = persistentListOf())

            remember(playlists, pinnedIds, sources, mergeQuery, mergeResults) {
                TrackOptionsUiState(
                    playlists = playlists.map(Playlist::toUi).toImmutableList(),
                    pinnedTrackIds = pinnedIds.toImmutableSet(),
                    sourceLabels =
                        sourceLabels(sources.associate { it.sourceId to it.displayName }),
                    mergeQuery = mergeQuery,
                    mergeResults = mergeResults,
                )
            }
        }

    @Inject
    constructor(
        libraryRepository: LibraryRepository,
        playlistRepository: PlaylistRepository,
        savedItemsRepository: SavedItemsRepository,
        trackMergeRepository: TrackMergeRepository,
        playbackActions: TrackPlaybackActions,
        dispatchers: AppDispatchers,
    ) : this(
        libraryRepository = libraryRepository,
        playlistRepository = playlistRepository,
        savedItemsRepository = savedItemsRepository,
        trackMergeRepository = trackMergeRepository,
        playbackActions = playbackActions,
        dispatchers = dispatchers,
        scope = null,
    )

    override fun onMergeQueryChange(query: String) {
        mergeQueryState.value = query
    }

    override fun onMergeTracks(
        trackId: TrackId,
        otherTrackId: TrackId,
        onMessage: (UiText) -> Unit,
    ) {
        activeScope.launch {
            trackMergeRepository
                .mergeTracks(trackId, otherTrackId)
                .fold(
                    ifLeft = { error -> onMessage(UiText.Dynamic(error.message)) },
                    ifRight = { result ->
                        when (result) {
                            is TrackMergeResult.Merged -> onMessage(TrackMergeMessages.Merged)
                            TrackMergeResult.SharesSource ->
                                onMessage(TrackMergeMessages.SharesSource)
                            TrackMergeResult.Unchanged -> Unit
                        }
                    },
                )
        }
    }

    override fun onSplitSource(
        trackId: TrackId,
        sourceId: SourceId,
        onMessage: (UiText) -> Unit,
    ) {
        activeScope.launch {
            trackMergeRepository
                .unmergeSource(trackId, sourceId)
                .fold(
                    ifLeft = { error -> onMessage(UiText.Dynamic(error.message)) },
                    ifRight = { splitOffId ->
                        if (splitOffId != null) onMessage(TrackMergeMessages.Split)
                    },
                )
        }
    }

    override fun onTrackOption(
        action: TrackOptionAction,
        track: TrackUi,
        onMessage: (UiText) -> Unit,
    ) {
        when (action) {
            TrackOptionAction.PLAY_NEXT -> queue(track.id, QueuePosition.NEXT, onMessage)
            TrackOptionAction.ADD_TO_QUEUE -> queue(track.id, QueuePosition.LAST, onMessage)
            TrackOptionAction.START_MIX -> startMix(track.id, onMessage)
            TrackOptionAction.TOGGLE_SAVE_TO_LIBRARY -> toggleFavorite(track, onMessage)
            TrackOptionAction.PIN_TO_SPEED_DIAL -> togglePin(track.id, track.title, onMessage)
            TrackOptionAction.SHARE ->
                onMessage(
                    UiText.Resource(I18nRes.string.library_message_share_coming_soon, track.title),
                )
            TrackOptionAction.DOWNLOAD ->
                onMessage(UiText.Resource(I18nRes.string.library_message_downloads_coming_soon))
            TrackOptionAction.SAVE_TO_PLAYLIST,
            TrackOptionAction.GO_TO_ALBUM,
            TrackOptionAction.GO_TO_ARTIST,
            TrackOptionAction.REMOVE_FROM_PLAYLIST,
            TrackOptionAction.MERGE_WITH_ANOTHER,
            TrackOptionAction.SPLIT_BY_SOURCE -> Unit
        }
    }

    override fun saveTrackToPlaylists(
        trackId: TrackId,
        playlistIds: List<PlaylistId>,
        onMessage: (UiText) -> Unit,
    ) {
        if (playlistIds.isEmpty()) return
        activeScope.launch {
            var addedCount = 0
            var firstError: AppError.Storage? = null
            playlistIds.forEach { playlistId ->
                playlistRepository
                    .addTracksToPlaylist(playlistId, listOf(trackId))
                    .fold(
                        ifLeft = { error ->
                            if (firstError == null) {
                                firstError = error
                            }
                        },
                        ifRight = { added -> addedCount += added },
                    )
            }
            val message =
                if (addedCount == 0 && firstError != null) {
                    UiText.Dynamic(firstError.message)
                } else {
                    savedToPlaylistsMessage(addedCount)
                }
            onMessage(message)
        }
    }

    override fun createPlaylistWithTrack(
        draft: PlaylistFormDraft,
        trackId: TrackId,
        onMessage: (UiText) -> Unit,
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
                    ifLeft = { error -> onMessage(UiText.Dynamic(error.message)) },
                    ifRight = {
                        onMessage(
                            UiText.Resource(
                                I18nRes.string.library_message_created_named,
                                draft.name,
                            ),
                        )
                    },
                )
        }
    }

    private fun queue(trackId: TrackId, position: QueuePosition, onMessage: (UiText) -> Unit) {
        activeScope.launch {
            val queued = playbackActions.queueTrack(trackId, position) ?: return@launch
            val messageRes =
                when {
                    queued.hasStartedPlayback -> I18nRes.string.library_message_playing_track
                    position == QueuePosition.NEXT ->
                        I18nRes.string.library_message_playing_next_track
                    else -> I18nRes.string.library_message_added_to_queue_track
                }
            onMessage(UiText.Resource(messageRes, queued.title))
        }
    }

    private fun startMix(trackId: TrackId, onMessage: (UiText) -> Unit) {
        activeScope.launch {
            val seed = playbackActions.startTrackMix(trackId) ?: return@launch
            onMessage(UiText.Resource(I18nRes.string.library_message_started_mix, seed.title))
        }
    }

    private fun toggleFavorite(track: TrackUi, onMessage: (UiText) -> Unit) {
        activeScope.launch {
            libraryRepository
                .toggleFavorite(track.id)
                .fold(
                    ifLeft = { error -> onMessage(UiText.Dynamic(error.message)) },
                    ifRight = {
                        onMessage(
                            UiText.Resource(
                                if (track.isFavorite) {
                                    I18nRes.string.library_message_removed_from_liked
                                } else {
                                    I18nRes.string.library_message_saved_to_liked
                                },
                            ),
                        )
                    },
                )
        }
    }

    private fun togglePin(trackId: TrackId, title: String, onMessage: (UiText) -> Unit) {
        activeScope.launch {
            savedItemsRepository
                .togglePinnedTrack(trackId)
                .fold(
                    ifLeft = { error -> onMessage(UiText.Dynamic(error.message)) },
                    ifRight = { isPinned ->
                        onMessage(
                            UiText.Resource(
                                if (isPinned) {
                                    I18nRes.string.library_message_pinned_to_speed_dial
                                } else {
                                    I18nRes.string.library_message_unpinned_from_speed_dial
                                },
                                title,
                            ),
                        )
                    },
                )
        }
    }
}

private fun savedToPlaylistsMessage(addedCount: Int): UiText =
    when (addedCount) {
        0 -> UiText.Resource(I18nRes.string.library_message_already_in_playlists)
        1 -> UiText.Resource(I18nRes.string.library_message_saved_to_playlist)
        else ->
            UiText.Plural(
                res = I18nRes.plurals.library_message_saved_to_playlists,
                quantity = addedCount,
                addedCount,
            )
    }
