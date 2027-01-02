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

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.lscythe.app.timbre.core.designsystem.component.motion.DotMatrixApertureReveal
import dev.lscythe.app.timbre.core.designsystem.glyph.DEFAULT_HALFTONE_GRID_SIZE
import dev.lscythe.app.timbre.core.designsystem.glyph.GlyphCanvas
import dev.lscythe.app.timbre.core.designsystem.glyph.GlyphPattern
import dev.lscythe.app.timbre.core.model.ArtworkDisplayStyle
import dev.lscythe.app.timbre.core.model.RepeatMode
import dev.lscythe.app.timbre.core.ui.artwork.TimbreArtwork
import dev.lscythe.app.timbre.core.ui.glyph.rememberCoverGlyph
import dev.lscythe.app.timbre.core.ui.model.TrackUi
import dev.lscythe.app.timbre.feature.player.NowPlayingArtworkMode
import dev.lscythe.app.timbre.feature.player.QueueTrackUi
import dev.lscythe.app.timbre.feature.player.miniplayer.PlayerSheetMorphBridge
import dev.lscythe.app.timbre.feature.player.queue.AutoplayTrackUi
import dev.lscythe.app.timbre.feature.player.toPreviewQueueTrackUi
import kotlin.math.abs
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.delay

internal const val ARTWORK_DECODE_SIZE_PX = 768
private const val PENDING_SWIPE_TIMEOUT_MS = 1_500L
private const val CIRCULAR_SENTINEL_COUNT = 2
private const val IDLE_OFFSCREEN_THRESHOLD = 0.999f
private const val SIDE_CARD_BASE_SCALE = 0.92f
private const val SIDE_CARD_SCALE_GAIN = 0.08f
private const val SIDE_CARD_BASE_ALPHA = 0.65f
private const val SIDE_CARD_ALPHA_GAIN = 0.35f
private val ArtworkMaxSize = 432.dp
private val ArtworkHorizontalMargin = 24.dp
private val PagerSwipePageSpacing = (-24).dp

/**
 * Swipeable Now Playing artwork carousel backed by [HorizontalPager]. Adjacent tracks stay fully
 * off-screen while idle and slide smoothly into view during horizontal swipes, keeping the settled
 * album locked in place while audio playback prepares the selected track.
 */
@Composable
internal fun NowPlayingArtworkCarousel(
    track: TrackUi,
    artworkMode: NowPlayingArtworkMode,
    coverGlyph: GlyphPattern,
    queueItems: ImmutableList<QueueTrackUi>,
    currentQueueIndex: Int,
    repeatMode: RepeatMode,
    onSelectQueueItem: (Int) -> Unit,
    modifier: Modifier = Modifier,
    coverModifier: Modifier = Modifier,
    autoplayNextTrack: AutoplayTrackUi? = null,
    onSkipNext: () -> Unit = {},
    morphBridge: PlayerSheetMorphBridge? = null,
) {
    val isDotsMode = artworkMode == NowPlayingArtworkMode.DOTS
    val density = LocalDensity.current
    val stageAlpha = if (morphBridge?.isHidingSharedElements == true) 0f else 1f
    val hasValidQueue = queueItems.isNotEmpty() && currentQueueIndex in queueItems.indices
    val isCircular = repeatMode == RepeatMode.ALL && queueItems.size > 1
    val displayItems =
        remember(queueItems, autoplayNextTrack, isCircular) {
            buildDisplayQueueItems(queueItems, autoplayNextTrack, isCircular)
        }

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        val availableWidth = (maxWidth - ArtworkHorizontalMargin * 2).coerceAtLeast(1.dp)
        val availableHeight =
            maxHeight.takeIf { it != Dp.Infinity }?.coerceAtLeast(1.dp) ?: ArtworkMaxSize
        val cardSize = minOf(availableWidth, availableHeight, ArtworkMaxSize)

        Box(
            modifier =
                Modifier.size(cardSize).onGloballyPositioned { coords ->
                    morphBridge?.updateExpandedArtwork(coords, density)
                },
        )

        val stageModifier = Modifier.graphicsLayer { alpha = stageAlpha }
        if (!hasValidQueue) {
            SingleTrackArtworkStage(
                track = track,
                coverGlyph = coverGlyph,
                isDotsMode = isDotsMode,
                cardSize = cardSize,
                modifier = stageModifier,
                coverModifier = coverModifier,
            )
        } else {
            key(isCircular, displayItems.size) {
                QueueArtworkPager(
                    displayItems = displayItems,
                    realQueueSize = queueItems.size,
                    currentQueueIndex = currentQueueIndex,
                    isCircular = isCircular,
                    isDotsMode = isDotsMode,
                    cardSize = cardSize,
                    onSelectQueueItem = onSelectQueueItem,
                    onSkipNext = onSkipNext,
                    modifier = stageModifier,
                    coverModifier = coverModifier,
                )
            }
        }
    }
}

