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

import dev.lscythe.app.timbre.core.audio.AudioEngineEvent
import dev.lscythe.app.timbre.core.audio.PlatformAudioEngine
import dev.lscythe.app.timbre.core.audio.ResolvedAudioStream
import dev.lscythe.app.timbre.core.common.AppDispatchers
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.model.AudioCodecCatalog
import dev.lscythe.app.timbre.core.model.AudioStreamInfo
import dev.lscythe.app.timbre.core.model.PlaybackState
import dev.lscythe.app.timbre.core.model.PlaybackStatus
import dev.lscythe.app.timbre.core.model.RepeatMode
import dev.lscythe.app.timbre.core.preferences.TimbreSettingsRepository
import dev.lscythe.app.timbre.domain.playback.AutoplayContinuation
import dev.lscythe.app.timbre.domain.playback.SavedQueue
import kotlin.random.Random
import kotlin.time.Clock
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal class PlaybackSessionCoordinator(
    val engine: PlatformAudioEngine,
    private val streamResolver: StreamResolver,
    private val settingsRepository: TimbreSettingsRepository,
    val stores: PlaybackStores,
    val dispatchers: AppDispatchers,
    val scope: CoroutineScope,
    val isMeteredNetwork: () -> Boolean = { false },
    val clockEpochMs: () -> Long = { Clock.System.now().toEpochMilliseconds() },
    val random: Random = Random.Default,
) {
    val stateDispatcher: CoroutineDispatcher =
        dispatchers.default.limitedParallelism(SINGLE_THREAD_PARALLELISM)
    val queueState: PlaybackQueueState = PlaybackQueueState()
    val mutableState: MutableStateFlow<PlaybackState> = MutableStateFlow(PlaybackState())
    val historyRecorder: PlayHistoryRecorder =
        PlayHistoryRecorder(
            store = stores.playHistoryStore,
            dispatchers = dispatchers,
            scope = scope,
            clockEpochMs = clockEpochMs,
        )

    private val commandChannel = Channel<() -> Unit>(Channel.UNLIMITED)
    private val queueSnapshots = Channel<SavedQueue>(Channel.CONFLATED)
    private val errorEvents =
        MutableSharedFlow<AppError.Playback>(extraBufferCapacity = ERROR_BUFFER_CAPACITY)
    val errors: Flow<AppError.Playback> = errorEvents.asSharedFlow()

    private var activeLoadJob: Job? = null
    private var loadGeneration: Long = INITIAL_GENERATION
    private var isAwaitingEngineLoad: Boolean = false
    var autoplayProvider: (() -> AutoplayContinuation?)? = null

    init {
        scope.launch(stateDispatcher) {
            for (command in commandChannel) {
                command()
            }
        }
        scope.launch(stateDispatcher) {
            engine.events.collect { event -> handleEngineEvent(event) }
        }
        scope.launch(dispatchers.io) {
            for (snapshot in queueSnapshots) {
                stores.queueRepository.saveQueue(snapshot)
            }
        }
    }

    fun enqueue(action: () -> Unit) {
        commandChannel.trySend(action)
    }

    fun loadTrackAt(index: Int, shouldRecordPreviousSkip: Boolean = true) {
        if (!queueState.setCurrentIndex(index)) {
            return
        }
        val track = queueState.trackAt(index) ?: return
        persistQueue()
        if (shouldRecordPreviousSkip) {
            historyRecorder.recordSkippedIfEligible(mutableState.value)
        }
        cancelActiveLoad()
        val generation = ++loadGeneration
        isAwaitingEngineLoad = true
        engine.stop()
        historyRecorder.startNewSession()

        mutableState.value =
            PlaybackState(
                status = PlaybackStatus.BUFFERING,
                currentTrack = track,
                positionMs = START_POSITION_MS,
                durationMs = track.durationMs,
                activeStreamInfo = null,
                queue = queueState.toPlaybackQueue(),
            )

        activeLoadJob =
            scope.launch(stateDispatcher) {
                val settings = settingsRepository.settings.first()
                if (generation != loadGeneration) {
                    return@launch
                }
                val resolution =
                    streamResolver.resolveAndPlay(
                        track = track,
                        settings = settings,
                        engine = engine,
                        isMeteredNetwork = isMeteredNetwork(),
                        onBeforeLoad = { resolved -> onEngineLoadTransition(generation, resolved) },
                        onLoadFailed = { onEngineLoadTransition(generation, resolved = null) },
                    )
                if (generation != loadGeneration) {
                    return@launch
                }
                resolution.onLeft { exhausted ->
                    isAwaitingEngineLoad = false
                    reportError(exhausted)
                }
            }
    }

    fun replayCurrentTrack() {
        historyRecorder.startNewSession()
        mutableState.update { current -> current.copy(positionMs = START_POSITION_MS) }
        engine.seekTo(START_POSITION_MS)
        engine.play()
    }

    fun cancelActiveLoad() {
        activeLoadJob?.cancel()
        activeLoadJob = null
        loadGeneration++
        isAwaitingEngineLoad = false
    }

    fun persistQueue() {
        queueSnapshots.trySend(queueState.toSavedQueue())
    }

    fun syncQueueState() {
        mutableState.update { current -> current.copy(queue = queueState.toPlaybackQueue()) }
    }

    private fun onEngineLoadTransition(generation: Long, resolved: ResolvedAudioStream?) {
        if (generation != loadGeneration) {
            return
        }
        isAwaitingEngineLoad = resolved == null
        if (resolved != null) {
            historyRecorder.startNewSession()
        }
        mutableState.update { current -> current.copy(activeStreamInfo = resolved?.streamInfo) }
    }

    private fun handleEngineEvent(event: AudioEngineEvent) {
        if (isAwaitingEngineLoad) {
            return
        }
        when (event) {
            AudioEngineEvent.Buffering -> updateActiveStatus(PlaybackStatus.BUFFERING)
            AudioEngineEvent.Playing -> updateActiveStatus(PlaybackStatus.PLAYING)
            AudioEngineEvent.Paused -> updateActiveStatus(PlaybackStatus.PAUSED)
            is AudioEngineEvent.PositionUpdated -> updatePosition(event)
            is AudioEngineEvent.StreamTelemetryUpdated -> mutableState.applyStreamTelemetry(event)
            AudioEngineEvent.Ended -> handleTrackEnded()
            is AudioEngineEvent.Error -> reportError(event.error)
        }
    }

    private fun updateActiveStatus(status: PlaybackStatus) {
        mutableState.update { current ->
            if (current.currentTrack == null) current else current.copy(status = status)
        }
    }

    private fun updatePosition(event: AudioEngineEvent.PositionUpdated) {
        mutableState.update { current ->
            if (current.currentTrack == null) {
                current
            } else {
                val resolvedDuration =
                    if (event.durationMs > START_POSITION_MS) {
                        event.durationMs
                    } else {
                        current.currentTrack?.durationMs ?: current.durationMs
                    }
                current.copy(
                    positionMs = event.positionMs.coerceAtLeast(START_POSITION_MS),
                    durationMs = resolvedDuration,
                )
            }
        }
    }

    private fun reportError(error: AppError.Playback) {
        mutableState.update { current ->
            current.copy(status = PlaybackStatus.ERROR, activeStreamInfo = null)
        }
        errorEvents.tryEmit(error)
    }

    private fun handleTrackEnded() {
        val current = mutableState.value
        if (current.currentTrack == null) {
            return
        }
        historyRecorder.recordCompleted(current)

        if (queueState.repeatMode == RepeatMode.ONE) {
            replayCurrentTrack()
            return
        }

        val nextIndex = queueState.nextIndex(isManualSkip = false)
        if (nextIndex != null) {
            loadTrackAt(nextIndex, shouldRecordPreviousSkip = false)
        } else if (!advanceToAutoplay(shouldRecordPreviousSkip = false)) {
            mutableState.update { state ->
                state.copy(
                    status = PlaybackStatus.ENDED,
                    positionMs = state.durationMs,
                )
            }
        }
    }

    companion object {
        const val START_POSITION_MS: Long = 0L
        const val PREVIOUS_RESTART_THRESHOLD_MS: Long = 3_000L
        private const val SINGLE_THREAD_PARALLELISM: Int = 1
        private const val INITIAL_GENERATION: Long = 0L
        private const val ERROR_BUFFER_CAPACITY: Int = 16
    }
}

