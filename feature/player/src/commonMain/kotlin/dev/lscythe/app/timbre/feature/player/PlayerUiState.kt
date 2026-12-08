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
import dev.lscythe.app.timbre.core.model.PlaybackStatus
import dev.lscythe.app.timbre.core.model.RepeatMode
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.preferences.TimbreSettings
import dev.lscythe.app.timbre.core.ui.model.AudioStreamUi
import dev.lscythe.app.timbre.core.ui.model.PlaybackOriginAction
import dev.lscythe.app.timbre.core.ui.model.PlaybackOriginUi
import dev.lscythe.app.timbre.core.ui.model.TrackUi
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

private const val NO_QUEUE_INDEX = -1
private const val ZERO_DURATION_MS = 0L
private const val MIN_PROGRESS = 0f
private const val MAX_PROGRESS = 1f

private val DefaultPlaybackOriginUi =
    PlaybackOriginUi(
        headerLabel = "YOUR LIBRARY · SONGS",
        contentDescription = "Open Library Songs",
        action = PlaybackOriginAction.OpenLibrarySongs,
    )

/** Presentation mode for the Now Playing artwork stage. */
enum class NowPlayingArtworkMode(val label: String) {
    DOTS("DOTS"),
    COVER("COVER"),
    VISUAL("VISUAL"),
}

/** Immutable UI snapshot rendered by the mini-player bar, Now Playing screen, and sheets. */
@Immutable
data class PlayerUiState(
    val currentTrack: TrackUi? = null,
    val status: PlaybackStatus = PlaybackStatus.IDLE,
    val positionMs: Long = ZERO_DURATION_MS,
    val durationMs: Long = ZERO_DURATION_MS,
    val activeStream: AudioStreamUi? = null,
    val audioDetails: AudioDetailsUi? = null,
    val streamInfoBadgeTemplate: String = TimbreSettings.DEFAULT_STREAM_INFO_BADGE_TEMPLATE,
    val formattedStreamBadge: String = "",
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val isShuffled: Boolean = false,
    val queueItems: ImmutableList<QueueTrackUi> = persistentListOf(),
    val upcomingQueueItems: ImmutableList<QueueTrackUi> = persistentListOf(),
    val currentQueueIndex: Int = NO_QUEUE_INDEX,
    val nextFromHeaderLabel: String = "NEXT FROM YOUR LIBRARY · 0",
    val selectedAutoplayMood: AutoplayMood = AutoplayMood.ALL,
    val autoplayTracks: ImmutableList<AutoplayTrackUi> = persistentListOf(),
    val artworkMode: NowPlayingArtworkMode = NowPlayingArtworkMode.DOTS,
    val isCurrentTrackFavorite: Boolean = false,
    val isBitPerfectEnabled: Boolean = false,
    val playbackOrigin: PlaybackOriginUi = DefaultPlaybackOriginUi,
) {
    val isPlaying: Boolean
        get() = status == PlaybackStatus.PLAYING

    val nextUpTrack: QueueTrackUi?
        get() =
            when {
                queueItems.size <= 1 || currentQueueIndex !in queueItems.indices -> null
                currentQueueIndex < queueItems.lastIndex -> queueItems[currentQueueIndex + 1]
                repeatMode == RepeatMode.ALL -> queueItems.first()
                else -> null
            }

    val remainingQueueCount: Int
        get() =
            if (currentQueueIndex !in queueItems.indices) {
                queueItems.size
            } else {
                (queueItems.lastIndex - currentQueueIndex).coerceAtLeast(0)
            }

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
    val albumTitle: String? = null,
    val artworkUri: String?,
    val durationMs: Long,
    val isCurrent: Boolean,
    val entryKey: String = "${trackId.value}_$index",
)