private fun buildDisplayQueueItems(
    queueItems: ImmutableList<QueueTrackUi>,
    autoplayNextTrack: AutoplayTrackUi?,
    isCircular: Boolean,
): ImmutableList<QueueTrackUi> {
    if (isCircular || autoplayNextTrack == null) return queueItems
    return (queueItems + autoplayNextTrack.toPreviewQueueTrackUi(queueItems.size)).toImmutableList()
}

@Composable
private fun QueueArtworkPager(
    displayItems: ImmutableList<QueueTrackUi>,
    realQueueSize: Int,
    currentQueueIndex: Int,
    isCircular: Boolean,
    isDotsMode: Boolean,
    cardSize: Dp,
    onSelectQueueItem: (Int) -> Unit,
    onSkipNext: () -> Unit,
    modifier: Modifier = Modifier,
    coverModifier: Modifier = Modifier,
) {
    val queueSize = displayItems.size
    val pageCount = if (isCircular) queueSize + CIRCULAR_SENTINEL_COUNT else queueSize
    val initialPage = queueIndexToPage(currentQueueIndex, queueSize, isCircular)
    val pagerState = rememberPagerState(initialPage = initialPage) { pageCount }
    val latestCurrentQueueIndex by rememberUpdatedState(currentQueueIndex)
    val latestOnSelectQueueItem by rememberUpdatedState(onSelectQueueItem)
    val latestOnSkipNext by rememberUpdatedState(onSkipNext)
    var pendingSwipeQueueIndex by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(pagerState, queueSize, realQueueSize, isCircular) {
        snapshotFlow { pagerState.settledPage }
            .collect { settledPage ->
                val resolvedPage =
                    recenterSentinelIfNeeded(
                        pagerState = pagerState,
                        settledPage = settledPage,
                        queueSize = queueSize,
                        isCircular = isCircular,
                    )
                val settledQueueIndex = pageToQueueIndex(resolvedPage, queueSize, isCircular)
                if (
                    settledQueueIndex != latestCurrentQueueIndex &&
                        settledQueueIndex != pendingSwipeQueueIndex
                ) {
                    pendingSwipeQueueIndex = settledQueueIndex
                    dispatchPagerSelection(
                        settledQueueIndex = settledQueueIndex,
                        realQueueSize = realQueueSize,
                        onSelectQueueItem = latestOnSelectQueueItem,
                        onSkipNext = latestOnSkipNext,
                    )
                }
            }
    }

    LaunchedEffect(currentQueueIndex) {
        pendingSwipeQueueIndex = pendingSwipeQueueIndex?.takeUnless { it == currentQueueIndex }
        if (pendingSwipeQueueIndex != null) return@LaunchedEffect
        val targetPage = queueIndexToPage(currentQueueIndex, queueSize, isCircular)
        scrollPagerToTarget(pagerState = pagerState, targetPage = targetPage)
    }

    LaunchedEffect(pendingSwipeQueueIndex) {
        val pending = pendingSwipeQueueIndex ?: return@LaunchedEffect
        delay(PENDING_SWIPE_TIMEOUT_MS)
        if (pendingSwipeQueueIndex != pending) return@LaunchedEffect
        pendingSwipeQueueIndex = null
        val actualPage = queueIndexToPage(latestCurrentQueueIndex, queueSize, isCircular)
        scrollPagerToTarget(pagerState = pagerState, targetPage = actualPage)
    }

    HorizontalPager(
        state = pagerState,
        beyondViewportPageCount = 1,
        pageSpacing = PagerSwipePageSpacing,
        userScrollEnabled = queueSize > 1,
        key = { page -> pagerPageKey(page, displayItems, isCircular) },
        modifier = modifier.fillMaxWidth(),
    ) { page ->
        val item = displayItems[pageToQueueIndex(page, queueSize, isCircular)]
        PagerArtworkPage(
            item = item,
            pagerState = pagerState,
            page = page,
            isDotsMode = isDotsMode,
            cardSize = cardSize,
            coverModifier = coverModifier,
        )
    }
}

@Composable
private fun PagerArtworkPage(
    item: QueueTrackUi,
    pagerState: PagerState,
    page: Int,
    isDotsMode: Boolean,
    cardSize: Dp,
    modifier: Modifier = Modifier,
    coverModifier: Modifier = Modifier,
) {
    val glyphSeed =
        remember(item.title, item.albumTitle) {
            item.title.ifBlank { item.albumTitle.orEmpty() }
        }
    val glyphPattern =
        rememberCoverGlyph(
            artworkUri = item.artworkUri,
            fallbackSeed = glyphSeed,
            gridSize = DEFAULT_HALFTONE_GRID_SIZE,
            keepPreviousWhileLoading = true,
        )

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        ArtworkStageCard(
            artworkUri = item.artworkUri,
            title = item.title,
            glyphSeed = glyphSeed,
            glyphPattern = glyphPattern,
            isDotsMode = isDotsMode,
            cardSize = cardSize,
            modifier =
                Modifier.graphicsLayer {
                        val pageOffset =
                            (pagerState.currentPage - page + pagerState.currentPageOffsetFraction)
                                .coerceIn(-1f, 1f)
                        val absOffset = abs(pageOffset)
                        val focus = 1f - absOffset
                        val scale = SIDE_CARD_BASE_SCALE + focus * SIDE_CARD_SCALE_GAIN
                        scaleX = scale
                        scaleY = scale
                        alpha =
                            if (absOffset >= IDLE_OFFSCREEN_THRESHOLD) {
                                0f
                            } else {
                                SIDE_CARD_BASE_ALPHA + focus * SIDE_CARD_ALPHA_GAIN
                            }
                    }
                    .then(if (page == pagerState.settledPage) coverModifier else Modifier),
        )
    }
}