internal fun PlaybackSessionCoordinator.advanceToAutoplay(
    shouldRecordPreviousSkip: Boolean,
): Boolean {
    val continuation = autoplayProvider?.invoke() ?: return false
    val firstAutoplayIndex =
        queueState.appendAutoplay(
            tracks = continuation.tracks,
            addedAtEpochMs = clockEpochMs(),
            origin = continuation.origin,
        ) ?: return false
    loadTrackAt(firstAutoplayIndex, shouldRecordPreviousSkip = shouldRecordPreviousSkip)
    return true
}

private fun MutableStateFlow<PlaybackState>.applyStreamTelemetry(
    event: AudioEngineEvent.StreamTelemetryUpdated,
) {
    update { current ->
        val stream = current.activeStreamInfo ?: return@update current
        val updated = stream.mergeTelemetry(event)
        if (updated == stream) current else current.copy(activeStreamInfo = updated)
    }
}

internal fun AudioStreamInfo.mergeTelemetry(
    event: AudioEngineEvent.StreamTelemetryUpdated,
): AudioStreamInfo {
    val resolvedCodec = event.codec?.takeIf(String::isNotBlank) ?: codec
    val resolvedSampleRate = event.sampleRateHz.positiveOr(sampleRateHz)
    val resolvedBitDepth =
        AudioCodecCatalog.effectiveBitDepth(resolvedCodec, event.bitDepth ?: bitDepth)
    val resolvedChannels = event.channelCount.positiveOr(channelCount)
    val resolvedBitrate = event.bitrateKbps.positiveOr(bitrateKbps)
    val resolvedLiveBitrate = event.liveBitrateKbps.positiveOr(liveBitrateKbps)
    val resolvedContainer = event.containerFormat?.takeIf(String::isNotBlank) ?: containerFormat
    val hasLiveDelta =
        resolvedLiveBitrate != null &&
            resolvedBitrate != null &&
            resolvedLiveBitrate != resolvedBitrate
    return copy(
        codec = resolvedCodec,
        sampleRateHz = resolvedSampleRate,
        bitDepth = resolvedBitDepth,
        channelCount = resolvedChannels,
        bitrateKbps = resolvedBitrate,
        liveBitrateKbps = resolvedLiveBitrate,
        isVariableBitrate =
            isVariableBitrate ||
                AudioCodecCatalog.isVariableBitrateCodec(resolvedCodec) ||
                hasLiveDelta,
        containerFormat = resolvedContainer,
        quality =
            AudioCodecCatalog.classifyQuality(
                codec = resolvedCodec,
                sampleRateHz = resolvedSampleRate,
                bitDepth = resolvedBitDepth,
                bitrateKbps = resolvedBitrate,
            ),
    )
}

private fun Int?.positiveOr(fallback: Int?): Int? = this?.takeIf { it > 0 } ?: fallback
