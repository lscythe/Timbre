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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.LocalPlatformContext
import dev.lscythe.app.timbre.core.designsystem.glyph.DEFAULT_HALFTONE_GRID_SIZE
import dev.lscythe.app.timbre.core.ui.TimbreArtwork
import dev.lscythe.app.timbre.core.ui.glyph.prefetchCoverGlyph

private val MiniPlayerElevation = 3.dp
private val ProgressIndicatorHeight = 2.dp
private val MiniArtworkSize = 44.dp
private val MiniHorizontalPadding = 12.dp
private val MiniVerticalPadding = 8.dp
private val MiniContentSpacing = 12.dp
private val MiniMetadataSpacing = 2.dp
private val CompactButtonPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)

/**
 * Compact persistent playback bar displayed above navigation chrome when a track is loaded.
 * Clicking the bar opens the full Now Playing screen.
 */
@Composable
fun MiniPlayerBar(
    state: PlayerUiState,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onOpenNowPlaying: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentTrack = state.currentTrack ?: return
    val platformContext = LocalPlatformContext.current
    LaunchedEffect(platformContext, currentTrack.artworkUri) {
        prefetchCoverGlyph(
            platformContext = platformContext,
            artworkUri = currentTrack.artworkUri,
            gridSize = DEFAULT_HALFTONE_GRID_SIZE,
        )
    }

    Surface(
        onClick = onOpenNowPlaying,
        modifier = modifier.fillMaxWidth(),
        tonalElevation = MiniPlayerElevation,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            LinearProgressIndicator(
                progress = { state.progressFraction },
                modifier = Modifier.fillMaxWidth().height(ProgressIndicatorHeight),
            )
            MiniPlayerContentRow(
                title = currentTrack.title,
                artistDisplayName = currentTrack.artistDisplayName,
                artworkUri = currentTrack.artworkUri,
                glyphSeed = currentTrack.glyphSeed,
                isPlaying = state.isPlaying,
                onTogglePlayPause = onTogglePlayPause,
                onSkipNext = onSkipNext,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun MiniPlayerContentRow(
    title: String,
    artistDisplayName: String,
    artworkUri: String?,
    glyphSeed: String,
    isPlaying: Boolean,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier.padding(
                horizontal = MiniHorizontalPadding,
                vertical = MiniVerticalPadding,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MiniContentSpacing),
    ) {
        TimbreArtwork(
            artworkUri = artworkUri,
            contentDescription = title,
            glyphSeed = glyphSeed,
            modifier = Modifier.size(MiniArtworkSize),
        )
        MiniPlayerTrackMetadata(
            title = title,
            artistDisplayName = artistDisplayName,
            modifier = Modifier.weight(1f),
        )
        FilledTonalButton(
            onClick = onTogglePlayPause,
            contentPadding = CompactButtonPadding,
        ) {
            Text(
                text = if (isPlaying) "Pause" else "Play",
                maxLines = 1,
            )
        }
        TextButton(
            onClick = onSkipNext,
            contentPadding = CompactButtonPadding,
        ) {
            Text(
                text = "Next",
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun MiniPlayerTrackMetadata(
    title: String,
    artistDisplayName: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(MiniMetadataSpacing),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (artistDisplayName.isNotBlank()) {
            Text(
                text = artistDisplayName,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
