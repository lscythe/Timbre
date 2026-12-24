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

package dev.lscythe.app.timbre.data.playback

import arrow.core.getOrElse
import dev.lscythe.app.timbre.core.audio.PlatformAudioEngine
import dev.lscythe.app.timbre.core.audio.SkipDirection
import dev.lscythe.app.timbre.core.common.AppDispatchers
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.model.PlaybackOrigin
import dev.lscythe.app.timbre.core.model.PlaybackState
import dev.lscythe.app.timbre.core.model.PlaybackStatus
import dev.lscythe.app.timbre.core.model.QueueItem
import dev.lscythe.app.timbre.core.model.RepeatMode
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.preferences.TimbreSettingsRepository
import dev.lscythe.app.timbre.core.source.SourceRegistry
import dev.lscythe.app.timbre.domain.playback.AutoplayContinuation
import dev.lscythe.app.timbre.domain.playback.PlaybackController
import dev.lscythe.app.timbre.domain.playback.PlaybackTransport
import kotlin.random.Random
import kotlin.time.Clock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Shared playback state machine coordinating stream resolution, queue management, repeat/shuffle
 * modes, play history logging, and queue persistence across platforms.
 */
class DefaultPlaybackController
private constructor(
    private val coordinator: PlaybackSessionCoordinator,
    sourceRegistry: SourceRegistry,
    private val transport: DefaultPlaybackTransport = DefaultPlaybackTransport(coordinator),
) : PlaybackController, PlaybackTransport by transport {
    override val state: StateFlow<PlaybackState>
        field = coordinator.mutableState

    override val errors: Flow<AppError.Playback> = coordinator.errors

    override val queuePlayRequests: SharedFlow<Unit>
        field = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    override var autoplayProvider: (() -> AutoplayContinuation?)?
        get() = coordinator.autoplayProvider
        set(value) {
            coordinator.autoplayProvider = value
        }

    init {
        coordinator.scope.launch {
            coordinator.engine.skipRequests.collect { direction ->
                when (direction) {
                    SkipDirection.NEXT -> skipNext()
                    SkipDirection.PREVIOUS -> skipPrevious()
                }
            }
        }
        coordinator.scope.launch {
            sourceRegistry.sources.collect {
                coordinator.enqueue { coordinator.leaveRemovedSource(sourceRegistry) }
            }
        }
    }

    constructor(
        engine: PlatformAudioEngine,
        sourceRegistry: SourceRegistry,
        settingsRepository: TimbreSettingsRepository,
        stores: PlaybackStores,
        dispatchers: AppDispatchers,
        scope: CoroutineScope,
        isMeteredNetwork: () -> Boolean = { false },
        clockEpochMs: () -> Long = { Clock.System.now().toEpochMilliseconds() },
        random: Random = Random.Default,
    ) : this(
        PlaybackSessionCoordinator(
            engine = engine,
            streamResolver = StreamResolver(sourceRegistry),
            settingsRepository = settingsRepository,
            stores = stores,
            dispatchers = dispatchers,
            scope = scope,
            isMeteredNetwork = isMeteredNetwork,
            clockEpochMs = clockEpochMs,
            random = random,
        ),
        sourceRegistry,
    )

    override fun playQueue(
        tracks: List<Track>,
        startIndex: Int,
        origin: PlaybackOrigin,
    ) {
        coordinator.enqueue {
            if (tracks.isEmpty()) {
                transport.stopNow()
                coordinator.queueState.replace(
                    tracks = emptyList(),
                    startIndex = PlaybackQueueState.NO_ACTIVE_INDEX,
                    addedAtEpochMs = coordinator.clockEpochMs(),
                    random = coordinator.random,
                    origin = origin,
                )
                coordinator.syncQueueState()
                coordinator.persistQueue()
                return@enqueue
            }

            coordinator.historyRecorder.recordSkippedIfEligible(state.value)
            val activeIndex =
                coordinator.queueState.replace(
                    tracks = tracks,
                    startIndex = startIndex,
                    addedAtEpochMs = coordinator.clockEpochMs(),
                    random = coordinator.random,
                    origin = origin,
                )
            coordinator.loadTrackAt(activeIndex, shouldRecordPreviousSkip = false)
            queuePlayRequests.tryEmit(Unit)
        }
    }

    override fun skipNext() {
        coordinator.enqueue {
            val nextIndex = coordinator.queueState.nextIndex(isManualSkip = true)
            when {
                nextIndex != null -> coordinator.loadTrackAt(nextIndex)
                coordinator.queueState.currentTrack != null ->
                    coordinator.advanceToAutoplay(shouldRecordPreviousSkip = true)
            }
        }
    }

    override fun skipPrevious() {
        coordinator.enqueue {
            if (coordinator.queueState.isEmpty) {
                return@enqueue
            }
            if (state.value.positionMs > PlaybackSessionCoordinator.PREVIOUS_RESTART_THRESHOLD_MS) {
                transport.seekNow(PlaybackSessionCoordinator.START_POSITION_MS)
                return@enqueue
            }

            val targetIndex = coordinator.queueState.previousIndex() ?: return@enqueue
            if (targetIndex == coordinator.queueState.currentIndex) {
                transport.seekNow(PlaybackSessionCoordinator.START_POSITION_MS)
            } else {
                coordinator.loadTrackAt(targetIndex)
            }
        }
    }

    override fun jumpToQueueIndex(index: Int) {
        coordinator.enqueue {
            if (coordinator.queueState.trackAt(index) == null) {
                return@enqueue
            }
            val isChangingTrack = index != coordinator.queueState.currentIndex
            coordinator.loadTrackAt(index, shouldRecordPreviousSkip = isChangingTrack)
        }
    }

    override fun setRepeatMode(mode: RepeatMode) {
        coordinator.enqueue {
            coordinator.queueState.repeatMode = mode
            coordinator.syncQueueState()
        }
    }

    override fun cycleRepeatMode() {
        coordinator.enqueue {
            val nextMode =
                when (coordinator.queueState.repeatMode) {
                    RepeatMode.OFF -> RepeatMode.ALL
                    RepeatMode.ALL -> RepeatMode.ONE
                    RepeatMode.ONE -> RepeatMode.OFF
                }
            coordinator.queueState.repeatMode = nextMode
            coordinator.syncQueueState()
        }
    }

    override fun toggleShuffle() {
        coordinator.enqueue {
            coordinator.queueState.toggleShuffle(coordinator.random)
            coordinator.syncQueueState()
            coordinator.persistQueue()
        }
    }

    override fun enqueueTracks(
        tracks: List<Track>,
        playNext: Boolean,
    ) {
        if (tracks.isEmpty()) return
        coordinator.enqueue {
            val timestamp = coordinator.clockEpochMs()
            if (coordinator.queueState.currentTrack == null) {
                val activeIndex =
                    coordinator.queueState.replace(
                        tracks = tracks,
                        startIndex = 0,
                        addedAtEpochMs = timestamp,
                        random = coordinator.random,
                    )
                coordinator.loadTrackAt(activeIndex, shouldRecordPreviousSkip = false)
                return@enqueue
            }
            val ordered = if (playNext) tracks.asReversed() else tracks
            val placement = if (playNext) QueuePlacement.AFTER_CURRENT else QueuePlacement.LAST
            ordered.forEach { track ->
                coordinator.queueState.insert(
                    track = track,
                    addedAtEpochMs = timestamp,
                    placement = placement,
                )
            }
            coordinator.syncQueueState()
            coordinator.persistQueue()
        }
    }

    override fun playNext(track: Track) {
        coordinator.enqueue {
            val index =
                coordinator.queueState.insert(
                    track = track,
                    addedAtEpochMs = coordinator.clockEpochMs(),
                    placement = QueuePlacement.AFTER_CURRENT,
                )
            coordinator.persistQueue()
            coordinator.loadTrackAt(index, shouldRecordPreviousSkip = true)
        }
    }

    override fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        coordinator.enqueue {
            if (coordinator.queueState.move(fromIndex = fromIndex, toIndex = toIndex)) {
                coordinator.syncQueueState()
                coordinator.persistQueue()
            }
        }
    }

    override fun removeFromQueue(index: Int) {
        coordinator.enqueue {
            val previousStatus = state.value.status
            val isActivePlayback =
                previousStatus == PlaybackStatus.PLAYING ||
                    previousStatus == PlaybackStatus.BUFFERING
            if (index == coordinator.queueState.currentIndex) {
                coordinator.historyRecorder.recordSkippedIfEligible(state.value)
            }

            val removal = coordinator.queueState.removeAt(index) ?: return@enqueue
            coordinator.persistQueue()

            when {
                !removal.isRemovedActiveTrack -> {
                    coordinator.syncQueueState()
                }
                removal.nextActiveIndex == PlaybackQueueState.NO_ACTIVE_INDEX -> {
                    coordinator.resetToIdle(nextTrack = null)
                }
                isActivePlayback && !removal.hasPassedQueueEnd -> {
                    coordinator.loadTrackAt(
                        index = removal.nextActiveIndex,
                        shouldRecordPreviousSkip = false,
                    )
                }
                else -> {
                    coordinator.resetToIdle(nextTrack = coordinator.queueState.currentTrack)
                }
            }
        }
    }

    override suspend fun restoreSavedQueue() {
        val isQueueEmpty =
            withContext(coordinator.stateDispatcher) { coordinator.queueState.isEmpty }
        if (!isQueueEmpty) {
            return
        }
        val saved =
            coordinator.stores.queueRepository.loadQueue().getOrElse {
                return
            }
        val restored = coordinator.stores.hydrateSavedItems(saved.items)
        if (restored.isEmpty()) {
            return
        }
        val startIndex =
            restored
                .indexOfFirst { [item, _] -> item.position == saved.currentPosition }
                .coerceAtLeast(PlaybackQueueState.FIRST_INDEX)
        withContext(coordinator.stateDispatcher) {
            if (!coordinator.queueState.isEmpty) {
                return@withContext
            }
            coordinator.queueState.restore(
                entries =
                    restored.map { [item, track] ->
                        RestoredTrackEntry(track = track, addedAtEpochMs = item.addedAtEpochMs)
                    },
                startIndex = startIndex,
                restoredOrigin = saved.origin,
            )
            val currentTrack = restored[startIndex].second
            state.update { current ->
                current.copy(
                    status = PlaybackStatus.IDLE,
                    currentTrack = currentTrack,
                    positionMs = PlaybackSessionCoordinator.START_POSITION_MS,
                    durationMs = currentTrack.durationMs,
                    activeStreamInfo = null,
                    queue = coordinator.queueState.toPlaybackQueue(),
                )
            }
        }
    }
}

