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

import dev.lscythe.app.timbre.core.common.AppDispatchers
import dev.lscythe.app.timbre.core.model.PlayEvent
import dev.lscythe.app.timbre.core.model.PlaybackState
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.domain.library.PlayHistoryStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Tracks single-session play history deduplication and persists play events on IO. */
internal class PlayHistoryRecorder(
    private val store: PlayHistoryStore,
    private val dispatchers: AppDispatchers,
    private val scope: CoroutineScope,
    private val clockEpochMs: () -> Long,
) {
    private var activeTrackStartedAtEpochMs: Long = START_TIME_MS
    private var hasRecordedCurrentSession: Boolean = false

    fun startNewSession() {
        activeTrackStartedAtEpochMs = clockEpochMs()
        hasRecordedCurrentSession = false
    }

    fun recordSkippedIfEligible(state: PlaybackState) {
        if (
            state.currentTrack != null &&
                !hasRecordedCurrentSession &&
                state.positionMs >= MIN_PLAY_EVENT_DURATION_MS
        ) {
            record(
                state = state,
                isCompleted = false,
                isSkipped = true,
                playedDurationMs = state.positionMs,
            )
        }
    }

    fun recordCompleted(state: PlaybackState) {
        if (state.currentTrack != null && !hasRecordedCurrentSession) {
            record(
                state = state,
                isCompleted = true,
                isSkipped = false,
                playedDurationMs = state.positionMs.coerceAtLeast(state.durationMs),
            )
        }
    }

    private fun record(
        state: PlaybackState,
        isCompleted: Boolean,
        isSkipped: Boolean,
        playedDurationMs: Long,
    ) {
        val track = state.currentTrack ?: return
        val sourceId =
            state.activeStreamInfo?.sourceId
                ?: track.sources.firstOrNull()?.sourceId
                ?: SourceId(PlaybackQueueState.UNKNOWN_SOURCE)
        hasRecordedCurrentSession = true
        val event =
            PlayEvent(
                trackId = track.id,
                sourceId = sourceId,
                startedAtEpochMs = activeTrackStartedAtEpochMs,
                playedDurationMs = playedDurationMs,
                isCompleted = isCompleted,
                isSkipped = isSkipped,
            )
        scope.launch(dispatchers.io) { store.recordPlayEvent(event) }
    }

    companion object {
        const val MIN_PLAY_EVENT_DURATION_MS: Long = 5_000L
        private const val START_TIME_MS: Long = 0L
    }
}
