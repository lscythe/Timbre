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

package dev.lscythe.app.timbre.feature.player.nowplaying

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.NonRestartableComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.lscythe.app.timbre.core.designsystem.glyph.GlyphPattern
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.asString
import dev.lscythe.app.timbre.core.i18n.player_empty_subtitle
import dev.lscythe.app.timbre.core.i18n.player_empty_title
import dev.lscythe.app.timbre.core.model.RepeatMode
import dev.lscythe.app.timbre.core.ui.model.TrackUi
import dev.lscythe.app.timbre.feature.player.NowPlayingArtworkMode
import dev.lscythe.app.timbre.feature.player.PlayerUiState
import dev.lscythe.app.timbre.feature.player.components.DotMatrixSeekBarSection
import dev.lscythe.app.timbre.feature.player.miniplayer.PlayerSheetMorphBridge
import org.jetbrains.compose.resources.stringResource

private val PlayerContentMaxWidth = 480.dp
private val PlayerHorizontalPadding = 24.dp
private val PlayerTopSpacing = 6.dp
private val PlayerBottomPadding = 16.dp
private val PlayerMinSectionSpacing = 14.dp
private val PlayerMaxSectionSpacing = 28.dp
private val PlayerEstimatedChromeHeight = 368.dp
private val ArtworkMaxStageSize = 432.dp
private val ArtworkMinStageSize = 180.dp
private val EmptyStatePadding = 24.dp
private val EmptyStateSpacing = 8.dp

@Composable
@NonRestartableComposable
fun NowPlayingScreen(
    uiState: PlayerUiState,
    coverGlyph: GlyphPattern,
    onSelectArtworkMode: (NowPlayingArtworkMode) -> Unit,
    onSelectQueueItem: (Int) -> Unit,
    onNavigateBack: () -> Unit,
    onOpenPlaybackOrigin: () -> Unit,
    onOpenOptions: () -> Unit,
    onOpenAudioDetails: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenLyrics: () -> Unit,
    onToggleFavorite: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    onSeek: (Long) -> Unit,
    onCycleRepeatMode: () -> Unit,
    onToggleShuffle: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenArtist: (() -> Unit)? = null,
    onOpenAlbum: (() -> Unit)? = null,
) {
    NowPlayingScreenContent(
        uiState = uiState,
        coverGlyph = coverGlyph,
        onSelectArtworkMode = onSelectArtworkMode,
        onSelectQueueItem = onSelectQueueItem,
        onNavigateBack = onNavigateBack,
        onOpenPlaybackOrigin = onOpenPlaybackOrigin,
        onOpenOptions = onOpenOptions,
        onOpenAudioDetails = onOpenAudioDetails,
        onOpenQueue = onOpenQueue,
        onOpenLyrics = onOpenLyrics,
        onToggleFavorite = onToggleFavorite,
        onTogglePlayPause = onTogglePlayPause,
        onSkipPrevious = onSkipPrevious,
        onSkipNext = onSkipNext,
        onSeek = onSeek,
        onCycleRepeatMode = onCycleRepeatMode,
        onToggleShuffle = onToggleShuffle,
        onOpenArtist = onOpenArtist,
        onOpenAlbum = onOpenAlbum,
        morphBridge = null,
        modifier = modifier,
    )
}

