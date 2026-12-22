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

package dev.lscythe.app.timbre.feature.detail.liked

import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.lscythe.app.timbre.core.common.AppDispatchers
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.detail_liked_message_all_local
import dev.lscythe.app.timbre.core.i18n.detail_liked_message_no_songs_to_play
import dev.lscythe.app.timbre.core.i18n.detail_message_downloads_coming_soon
import dev.lscythe.app.timbre.core.model.PlaybackOrigin
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.ui.state.EffectChannel
import dev.lscythe.app.timbre.core.ui.state.launchUiStateTransform
import dev.lscythe.app.timbre.domain.library.LibraryRepository
import dev.lscythe.app.timbre.domain.library.PlayHistoryRepository
import dev.lscythe.app.timbre.domain.playback.PlaybackController
import dev.lscythe.app.timbre.feature.detail.common.DetailDefaultLocalSourceId
import dev.lscythe.app.timbre.feature.detail.liked.helper.LikedSongsSnapshot
import dev.lscythe.app.timbre.feature.detail.liked.helper.buildLikedSongsUiState
import dev.lscythe.app.timbre.feature.detail.liked.helper.filterAndSortLikedSongs
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

private const val PLAY_HISTORY_LIMIT = 500L

@ContributesIntoMap(AppScope::class)
@ViewModelKey
class LikedSongsViewModel
internal constructor(
    libraryRepository: LibraryRepository,
    playHistoryRepository: PlayHistoryRepository,
    private val playbackController: PlaybackController,
    dispatchers: AppDispatchers,
    localSourceId: SourceId = DetailDefaultLocalSourceId,
    scope: CoroutineScope? = null,
) : ViewModel() {
    private val coroutineScope: CoroutineScope = scope ?: viewModelScope
    private val sortOrderState = MutableStateFlow(LikedSongSortOrder.RECENTLY_ADDED)
    private val searchQueryState = MutableStateFlow("")
    private val visibleLikedTracks = MutableStateFlow<List<Track>>(emptyList())
    private val effectChannel = EffectChannel<LikedSongsEffect>()

    val effects: Flow<LikedSongsEffect> = effectChannel.effects

    val uiState: State<LikedSongsUiState> =
        launchUiStateTransform(
            scope = coroutineScope,
            dispatcher = dispatchers.default,
            initialValue = LikedSongsUiState(),
        ) {
            val allTracks by
                remember(libraryRepository) { libraryRepository.observeTracks() }
                    .collectAsState(initial = emptyList())
            val playEvents by
                remember(playHistoryRepository) {
                        playHistoryRepository.observeRecentPlayEvents(limit = PLAY_HISTORY_LIMIT)
                    }
                    .collectAsState(initial = emptyList())
            val currentlyPlayingTrackId by
                remember(playbackController) {
                        playbackController.state
                            .map { state -> state.currentTrack?.id }
                            .distinctUntilChanged()
                    }
                    .collectAsState(initial = null)
            val sortOrder by sortOrderState.collectAsState()
            val searchQuery by searchQueryState.collectAsState()

            visibleLikedTracks.value =
                filterAndSortLikedSongs(
                    tracks = allTracks.filter(Track::isFavorite),
                    sortOrder = sortOrder,
                    searchQuery = searchQuery,
                )

            remember(
                allTracks,
                playEvents,
                sortOrder,
                searchQuery,
                currentlyPlayingTrackId,
                localSourceId,
            ) {
                buildLikedSongsUiState(
                    LikedSongsSnapshot(
                        allTracks = allTracks,
                        playEvents = playEvents,
                        sortOrder = sortOrder,
                        searchQuery = searchQuery,
                        currentlyPlayingTrackId = currentlyPlayingTrackId,
                        localSourceId = localSourceId,
                    ),
                )
            }
        }

    @Inject
    constructor(
        libraryRepository: LibraryRepository,
        playHistoryRepository: PlayHistoryRepository,
        playbackController: PlaybackController,
        dispatchers: AppDispatchers,
    ) : this(
        libraryRepository = libraryRepository,
        playHistoryRepository = playHistoryRepository,
        playbackController = playbackController,
        dispatchers = dispatchers,
        localSourceId = DetailDefaultLocalSourceId,
        scope = null,
    )

    fun onAction(action: LikedSongsAction) {
        when (action) {
            LikedSongsAction.PlayAll -> playLiked(shuffle = false)
            LikedSongsAction.ShuffleAll -> playLiked(shuffle = true)
            LikedSongsAction.DownloadAll ->
                effectChannel.send(
                    LikedSongsEffect.ShowMessage(
                        UiText.Resource(
                            if (uiState.value.isAllLocal) {
                                I18nRes.string.detail_liked_message_all_local
                            } else {
                                I18nRes.string.detail_message_downloads_coming_soon
                            },
                        ),
                    ),
                )
            is LikedSongsAction.PlaySong -> playTrack(action.trackId)
            is LikedSongsAction.SelectSort -> sortOrderState.value = action.sortOrder
            is LikedSongsAction.UpdateSearchQuery -> searchQueryState.value = action.query
        }
    }

    private fun playLiked(shuffle: Boolean) {
        val tracks = visibleLikedTracks.value
        if (tracks.isEmpty()) {
            effectChannel.send(
                LikedSongsEffect.ShowMessage(
                    UiText.Resource(I18nRes.string.detail_liked_message_no_songs_to_play),
                ),
            )
            return
        }
        val ordered = if (shuffle) tracks.shuffled() else tracks
        playbackController.playQueue(
            tracks = ordered,
            startIndex = 0,
            origin = PlaybackOrigin.LikedSongs,
        )
    }

    private fun playTrack(trackId: TrackId) {
        val tracks = visibleLikedTracks.value
        val index = tracks.indexOfFirst { track -> track.id == trackId }
        if (index < 0) return
        playbackController.playQueue(
            tracks = tracks,
            startIndex = index,
            origin = PlaybackOrigin.LikedSongs,
        )
    }
}
