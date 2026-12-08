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

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.lscythe.app.timbre.core.designsystem.glyph.DEFAULT_HALFTONE_GRID_SIZE
import dev.lscythe.app.timbre.core.designsystem.glyph.GlyphCanvas
import dev.lscythe.app.timbre.core.designsystem.glyph.GlyphPattern
import dev.lscythe.app.timbre.core.model.ArtworkDisplayStyle
import dev.lscythe.app.timbre.core.model.RepeatMode
import dev.lscythe.app.timbre.core.ui.TimbreArtwork
import dev.lscythe.app.timbre.core.ui.glyph.rememberCoverGlyph
import dev.lscythe.app.timbre.core.ui.model.TrackUi
import kotlin.math.abs
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.delay

private const val ARTWORK_DECODE_SIZE_PX = 768
private const val ARTWORK_MODE_CROSSFADE_MS = 220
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
) {
    val dotsAlpha by
        animateFloatAsState(
            targetValue = if (artworkMode == NowPlayingArtworkMode.DOTS) 1f else 0f,
            animationSpec =
                tween(durationMillis = ARTWORK_MODE_CROSSFADE_MS, easing = FastOutSlowInEasing),
            label = "now_playing_dots_alpha",
        )

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        val availableWidth = (maxWidth - ArtworkHorizontalMargin * 2).coerceAtLeast(1.dp)
        val availableHeight =
            if (maxHeight != Dp.Infinity) maxHeight.coerceAtLeast(1.dp) else ArtworkMaxSize
        val cardSize = minOf(availableWidth, availableHeight, ArtworkMaxSize)

        if (queueItems.isEmpty() || currentQueueIndex !in queueItems.indices) {
            SingleTrackArtworkStage(
                track = track,
                coverGlyph = coverGlyph,
                dotsAlpha = dotsAlpha,
                cardSize = cardSize,
            )
        } else {
            val isCircular = repeatMode == RepeatMode.ALL && queueItems.size > 1
            key(isCircular, queueItems.size) {
                QueueArtworkPager(
                    queueItems = queueItems,
                    currentQueueIndex = currentQueueIndex,
                    isCircular = isCircular,
                    dotsAlpha = dotsAlpha,
                    cardSize = cardSize,
                    onSelectQueueItem = onSelectQueueItem,
                )
            }
        }
    }
}

@Composable
private fun QueueArtworkPager(
    queueItems: ImmutableList<QueueTrackUi>,
    currentQueueIndex: Int,
    isCircular: Boolean,
    dotsAlpha: Float,
    cardSize: Dp,
    onSelectQueueItem: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val queueSize = queueItems.size
    val pageCount = if (isCircular) queueSize + CIRCULAR_SENTINEL_COUNT else queueSize
    val initialPage = queueIndexToPage(currentQueueIndex, queueSize, isCircular)
    val pagerState = rememberPagerState(initialPage = initialPage) { pageCount }
    val latestCurrentQueueIndex by rememberUpdatedState(currentQueueIndex)
    val latestOnSelectQueueItem by rememberUpdatedState(onSelectQueueItem)
    var pendingSwipeQueueIndex by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(pagerState, queueSize, isCircular) {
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
                    latestOnSelectQueueItem(settledQueueIndex)
                }
            }
    }

    LaunchedEffect(currentQueueIndex) {
        val pending = pendingSwipeQueueIndex
        if (pending != null) {
            if (currentQueueIndex == pending) {
                pendingSwipeQueueIndex = null
            }
            return@LaunchedEffect
        }
        val targetPage = queueIndexToPage(currentQueueIndex, queueSize, isCircular)
        scrollPagerToTarget(pagerState = pagerState, targetPage = targetPage)
    }

    LaunchedEffect(pendingSwipeQueueIndex) {
        val pending = pendingSwipeQueueIndex ?: return@LaunchedEffect
        delay(PENDING_SWIPE_TIMEOUT_MS)
        if (pendingSwipeQueueIndex == pending) {
            pendingSwipeQueueIndex = null
            val actualPage = queueIndexToPage(latestCurrentQueueIndex, queueSize, isCircular)
            scrollPagerToTarget(pagerState = pagerState, targetPage = actualPage)
        }
    }

    HorizontalPager(
        state = pagerState,
        beyondViewportPageCount = 1,
        pageSpacing = PagerSwipePageSpacing,
        userScrollEnabled = queueSize > 1,
        key = { page -> pagerPageKey(page, queueItems, isCircular) },
        modifier = modifier.fillMaxWidth(),
    ) { page ->
        val item = queueItems[pageToQueueIndex(page, queueSize, isCircular)]
        PagerArtworkPage(
            item = item,
            pagerState = pagerState,
            page = page,
            dotsAlpha = dotsAlpha,
            cardSize = cardSize,
        )
    }
}

@Composable
private fun PagerArtworkPage(
    item: QueueTrackUi,
    pagerState: PagerState,
    page: Int,
    dotsAlpha: Float,
    cardSize: Dp,
    modifier: Modifier = Modifier,
) {
    val glyphSeed =
        remember(item.albumTitle, item.title) {
            item.albumTitle?.takeIf(String::isNotBlank) ?: item.title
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
            dotsAlpha = dotsAlpha,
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
                },
        )
    }
}

@Composable
private fun SingleTrackArtworkStage(
    track: TrackUi,
    coverGlyph: GlyphPattern,
    dotsAlpha: Float,
    cardSize: Dp,
    modifier: Modifier = Modifier,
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
            dotsAlpha = dotsAlpha,
            cardSize = cardSize,
        )
    }
}

@Composable
private fun ArtworkStageCard(
    artworkUri: String?,
    title: String,
    glyphSeed: String,
    glyphPattern: GlyphPattern,
    dotsAlpha: Float,
    cardSize: Dp,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.size(cardSize).clip(MaterialTheme.shapes.large),
    ) {
        if (dotsAlpha < 1f) {
            TimbreArtwork(
                artworkUri = artworkUri,
                contentDescription = title,
                glyphSeed = glyphSeed,
                displayStyleOverride = ArtworkDisplayStyle.COVER,
                decodeSizePx = ARTWORK_DECODE_SIZE_PX,
                modifier = Modifier.fillMaxSize(),
            )
        }
        if (dotsAlpha > 0f) {
            GlyphCanvas(
                pattern = glyphPattern,
                dotColor = MaterialTheme.colorScheme.onSurface,
                accentColor = MaterialTheme.colorScheme.primary,
                containerColor = MaterialTheme.colorScheme.background,
                modifier = Modifier.fillMaxSize().graphicsLayer { alpha = dotsAlpha },
            )
        }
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
