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

package dev.lscythe.app.timbre.core.audio

import dev.lscythe.app.timbre.core.model.PlaybackStatus
import kotlinx.coroutines.flow.update

/** Transport controls for starting, pausing, seeking, and stopping audio playback. */
interface PlaybackTransport {
    fun play()

    fun pause()

    fun togglePlayPause()

    fun seekTo(positionMs: Long)

    fun stop()
}

internal class DefaultPlaybackTransport(
    private val coordinator: PlaybackSessionCoordinator,
) : PlaybackTransport {
    override fun play() = coordinator.enqueue(::playNow)

    override fun pause() = coordinator.enqueue(::pauseNow)

    override fun togglePlayPause() {
        coordinator.enqueue {
            when (coordinator.mutableState.value.status) {
                PlaybackStatus.PLAYING,
                PlaybackStatus.BUFFERING -> pauseNow()
                PlaybackStatus.IDLE,
                PlaybackStatus.PAUSED,
                PlaybackStatus.ENDED,
                PlaybackStatus.ERROR -> playNow()
            }
        }
    }

    override fun seekTo(positionMs: Long) = coordinator.enqueue { seekNow(positionMs) }

    override fun stop() = coordinator.enqueue(::stopNow)

    fun seekNow(positionMs: Long) {
        val current = coordinator.mutableState.value
        if (current.currentTrack == null) {
            return
        }
        val clampedPosition =
            if (current.durationMs > PlaybackSessionCoordinator.START_POSITION_MS) {
                positionMs.coerceIn(
                    PlaybackSessionCoordinator.START_POSITION_MS,
                    current.durationMs,
                )
            } else {
                positionMs.coerceAtLeast(PlaybackSessionCoordinator.START_POSITION_MS)
            }
        coordinator.mutableState.update { state -> state.copy(positionMs = clampedPosition) }
        coordinator.engine.seekTo(clampedPosition)
    }

    fun stopNow() {
        coordinator.cancelActiveLoad()
        coordinator.historyRecorder.recordSkippedIfEligible(coordinator.mutableState.value)
        coordinator.engine.clear()
        coordinator.mutableState.update { current ->
            current.copy(
                status = PlaybackStatus.IDLE,
                currentTrack = null,
                positionMs = PlaybackSessionCoordinator.START_POSITION_MS,
                durationMs = PlaybackSessionCoordinator.START_POSITION_MS,
                activeStreamInfo = null,
            )
        }
    }

    private fun playNow() {
        val current = coordinator.mutableState.value
        val hasCurrentTrack = current.currentTrack != null
        val isReloadRequired =
            !hasCurrentTrack ||
                current.status == PlaybackStatus.IDLE ||
                current.status == PlaybackStatus.ERROR
        val targetIndex =
            coordinator.queueState.currentIndex.coerceAtLeast(PlaybackQueueState.FIRST_INDEX)
        when {
            isReloadRequired && !coordinator.queueState.isEmpty ->
                coordinator.loadTrackAt(targetIndex, shouldRecordPreviousSkip = false)
            !hasCurrentTrack -> Unit
            current.status == PlaybackStatus.ENDED -> coordinator.replayCurrentTrack()
            else -> coordinator.engine.play()
        }
    }

    private fun pauseNow() {
        if (coordinator.mutableState.value.currentTrack == null) {
            return
        }
        coordinator.engine.pause()
    }
}
