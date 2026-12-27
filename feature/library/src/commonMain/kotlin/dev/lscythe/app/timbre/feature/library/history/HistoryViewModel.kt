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

package dev.lscythe.app.timbre.feature.library.history

import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.lscythe.app.timbre.core.common.AppDispatchers
import dev.lscythe.app.timbre.core.common.LocalTimeProvider
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.history_cleared_message
import dev.lscythe.app.timbre.core.model.PlaybackOrigin
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.ui.state.EffectChannel
import dev.lscythe.app.timbre.core.ui.state.launchUiStateTransform
import dev.lscythe.app.timbre.core.ui.state.rememberBuiltOn
import dev.lscythe.app.timbre.domain.library.LibraryRepository
import dev.lscythe.app.timbre.domain.library.PlayHistoryRepository
import dev.lscythe.app.timbre.domain.playback.PlaybackController
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlin.random.Random
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

private const val HISTORY_EVENT_LIMIT = 200L

@ContributesIntoMap(AppScope::class)
@ViewModelKey
class HistoryViewModel
internal constructor(
    private val playHistoryRepository: PlayHistoryRepository,
    private val libraryRepository: LibraryRepository,
    private val playbackController: PlaybackController,
    private val localTimeProvider: LocalTimeProvider,
    private val dispatchers: AppDispatchers,
    private val random: Random = Random.Default,
    scope: CoroutineScope? = null,
) : ViewModel() {
    private val activeScope: CoroutineScope = scope ?: viewModelScope
    private val effectChannel = EffectChannel<HistoryEffect>()
    private val searchQueryState = MutableStateFlow("")
    private val queueTracksState = MutableStateFlow<List<Track>>(emptyList())

    val effects: Flow<HistoryEffect> = effectChannel.effects

    val uiState: State<HistoryUiState> =
        launchUiStateTransform(
            initialValue = HistoryUiState(),
            scope = activeScope,
            dispatchers = dispatchers,
        ) {
            val searchQuery by searchQueryState.collectAsState()
            val playEvents by
                remember(playHistoryRepository) {
                        playHistoryRepository.observeRecentPlayEvents(limit = HISTORY_EVENT_LIMIT)
                    }
                    .collectAsState(initial = emptyList())
            val tracks by
                remember(libraryRepository) { libraryRepository.observeTracks() }
                    .collectAsState(initial = emptyList())
            val currentTrackId by
                remember(playbackController) {
                        playbackController.state
                            .map { state -> state.currentTrack?.id }
                            .distinctUntilChanged()
                    }
                    .collectAsState(initial = null)
            val input =
                HistoryBuildInput(
                    playEvents = playEvents,
                    tracks = tracks,
                    searchQuery = searchQuery,
                    currentlyPlayingTrackId = currentTrackId,
                    nowEpochMs = localTimeProvider.nowEpochMs(),
                    localTimeProvider = localTimeProvider,
                )
            val built =
                rememberBuiltOn(dispatcher = dispatchers.default, input = input) { buildInput ->
                    val (state, queueTracks) = buildHistoryUiState(buildInput)
                    queueTracksState.value = queueTracks
                    state
                }
            built?.copy(searchQuery = searchQuery) ?: HistoryUiState(searchQuery = searchQuery)
        }

    @Inject
    constructor(
        playHistoryRepository: PlayHistoryRepository,
        libraryRepository: LibraryRepository,
        playbackController: PlaybackController,
        localTimeProvider: LocalTimeProvider,
        dispatchers: AppDispatchers,
    ) : this(
        playHistoryRepository = playHistoryRepository,
        libraryRepository = libraryRepository,
        playbackController = playbackController,
        localTimeProvider = localTimeProvider,
        dispatchers = dispatchers,
        random = Random.Default,
        scope = null,
    )

    fun onSearchQueryChanged(query: String) {
        searchQueryState.value = query
    }

    fun onPlayEntry(trackId: TrackId) {
        val queue = queueTracksState.value
        val startIndex = queue.indexOfFirst { track -> track.id == trackId }
        if (startIndex < 0) {
            return
        }
        playbackController.playQueue(
            tracks = queue,
            startIndex = startIndex,
            origin = PlaybackOrigin.LibrarySongs,
        )
    }

    fun onPlayAll() {
        val queue = queueTracksState.value
        if (queue.isEmpty()) {
            return
        }
        playbackController.playQueue(
            tracks = queue,
            startIndex = 0,
            origin = PlaybackOrigin.LibrarySongs,
        )
    }

    fun onShuffleAll() {
        val queue = queueTracksState.value
        if (queue.isEmpty()) {
            return
        }
        playbackController.playQueue(
            tracks = queue.shuffled(random),
            startIndex = 0,
            origin = PlaybackOrigin.LibrarySongs,
        )
    }

    fun onClearHistory() {
        activeScope.launch {
            playHistoryRepository.clearPlayHistory().onRight {
                effectChannel.send(
                    HistoryEffect.ShowMessage(
                        UiText.Resource(I18nRes.string.history_cleared_message),
                    ),
                )
            }
        }
    }
}