@Composable
private fun SingleTrackArtworkStage(
    track: TrackUi,
    coverGlyph: GlyphPattern,
    isDotsMode: Boolean,
    cardSize: Dp,
    modifier: Modifier = Modifier,
    coverModifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        ArtworkStageCard(
            artworkUri = track.artworkUri,
            title = track.title,
            glyphSeed = track.glyphSeed,
            glyphPattern = coverGlyph,
            isDotsMode = isDotsMode,
            cardSize = cardSize,
            modifier = coverModifier,
        )
    }
}

@Composable
private fun ArtworkStageCard(
    artworkUri: String?,
    title: String,
    glyphSeed: String,
    glyphPattern: GlyphPattern,
    isDotsMode: Boolean,
    cardSize: Dp,
    modifier: Modifier = Modifier,
) {
    DotMatrixApertureReveal(
        isRevealed = isDotsMode,
        modifier = modifier.size(cardSize).clip(MaterialTheme.shapes.large),
        base = {
            TimbreArtwork(
                artworkUri = artworkUri,
                contentDescription = title,
                glyphSeed = glyphSeed,
                displayStyleOverride = ArtworkDisplayStyle.COVER,
                decodeSizePx = ARTWORK_DECODE_SIZE_PX,
            )
        },
        overlay = {
            GlyphCanvas(
                pattern = glyphPattern,
                dotColor = MaterialTheme.colorScheme.onSurface,
                accentColor =
                    glyphPattern.dominantColorArgb?.let(::Color)
                        ?: MaterialTheme.colorScheme.primary,
                containerColor = MaterialTheme.colorScheme.background,
            )
        },
    )
}

private fun dispatchPagerSelection(
    settledQueueIndex: Int,
    realQueueSize: Int,
    onSelectQueueItem: (Int) -> Unit,
    onSkipNext: () -> Unit,
) {
    if (settledQueueIndex >= realQueueSize) {
        onSkipNext()
    } else {
        onSelectQueueItem(settledQueueIndex)
    }
}

private suspend fun scrollPagerToTarget(
    pagerState: PagerState,
    targetPage: Int,
) {
    if (pagerState.currentPage == targetPage || pagerState.isScrollInProgress) return
    if (abs(pagerState.currentPage - targetPage) == 1) {
        pagerState.animateScrollToPage(targetPage)
    } else {
        pagerState.scrollToPage(targetPage)
    }
}

private suspend fun recenterSentinelIfNeeded(
    pagerState: PagerState,
    settledPage: Int,
    queueSize: Int,
    isCircular: Boolean,
): Int {
    if (!isCircular) return settledPage
    return when (settledPage) {
        0 -> {
            pagerState.scrollToPage(queueSize)
            queueSize
        }

        queueSize + 1 -> {
            pagerState.scrollToPage(1)
            1
        }

        else -> {
            settledPage
        }
    }
}

private fun queueIndexToPage(
    queueIndex: Int,
    queueSize: Int,
    isCircular: Boolean,
): Int {
    val clamped = queueIndex.coerceIn(0, (queueSize - 1).coerceAtLeast(0))
    return if (isCircular) clamped + 1 else clamped
}

private fun pageToQueueIndex(
    page: Int,
    queueSize: Int,
    isCircular: Boolean,
): Int {
    if (queueSize <= 0) return 0
    if (!isCircular) return page.coerceIn(0, queueSize - 1)
    return when (page) {
        0 -> queueSize - 1
        queueSize + 1 -> 0
        else -> (page - 1).coerceIn(0, queueSize - 1)
    }
}

private fun pagerPageKey(
    page: Int,
    queueItems: ImmutableList<QueueTrackUi>,
    isCircular: Boolean,
): String {
    val queueIndex = pageToQueueIndex(page, queueItems.size, isCircular)
    val trackId = queueItems[queueIndex].trackId.value
    if (!isCircular) return "${trackId}_$queueIndex"
    return when (page) {
        0 -> "sentinel_head_$trackId"
        queueItems.size + 1 -> "sentinel_tail_$trackId"
        else -> "${trackId}_$queueIndex"
    }
}
