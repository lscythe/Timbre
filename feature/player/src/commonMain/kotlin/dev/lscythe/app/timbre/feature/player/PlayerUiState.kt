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
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.common_artwork_style_cover
import dev.lscythe.app.timbre.core.i18n.common_artwork_style_dots
import dev.lscythe.app.timbre.core.i18n.player_artwork_mode_visual
import dev.lscythe.app.timbre.core.model.PlaybackOrigin
import dev.lscythe.app.timbre.core.model.PlaybackStatus
import dev.lscythe.app.timbre.core.model.PlaylistId
import dev.lscythe.app.timbre.core.model.RepeatMode
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.preferences.TimbreSettings
import dev.lscythe.app.timbre.core.ui.model.AudioStreamUi
import dev.lscythe.app.timbre.core.ui.model.PlaybackOriginUi
import dev.lscythe.app.timbre.core.ui.model.PlaylistUi
import dev.lscythe.app.timbre.core.ui.model.TrackUi
import dev.lscythe.app.timbre.core.ui.model.toUi
import dev.lscythe.app.timbre.feature.player.audiodetails.AudioDetailsUi
import dev.lscythe.app.timbre.feature.player.queue.AutoplayMood
import dev.lscythe.app.timbre.feature.player.queue.AutoplayTrackUi
import dev.lscythe.app.timbre.feature.player.queue.formatNextFromHeader
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import org.jetbrains.compose.resources.StringResource

private const val NO_QUEUE_INDEX = -1
private const val ZERO_DURATION_MS = 0L
private const val MIN_PROGRESS = 0f
private const val MAX_PROGRESS = 1f

private val DefaultPlaybackOriginUi = PlaybackOrigin.LibrarySongs.toUi()
private val DefaultNextFromHeaderLabel =
    formatNextFromHeader(origin = PlaybackOrigin.LibrarySongs, upcomingCount = 0)

/** Presentation mode for the Now Playing artwork stage. */
enum class NowPlayingArtworkMode {
    DOTS,
    COVER,
    VISUAL,
}

fun NowPlayingArtworkMode.labelRes(): StringResource =
    when (this) {
        NowPlayingArtworkMode.DOTS -> I18nRes.string.common_artwork_style_dots
        NowPlayingArtworkMode.COVER -> I18nRes.string.common_artwork_style_cover
        NowPlayingArtworkMode.VISUAL -> I18nRes.string.player_artwork_mode_visual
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
    val playedQueueItems: ImmutableList<QueueTrackUi> = persistentListOf(),
    val upcomingQueueItems: ImmutableList<QueueTrackUi> = persistentListOf(),
    val currentQueueIndex: Int = NO_QUEUE_INDEX,
    val nextFromHeaderLabel: UiText = DefaultNextFromHeaderLabel,
    val isAutoplayEnabled: Boolean = true,
    val selectedAutoplayMood: AutoplayMood = AutoplayMood.ALL,
    val autoplayTracks: ImmutableList<AutoplayTrackUi> = persistentListOf(),
    val artworkMode: NowPlayingArtworkMode = NowPlayingArtworkMode.DOTS,
    val isCurrentTrackFavorite: Boolean = false,
    val isBitPerfectEnabled: Boolean = false,
    val isLiveStream: Boolean = false,
    val liveNowPlayingLabel: String? = null,
    val radioPlayer: RadioPlayerUiState? = null,
    val sleepTimerMinutes: Int? = null,
    val playbackOrigin: PlaybackOriginUi = DefaultPlaybackOriginUi,
    val playlists: ImmutableList<PlaylistUi> = persistentListOf(),
) {
    val isPlaying: Boolean
        get() = status == PlaybackStatus.PLAYING

    val isBuffering: Boolean
        get() = status == PlaybackStatus.BUFFERING

    /**
     * True whenever playback is actively playing or preparing/buffering the next track so transport
     * Play/Pause buttons stay steady on Pause during track swipes without flickering.
     */
    val isPlaybackActive: Boolean
        get() = status == PlaybackStatus.PLAYING || status == PlaybackStatus.BUFFERING

    val nextUpTrack: QueueTrackUi?
        get() =
            when {
                repeatMode == RepeatMode.ONE && currentQueueIndex in queueItems.indices ->
                    queueItems[currentQueueIndex]
                currentQueueIndex in queueItems.indices &&
                    currentQueueIndex < queueItems.lastIndex -> queueItems[currentQueueIndex + 1]
                queueItems.isNotEmpty() && repeatMode == RepeatMode.ALL -> queueItems.first()
                else -> autoplayTracks.firstOrNull()?.toPreviewQueueTrackUi(queueItems.size)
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

internal fun AutoplayTrackUi.toPreviewQueueTrackUi(index: Int): QueueTrackUi =
    QueueTrackUi(
        index = index,
        trackId = trackId,
        title = title,
        artistDisplayName = artistDisplayName,
        albumTitle = null,
        artworkUri = artworkUri,
        durationMs = ZERO_DURATION_MS,
        isCurrent = false,
        entryKey = "autoplay_preview_${trackId.value}",
    )

sealed interface PlayerPlaylistAction {
    data class SaveCurrentTrackToPlaylists(
        val playlistIds: List<PlaylistId>,
        val onComplete: (UiText) -> Unit,
    ) : PlayerPlaylistAction

    data class CreatePlaylistWithCurrentTrack(
        val name: String,
        val description: String?,
        val artworkUri: String?,
        val onComplete: (UiText) -> Unit,
    ) : PlayerPlaylistAction
}

@Immutable
data class RadioQueueStationUi(
    val index: Int,
    val stationId: String,
    val name: String,
    val monogram: String,
    val frequencyLabel: String?,
    val genre: String,
    val isCurrent: Boolean,
)

@Immutable
data class RadioPlayerUiState(
    val stationId: String,
    val stationName: String,
    val monogram: String,
    val frequencyLabel: String?,
    val cityName: String,
    val cityTimeZoneId: String?,
    val genre: String,
    val showTitle: String,
    val showSubtitle: String,
    val streamUrl: String,
    val homepageUrl: String?,
    val nextStationFrequencyLabel: String?,
    val nextStationName: String?,
    val queueCityName: String?,
    val cityStations: ImmutableList<RadioQueueStationUi>,
)
