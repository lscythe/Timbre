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

package dev.lscythe.app.timbre.core.ui.track

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.lscythe.app.timbre.core.ui.artwork.TimbreArtwork
import dev.lscythe.app.timbre.core.ui.artwork.TimbreArtworkDefaults
import dev.lscythe.app.timbre.core.ui.artwork.rememberTimbreArtworkDefaults
import dev.lscythe.app.timbre.core.ui.model.TrackUi

private const val MILLIS_PER_SECOND = 1_000L
private const val SECONDS_PER_MINUTE = 60L
private const val MINUTES_PER_HOUR = 60L
private const val TWO_DIGIT_THRESHOLD = 10L
private const val PLAYING_OVERLAY_ENTER_MS = 160
private const val PLAYING_OVERLAY_EXIT_MS = 140
private val TrackArtworkSize = 48.dp
private val TrackRowHeight = 64.dp
private val TrackRowHorizontalPadding = 16.dp
private val TrackRowVerticalPadding = 8.dp
private val TrackRowContentSpacing = 16.dp
private val TrackMetadataSpacing = 2.dp

/**
 * Pre-resolved text styles and artwork defaults hoisted above lazy lists so each [TrackRow] avoids
 * per-item Material theme lookups and `TextStyle.merge` allocations during fast scrolling.
 */
@Immutable
class TrackRowStyle(
    val titleStyle: TextStyle,
    val playingTitleStyle: TextStyle,
    val subtitleStyle: TextStyle,
    val durationStyle: TextStyle,
    val artworkDefaults: TimbreArtworkDefaults,
)

/** Remembers [TrackRowStyle] once per list container. */
@Composable
fun rememberTrackRowStyle(
    artworkDefaults: TimbreArtworkDefaults = rememberTimbreArtworkDefaults(),
): TrackRowStyle {
    val typography = MaterialTheme.typography
    val colorScheme = MaterialTheme.colorScheme
    return remember(typography, colorScheme, artworkDefaults) {
        TrackRowStyle(
            titleStyle = typography.bodyLarge.copy(color = colorScheme.onSurface),
            playingTitleStyle = typography.bodyLarge.copy(color = colorScheme.primary),
            subtitleStyle = typography.bodyMedium.copy(color = colorScheme.onSurfaceVariant),
            durationStyle = typography.labelMedium.copy(color = colorScheme.onSurfaceVariant),
            artworkDefaults = artworkDefaults,
        )
    }
}

/**
 * Displays a single [track] row with artwork, title, artist and optional album subtitle, and
 * formatted duration. The current track gets an accented title and the [PlayingIndicator] over its
 * dimmed artwork, animated while [playbackState] is [TrackPlaybackState.PLAYING].
 */
@Composable
fun TrackRow(
    track: TrackUi,
    playbackState: TrackPlaybackState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: TrackRowStyle = rememberTrackRowStyle(),
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .height(TrackRowHeight)
                .clickable(onClick = onClick)
                .padding(
                    horizontal = TrackRowHorizontalPadding,
                    vertical = TrackRowVerticalPadding,
                ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(TrackRowContentSpacing),
    ) {
        TrackRowArtwork(
            artworkUri = track.artworkUri,
            glyphSeed = track.glyphSeed,
            playbackState = playbackState,
            artworkDefaults = style.artworkDefaults,
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(TrackMetadataSpacing),
        ) {
            BasicText(
                text = track.title,
                style =
                    if (playbackState == TrackPlaybackState.INACTIVE) {
                        style.titleStyle
                    } else {
                        style.playingTitleStyle
                    },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (track.subtitle.isNotEmpty()) {
                BasicText(
                    text = track.subtitle,
                    style = style.subtitleStyle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        BasicText(
            text = track.formattedDuration,
            style = style.durationStyle,
            maxLines = 1,
        )
    }
}

@Composable
private fun TrackRowArtwork(
    artworkUri: String?,
    glyphSeed: String,
    playbackState: TrackPlaybackState,
    artworkDefaults: TimbreArtworkDefaults,
) {
    Box(modifier = Modifier.size(TrackArtworkSize), contentAlignment = Alignment.Center) {
        TimbreArtwork(
            artworkUri = artworkUri,
            contentDescription = null,
            glyphSeed = glyphSeed,
            modifier = Modifier.matchParentSize(),
            defaults = artworkDefaults,
        )
        AnimatedVisibility(
            visible = playbackState != TrackPlaybackState.INACTIVE,
            enter = fadeIn(tween(PLAYING_OVERLAY_ENTER_MS)),
            exit = fadeOut(tween(PLAYING_OVERLAY_EXIT_MS)),
            modifier = Modifier.matchParentSize(),
        ) {
            PlayingArtworkOverlay(
                isPlaying = playbackState == TrackPlaybackState.PLAYING,
                shape = artworkDefaults.shape,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/**
 * Formats [durationMs] into `m:ss` (under one hour) or `h:mm:ss` (one hour or longer). Negative
 * durations are clamped to `0:00`.
 */
fun formatDurationMs(durationMs: Long): String {
    val totalSeconds = durationMs.coerceAtLeast(0L) / MILLIS_PER_SECOND
    val hours = totalSeconds / (SECONDS_PER_MINUTE * MINUTES_PER_HOUR)
    val minutes = totalSeconds / SECONDS_PER_MINUTE % MINUTES_PER_HOUR
    val seconds = totalSeconds % SECONDS_PER_MINUTE
    val paddedSeconds = seconds.padTwoDigits()
    return if (hours > 0L) {
        "$hours:${minutes.padTwoDigits()}:$paddedSeconds"
    } else {
        "$minutes:$paddedSeconds"
    }
}

private fun Long.padTwoDigits(): String = if (this < TWO_DIGIT_THRESHOLD) "0$this" else "$this"
