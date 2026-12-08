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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.lscythe.app.timbre.core.model.RepeatMode
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.ui.StreamInfoBadge
import dev.lscythe.app.timbre.core.ui.TimbreArtwork
import dev.lscythe.app.timbre.core.ui.formatDurationMs

private const val NOW_PLAYING_ARTWORK_DECODE_SIZE_PX = 768
private val TopBarHorizontalPadding = 12.dp
private val TopBarVerticalPadding = 8.dp
private val PlayerContentMaxWidth = 480.dp
private val ArtworkMaxWidth = 320.dp
private val PlayerHorizontalPadding = 24.dp
private val PlayerVerticalPadding = 16.dp
private val PlayerSectionSpacing = 20.dp
private val MetadataSpacing = 6.dp
private val TransportSpacing = 8.dp
private val PlayPauseMinHeight = 48.dp
private val PlayPauseContentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)
private val EmptyStatePadding = 24.dp
private val EmptyStateSpacing = 8.dp

/** Stateless Now Playing screen displaying artwork, seek controls, and transport controls. */
@Composable
fun NowPlayingScreen(
    uiState: PlayerUiState,
    onNavigateBack: () -> Unit,
    onOpenQueue: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    onSeek: (Long) -> Unit,
    onCycleRepeatMode: () -> Unit,
    onToggleShuffle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        NowPlayingTopBar(
            queueCount = uiState.queueItems.size,
            onNavigateBack = onNavigateBack,
            onOpenQueue = onOpenQueue,
            modifier = Modifier.fillMaxWidth(),
        )

        val currentTrack = uiState.currentTrack
        if (currentTrack == null) {
            NowPlayingEmptyState(modifier = Modifier.weight(1f).fillMaxWidth())
        } else {
            NowPlayingBody(
                track = currentTrack,
                uiState = uiState,
                onTogglePlayPause = onTogglePlayPause,
                onSkipPrevious = onSkipPrevious,
                onSkipNext = onSkipNext,
                onSeek = onSeek,
                onCycleRepeatMode = onCycleRepeatMode,
                onToggleShuffle = onToggleShuffle,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun NowPlayingTopBar(
    queueCount: Int,
    onNavigateBack: () -> Unit,
    onOpenQueue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier.padding(
                horizontal = TopBarHorizontalPadding,
                vertical = TopBarVerticalPadding,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextButton(onClick = onNavigateBack) { Text(text = "Back") }
        Text(
            text = "Now Playing",
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = onOpenQueue) { Text(text = "Queue ($queueCount)") }
    }
}

@Composable
private fun NowPlayingBody(
    track: Track,
    uiState: PlayerUiState,
    onTogglePlayPause: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    onSeek: (Long) -> Unit,
    onCycleRepeatMode: () -> Unit,
    onToggleShuffle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val subtitle =
        remember(track.artistDisplayName, track.albumTitle) {
            buildTrackSubtitle(
                artistDisplayName = track.artistDisplayName,
                albumTitle = track.albumTitle,
            )
        }

    Box(
        modifier = modifier.verticalScroll(rememberScrollState()),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier =
                Modifier.fillMaxWidth()
                    .widthIn(max = PlayerContentMaxWidth)
                    .padding(
                        horizontal = PlayerHorizontalPadding,
                        vertical = PlayerVerticalPadding,
                    ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(PlayerSectionSpacing),
        ) {
            TimbreArtwork(
                artworkUri = track.artworkUri,
                contentDescription = track.title,
                modifier = Modifier.fillMaxWidth().widthIn(max = ArtworkMaxWidth).aspectRatio(1f),
                decodeSizePx = NOW_PLAYING_ARTWORK_DECODE_SIZE_PX,
            )

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(MetadataSpacing),
            ) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitle.isNotEmpty()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                val activeStreamInfo = uiState.activeStreamInfo
                if (activeStreamInfo != null) {
                    StreamInfoBadge(
                        streamInfo = activeStreamInfo,
                        template = uiState.streamInfoBadgeTemplate,
                    )
                }
            }

            SeekBarSection(
                trackId = track.id,
                positionMs = uiState.positionMs,
                durationMs = uiState.durationMs,
                onSeek = onSeek,
                modifier = Modifier.fillMaxWidth(),
            )

            TransportControlsRow(
                isPlaying = uiState.isPlaying,
                isShuffled = uiState.isShuffled,
                repeatMode = uiState.repeatMode,
                onToggleShuffle = onToggleShuffle,
                onSkipPrevious = onSkipPrevious,
                onTogglePlayPause = onTogglePlayPause,
                onSkipNext = onSkipNext,
                onCycleRepeatMode = onCycleRepeatMode,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SeekBarSection(
    trackId: TrackId,
    positionMs: Long,
    durationMs: Long,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isSeeking by remember(trackId) { mutableStateOf(false) }
    var dragPositionMs by remember(trackId) { mutableLongStateOf(0L) }
    val safeDurationMs = durationMs.coerceAtLeast(0L)
    val displayPositionMs =
        if (isSeeking) {
            dragPositionMs
        } else {
            positionMs.coerceIn(0L, safeDurationMs)
        }
    val sliderMax = safeDurationMs.coerceAtLeast(1L).toFloat()
    val sliderValue =
        if (safeDurationMs > 0L) {
            displayPositionMs.coerceIn(0L, safeDurationMs).toFloat()
        } else {
            0f
        }
    val sliderState =
        remember(trackId, sliderMax) {
            SliderState(value = sliderValue, trackRange = 0f..sliderMax)
        }

    SideEffect {
        if (!isSeeking) {
            sliderState.value = sliderValue
        }
    }

    Column(modifier = modifier) {
        Slider(
            state = sliderState,
            onValueChange = { nextValue ->
                isSeeking = true
                val clamped = nextValue.toLong().coerceIn(0L, safeDurationMs)
                dragPositionMs = clamped
                sliderState.value = clamped.toFloat()
            },
            onValueChangeFinished = {
                if (isSeeking) {
                    onSeek(dragPositionMs)
                    isSeeking = false
                }
            },
            enabled = safeDurationMs > 0L,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = formatDurationMs(displayPositionMs),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = formatDurationMs(safeDurationMs),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TransportControlsRow(
    isPlaying: Boolean,
    isShuffled: Boolean,
    repeatMode: RepeatMode,
    onToggleShuffle: () -> Unit,
    onSkipPrevious: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onCycleRepeatMode: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val repeatLabel = repeatMode.displayLabel()

    FlowRow(
        modifier = modifier,
        horizontalArrangement =
            Arrangement.spacedBy(TransportSpacing, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(TransportSpacing),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        FilterChip(
            selected = isShuffled,
            onClick = onToggleShuffle,
            label = { Text(text = "Shuffle", maxLines = 1) },
        )
        OutlinedButton(onClick = onSkipPrevious) { Text(text = "Prev", maxLines = 1) }
        FilledTonalButton(
            onClick = onTogglePlayPause,
            contentPadding = PlayPauseContentPadding,
            modifier = Modifier.heightIn(min = PlayPauseMinHeight),
        ) {
            Text(
                text = if (isPlaying) "Pause" else "Play",
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
            )
        }
        OutlinedButton(onClick = onSkipNext) { Text(text = "Next", maxLines = 1) }
        FilterChip(
            selected = repeatMode != RepeatMode.OFF,
            onClick = onCycleRepeatMode,
            label = { Text(text = repeatLabel, maxLines = 1) },
            modifier = Modifier.semantics { contentDescription = "Repeat mode: $repeatLabel" },
        )
    }
}

@Composable
private fun NowPlayingEmptyState(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.padding(EmptyStatePadding),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(EmptyStateSpacing),
        ) {
            Text(
                text = "Nothing playing",
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
            )
            Text(
                text = "Choose a track from your library to start listening.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

private fun buildTrackSubtitle(artistDisplayName: String, albumTitle: String?): String {
    val cleanArtist = artistDisplayName.trim()
    val cleanAlbum = albumTitle?.trim().orEmpty()
    return when {
        cleanArtist.isNotEmpty() && cleanAlbum.isNotEmpty() -> "$cleanArtist · $cleanAlbum"
        cleanArtist.isNotEmpty() -> cleanArtist
        else -> cleanAlbum
    }
}

private fun RepeatMode.displayLabel(): String =
    when (this) {
        RepeatMode.OFF -> "Off"
        RepeatMode.ALL -> "All"
        RepeatMode.ONE -> "One"
    }