private fun PlaybackSessionCoordinator.leaveRemovedSource(sourceRegistry: SourceRegistry) {
    val playback = mutableState.value
    val sourceId = playback.activeStreamInfo?.sourceId ?: return
    if (sourceRegistry.findById(sourceId).isRight()) {
        return
    }
    when (playback.status) {
        PlaybackStatus.PLAYING,
        PlaybackStatus.BUFFERING ->
            loadTrackAt(queueState.currentIndex, shouldRecordPreviousSkip = false)
        PlaybackStatus.IDLE,
        PlaybackStatus.PAUSED,
        PlaybackStatus.ENDED,
        PlaybackStatus.ERROR -> resetToIdle(nextTrack = queueState.currentTrack)
    }
}

private fun PlaybackSessionCoordinator.resetToIdle(nextTrack: Track?) {
    cancelActiveLoad()
    engine.clear()
    mutableState.update {
        PlaybackState(
            status = PlaybackStatus.IDLE,
            currentTrack = nextTrack,
            positionMs = PlaybackSessionCoordinator.START_POSITION_MS,
            durationMs = nextTrack?.durationMs ?: PlaybackSessionCoordinator.START_POSITION_MS,
            activeStreamInfo = null,
            queue = queueState.toPlaybackQueue(),
        )
    }
}

private suspend fun PlaybackStores.hydrateSavedItems(
    items: List<QueueItem>,
): List<Pair<QueueItem, Track>> {
    if (items.isEmpty()) {
        return emptyList()
    }
    val orderedItems = items.sortedBy(QueueItem::position)
    val tracksById =
        trackLookup
            .findTracksByIds(orderedItems.map(QueueItem::trackId))
            .getOrElse {
                return emptyList()
            }
            .associateBy(Track::id)
    return orderedItems.mapNotNull { item ->
        tracksById[item.trackId]?.let { track -> item to track }
    }
}
