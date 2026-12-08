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

import androidx.compose.runtime.Immutable
import dev.lscythe.app.timbre.core.model.AudioStreamInfo
import dev.lscythe.app.timbre.core.model.PlaybackStatus
import dev.lscythe.app.timbre.core.model.RepeatMode
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.preferences.TimbreSettings
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

private const val NO_QUEUE_INDEX = -1
private const val ZERO_DURATION_MS = 0L
private const val MIN_PROGRESS = 0f
private const val MAX_PROGRESS = 1f

/** Immutable UI snapshot rendered by the mini-player bar, Now Playing screen, and queue sheet. */
@Immutable
data class PlayerUiState(
    val currentTrack: Track? = null,
    val status: PlaybackStatus = PlaybackStatus.IDLE,
    val positionMs: Long = ZERO_DURATION_MS,
    val durationMs: Long = ZERO_DURATION_MS,
    val activeStreamInfo: AudioStreamInfo? = null,
    val streamInfoBadgeTemplate: String = TimbreSettings.DEFAULT_STREAM_INFO_BADGE_TEMPLATE,
    val formattedStreamBadge: String = "",
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val isShuffled: Boolean = false,
    val queueItems: ImmutableList<QueueTrackUi> = persistentListOf(),
    val currentQueueIndex: Int = NO_QUEUE_INDEX,
) {
    val isPlaying: Boolean
        get() = status == PlaybackStatus.PLAYING

    val progressFraction: Float
        get() =
            if (durationMs > ZERO_DURATION_MS) {
                (positionMs.toFloat() / durationMs.toFloat()).coerceIn(MIN_PROGRESS, MAX_PROGRESS)
            } else {
                MIN_PROGRESS
            }
}

/** Hydrated queue row model for the Now Playing queue bottom sheet. */
@Immutable
data class QueueTrackUi(
    val index: Int,
    val trackId: TrackId,
    val title: String,
    val artistDisplayName: String,
    val artworkUri: String?,
    val durationMs: Long,
    val isCurrent: Boolean,
)