@Composable
internal fun NowPlayingScreenContent(
    uiState: PlayerUiState,
    coverGlyph: GlyphPattern,
    onSelectArtworkMode: (NowPlayingArtworkMode) -> Unit,
    onSelectQueueItem: (Int) -> Unit,
    onNavigateBack: () -> Unit,
    onOpenPlaybackOrigin: () -> Unit,
    onOpenOptions: () -> Unit,
    onOpenAudioDetails: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenLyrics: () -> Unit,
    onToggleFavorite: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    onSeek: (Long) -> Unit,
    onCycleRepeatMode: () -> Unit,
    onToggleShuffle: () -> Unit,
    morphBridge: PlayerSheetMorphBridge?,
    modifier: Modifier = Modifier,
    onOpenArtist: (() -> Unit)? = null,
    onOpenAlbum: (() -> Unit)? = null,
) {
    val currentTrack = uiState.currentTrack
    val density = LocalDensity.current

    Surface(
        modifier =
            modifier.fillMaxSize().onGloballyPositioned { coords ->
                morphBridge?.updateExpandedRoot(coords, density)
            },
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            NowPlayingHeaderBar(
                originLabel = uiState.playbackOrigin.headerLabelText.asString(),
                originContentDescription = uiState.playbackOrigin.contentDescriptionText.asString(),
                onOpenOrigin = onOpenPlaybackOrigin,
                onNavigateBack = onNavigateBack,
                onOpenOptions = onOpenOptions,
                modifier = Modifier.fillMaxWidth(),
            )

            if (currentTrack == null) {
                NowPlayingEmptyState(modifier = Modifier.weight(1f).fillMaxWidth())
            } else {
                NowPlayingBody(
                    track = currentTrack,
                    uiState = uiState,
                    coverGlyph = coverGlyph,
                    onSelectArtworkMode = onSelectArtworkMode,
                    onSelectQueueItem = onSelectQueueItem,
                    onOpenAudioDetails = onOpenAudioDetails,
                    onOpenQueue = onOpenQueue,
                    onOpenLyrics = onOpenLyrics,
                    onToggleFavorite = onToggleFavorite,
                    onTogglePlayPause = onTogglePlayPause,
                    onSkipPrevious = onSkipPrevious,
                    onSkipNext = onSkipNext,
                    onSeek = onSeek,
                    onCycleRepeatMode = onCycleRepeatMode,
                    onToggleShuffle = onToggleShuffle,
                    onOpenArtist = onOpenArtist,
                    onOpenAlbum = onOpenAlbum,
                    morphBridge = morphBridge,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun NowPlayingBody(
    track: TrackUi,
    uiState: PlayerUiState,
    coverGlyph: GlyphPattern,
    onSelectArtworkMode: (NowPlayingArtworkMode) -> Unit,
    onSelectQueueItem: (Int) -> Unit,
    onOpenAudioDetails: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenLyrics: () -> Unit,
    onToggleFavorite: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    onSeek: (Long) -> Unit,
    onCycleRepeatMode: () -> Unit,
    onToggleShuffle: () -> Unit,
    onOpenArtist: (() -> Unit)?,
    onOpenAlbum: (() -> Unit)?,
    morphBridge: PlayerSheetMorphBridge?,
    modifier: Modifier = Modifier,
) {
    val queueBadgeCount =
        if (uiState.repeatMode == RepeatMode.ALL) {
            uiState.queueItems.size
        } else {
            uiState.remainingQueueCount
        }

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        val [artworkHeight, sectionSpacing] =
            computeNowPlayingLayoutMetrics(maxWidth = maxWidth, maxHeight = maxHeight)

        Column(
            modifier =
                Modifier.fillMaxHeight()
                    .fillMaxWidth()
                    .widthIn(max = PlayerContentMaxWidth)
                    .padding(top = PlayerTopSpacing, bottom = PlayerBottomPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            NowPlayingArtworkModeSwitcher(
                selectedMode = uiState.artworkMode,
                onSelectMode = onSelectArtworkMode,
            )

            Spacer(modifier = Modifier.weight(1f).heightIn(min = PlayerMinSectionSpacing))

            NowPlayingArtworkCarousel(
                track = track,
                artworkMode = uiState.artworkMode,
                coverGlyph = coverGlyph,
                queueItems = uiState.queueItems,
                currentQueueIndex = uiState.currentQueueIndex,
                repeatMode = uiState.repeatMode,
                onSelectQueueItem = onSelectQueueItem,
                autoplayNextTrack = uiState.autoplayTracks.firstOrNull(),
                onSkipNext = onSkipNext,
                morphBridge = morphBridge,
                modifier = Modifier.fillMaxWidth().height(artworkHeight),
            )

            Spacer(modifier = Modifier.weight(1.2f).heightIn(min = PlayerMinSectionSpacing))

            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = PlayerHorizontalPadding),
                verticalArrangement = Arrangement.spacedBy(sectionSpacing),
            ) {
                NowPlayingMetadataRow(
                    title = track.title,
                    artistDisplayName = track.artistDisplayName,
                    albumTitle = track.albumTitle,
                    isFavorite = uiState.isCurrentTrackFavorite,
                    onToggleFavorite = onToggleFavorite,
                    onArtistClick = onOpenArtist,
                    onAlbumClick = onOpenAlbum,
                    modifier = Modifier.fillMaxWidth(),
                )

                DotMatrixSeekBarSection(
                    trackId = track.id,
                    positionMs = uiState.positionMs,
                    durationMs = uiState.durationMs,
                    activeStream = uiState.activeStream,
                    onSeek = onSeek,
                    onOpenAudioDetails = onOpenAudioDetails,
                    modifier = Modifier.fillMaxWidth(),
                )

                NowPlayingTransportRow(
                    isPlaying = uiState.isPlaybackActive,
                    isShuffled = uiState.isShuffled,
                    repeatMode = uiState.repeatMode,
                    onToggleShuffle = onToggleShuffle,
                    onSkipPrevious = onSkipPrevious,
                    onTogglePlayPause = onTogglePlayPause,
                    onSkipNext = onSkipNext,
                    onCycleRepeatMode = onCycleRepeatMode,
                    morphBridge = morphBridge,
                    modifier = Modifier.fillMaxWidth(),
                )

                NowPlayingBottomDock(
                    nextTrackTitle = uiState.nextUpTrack?.title,
                    queueBadgeCount = queueBadgeCount,
                    onOpenLyrics = onOpenLyrics,
                    onOpenQueue = onOpenQueue,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun NowPlayingEmptyState(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(EmptyStatePadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(EmptyStateSpacing, Alignment.CenterVertically),
    ) {
        Text(
            text = stringResource(I18nRes.string.player_empty_title),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(I18nRes.string.player_empty_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

private fun computeNowPlayingLayoutMetrics(
    maxWidth: Dp,
    maxHeight: Dp,
): Pair<Dp, Dp> {
    val contentWidth = minOf(maxWidth, PlayerContentMaxWidth)
    val idealArtworkSize =
        minOf((contentWidth - PlayerHorizontalPadding * 2).coerceAtLeast(1.dp), ArtworkMaxStageSize)
    val hasBoundedHeight = maxHeight != Dp.Infinity
    val availableForArtwork =
        if (hasBoundedHeight) {
            (maxHeight - PlayerEstimatedChromeHeight).coerceAtLeast(ArtworkMinStageSize)
        } else {
            idealArtworkSize
        }
    val artworkHeight = minOf(idealArtworkSize, availableForArtwork)
    val extraVerticalSpace =
        if (hasBoundedHeight) {
            (maxHeight - PlayerEstimatedChromeHeight - artworkHeight).coerceAtLeast(0.dp)
        } else {
            0.dp
        }
    val sectionSpacing =
        (PlayerMinSectionSpacing + extraVerticalSpace / 6f).coerceAtMost(PlayerMaxSectionSpacing)
    return artworkHeight to sectionSpacing
}
