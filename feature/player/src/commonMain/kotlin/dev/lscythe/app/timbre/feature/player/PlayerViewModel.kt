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

package dev.lscythe.app.timbre.feature.player

import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.lscythe.app.timbre.core.audio.PlaybackController
import dev.lscythe.app.timbre.core.common.AppDispatchers
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.data.LibraryRepository
import dev.lscythe.app.timbre.core.model.PlaybackQueue
import dev.lscythe.app.timbre.core.model.StreamInfoTokenFormatter
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.preferences.TimbreSettings
import dev.lscythe.app.timbre.core.preferences.TimbreSettingsRepository
import dev.lscythe.app.timbre.core.ui.launchUiStateTransform
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow

private const val UNKNOWN_DURATION_MS = 0L

/**
 * Unidirectional data flow ViewModel for playback surfaces, deriving [uiState] via Jetpack AppState
 * [transform] from [PlaybackController], [LibraryRepository], and [TimbreSettingsRepository].
 */
@ContributesIntoMap(AppScope::class)
@ViewModelKey
class PlayerViewModel
internal constructor(
    private val playbackController: PlaybackController,
    libraryRepository: LibraryRepository,
    settingsRepository: TimbreSettingsRepository,
    dispatchers: AppDispatchers,
    scope: CoroutineScope? = null,
) : ViewModel() {
    private val activeScope: CoroutineScope = scope ?: viewModelScope

    val errors: Flow<AppError.Playback> = playbackController.errors

    val uiState: State<PlayerUiState> =
        launchUiStateTransform(
            initialValue = PlayerUiState(),
            scope = activeScope,
            dispatcher = dispatchers.default,
        ) {
            val playbackState by playbackController.state.collectAsState()
            val settings by
                remember(settingsRepository) { settingsRepository.settings }
                    .collectAsState(initial = TimbreSettings())
            val tracks by
                remember(libraryRepository) { libraryRepository.observeTracks() }
                    .collectAsState(initial = emptyList())
            val tracksById = remember(tracks) { tracks.associateBy(Track::id) }
            val queueItems =
                remember(playbackState.queue, playbackState.currentTrack, tracksById) {
                    buildQueueTrackUiItems(
                        queue = playbackState.queue,
                        currentTrack = playbackState.currentTrack,
                        tracksById = tracksById,
                    )
                }
            val formattedStreamBadge =
                remember(settings.streamInfoBadgeTemplate, playbackState.activeStreamInfo) {
                    playbackState.activeStreamInfo
                        ?.let { streamInfo ->
                            StreamInfoTokenFormatter.format(
                                template = settings.streamInfoBadgeTemplate,
                                info = streamInfo,
                            )
                        }
                        .orEmpty()
                }

            PlayerUiState(
                currentTrack = playbackState.currentTrack,
                status = playbackState.status,
                positionMs = playbackState.positionMs,
                durationMs = playbackState.durationMs,
                activeStreamInfo = playbackState.activeStreamInfo,
                streamInfoBadgeTemplate = settings.streamInfoBadgeTemplate,
                formattedStreamBadge = formattedStreamBadge,
                repeatMode = playbackState.queue.repeatMode,
                isShuffled = playbackState.queue.isShuffled,
                queueItems = queueItems,
                currentQueueIndex = playbackState.queue.currentIndex,
            )
        }

    @Inject
    constructor(
        playbackController: PlaybackController,
        libraryRepository: LibraryRepository,
        settingsRepository: TimbreSettingsRepository,
        dispatchers: AppDispatchers,
    ) : this(
        playbackController = playbackController,
        libraryRepository = libraryRepository,
        settingsRepository = settingsRepository,
        dispatchers = dispatchers,
        scope = null,
    )

    fun onTogglePlayPause() {
        playbackController.togglePlayPause()
    }

    fun onSkipNext() {
        playbackController.skipNext()
    }

    fun onSkipPrevious() {
        playbackController.skipPrevious()
    }

    fun onSeekTo(positionMs: Long) {
        playbackController.seekTo(positionMs)
    }

    fun onCycleRepeatMode() {
        playbackController.cycleRepeatMode()
    }

    fun onToggleShuffle() {
        playbackController.toggleShuffle()
    }

    fun onQueueItemSelected(index: Int) {
        playbackController.jumpToQueueIndex(index)
    }

    fun onRemoveQueueItem(index: Int) {
        playbackController.removeFromQueue(index)
    }
}

private fun buildQueueTrackUiItems(
    queue: PlaybackQueue,
    currentTrack: Track?,
    tracksById: Map<TrackId, Track>,
): ImmutableList<QueueTrackUi> =
    queue.items
        .mapIndexed { index, item ->
            val resolvedTrack =
                tracksById[item.trackId]
                    ?: currentTrack?.takeIf { track ->
                        track.id == item.trackId
                    }
            QueueTrackUi(
                index = index,
                trackId = item.trackId,
                title = resolvedTrack?.title ?: item.trackId.value,
                artistDisplayName = resolvedTrack?.artistDisplayName.orEmpty(),
                artworkUri = resolvedTrack?.artworkUri,
                durationMs = resolvedTrack?.durationMs ?: UNKNOWN_DURATION_MS,
                isCurrent = index == queue.currentIndex,
            )
        }
        .toImmutableList()
