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

package dev.lscythe.app.timbre.feature.player.miniplayer

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import dev.lscythe.app.timbre.feature.player.nowplaying.NowPlayingScreen
import kotlin.math.pow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

private const val EXPANDED_MIDPOINT = 0.5f
private const val SETTLE_EXPAND_THRESHOLD = 0.26f
private const val SETTLE_COLLAPSE_THRESHOLD = 0.74f
private const val SETTLE_DAMPING = Spring.DampingRatioNoBouncy
private const val SETTLE_STIFFNESS = 380f
private const val MINI_FADE_END = 0.20f
private const val NOW_PLAYING_FADE_START = 0.65f
private const val NOW_PLAYING_FADE_END = 0.97f
private const val SHARED_ELEMENT_EASE_EXPONENT = 1.6f
private const val BACKDROP_MAX_ALPHA = 0.6f
private const val SHARED_OVERLAY_EPSILON = 0.005f
private const val EXPANDED_ARTWORK_HEIGHT_RATIO = 0.42f
private const val VELOCITY_NORMALIZER = 1000f
private const val MAX_SPRING_INITIAL_VELOCITY = 8f

private val MinCollapsedWidth = 120.dp
private val MiniOuterMargin = 8.dp
private val MiniCapsuleRadius = 19.dp
private val MiniLiveCapsuleRadius = 31.dp
private val MiniInnerInset = 7.dp
private val MiniBadgeSize = 48.dp
private val MiniPlaySize = 48.dp
private val MiniPlayRadius = 12.dp
private val MiniLivePlayRadius = 24.dp
private val MiniDiscRadius = 24.dp
private val ExpandedArtworkMargin = 48.dp
private val ExpandedArtworkMinSize = 180.dp
private val ExpandedArtworkMaxSize = 432.dp
private val ExpandedArtworkTopOffset = 116.dp
private val ExpandedArtworkRadius = 16.dp
private val ExpandedPlayWidth = 96.dp
private val ExpandedPlayHeight = 66.dp
private val ExpandedPlayBottomOffset = 178.dp
private val ExpandedPlayMinGap = 40.dp
private val ExpandedPlayPlayingRadius = 20.dp
private val ExpandedPlayPausedRadius = 33.dp

val MiniPlayerReservedHeight: Dp = 78.dp
internal val MiniPlayerCapsuleHeight: Dp = 62.dp

@Immutable
internal data class MorphRectDp(
    val left: Dp,
    val top: Dp,
    val width: Dp,
    val height: Dp,
)

/**
 * Shared-element bridge connecting [ExpandablePlayerSheet] with [NowPlayingScreen] so the expanded
 * artwork and Play/Pause button report their exact laid-out rectangles and hide themselves while
 * the shared morph layer is active.
 */
@Stable
internal class PlayerSheetMorphBridge {
    var isHidingSharedElements: Boolean by mutableStateOf(false)
    var expandedArtworkRect: MorphRectDp? by mutableStateOf(null)
        private set

    var expandedPlayRect: MorphRectDp? by mutableStateOf(null)
        private set

    private var expandedRootCoords: LayoutCoordinates? = null
    private var expandedArtworkCoords: LayoutCoordinates? = null
    private var expandedPlayCoords: LayoutCoordinates? = null

    fun updateExpandedRoot(coords: LayoutCoordinates, density: Density) {
        expandedRootCoords = coords
        recomputeBounds(density)
    }

    fun updateExpandedArtwork(coords: LayoutCoordinates, density: Density) {
        expandedArtworkCoords = coords
        expandedArtworkRect = measureRelativeRect(expandedRootCoords, coords, density)
    }

    fun updateExpandedPlay(coords: LayoutCoordinates, density: Density) {
        expandedPlayCoords = coords
        expandedPlayRect = measureRelativeRect(expandedRootCoords, coords, density)
    }

    private fun recomputeBounds(density: Density) {
        expandedArtworkCoords?.let { coords ->
            expandedArtworkRect = measureRelativeRect(expandedRootCoords, coords, density)
        }
        expandedPlayCoords?.let { coords ->
            expandedPlayRect = measureRelativeRect(expandedRootCoords, coords, density)
        }
    }

    private fun measureRelativeRect(
        root: LayoutCoordinates?,
        child: LayoutCoordinates,
        density: Density,
    ): MorphRectDp? {
        if (root == null || !root.isAttached || !child.isAttached) return null
        val rect = root.localBoundingBoxOf(child, clipBounds = false)
        if (rect.width <= 0f || rect.height <= 0f) return null
        return with(density) {
            MorphRectDp(
                left = rect.left.toDp(),
                top = rect.top.toDp(),
                width = rect.width.toDp(),
                height = rect.height.toDp(),
            )
        }
    }
}

internal fun shouldExpandPlayerOnRelease(
    currentFraction: Float,
    velocityYPxPerSec: Float,
    flingVelocityThresholdPx: Float,
    isExpandedAtStart: Boolean,
): Boolean =
    when {
        velocityYPxPerSec <= -flingVelocityThresholdPx -> true
        velocityYPxPerSec >= flingVelocityThresholdPx -> false
        isExpandedAtStart -> currentFraction >= SETTLE_COLLAPSE_THRESHOLD
        else -> currentFraction >= SETTLE_EXPAND_THRESHOLD
    }

@Immutable
internal data class PlayerSheetLayoutInput(
    val viewportWidth: Dp,
    val viewportHeight: Dp,
    val collapsedBottomInset: Dp,
    val collapsedStartInset: Dp,
    val statusBarTopInset: Dp,
    val isPlaybackActive: Boolean,
    val dockProgress: Float = 0f,
    val systemBottomInset: Dp = 0.dp,
    val expandedArtworkRect: MorphRectDp? = null,
    val expandedPlayRect: MorphRectDp? = null,
    val isLiveStream: Boolean = false,
)

@Immutable
internal data class PlayerSheetMorphMetrics(
    val fraction: Float,
    val startInset: Dp,
    val endInset: Dp,
    val bottomOffset: Dp,
    val sheetHeight: Dp,
    val expandedViewportHeight: Dp,
    val topCornerRadius: Dp,
    val bottomCornerRadius: Dp,
    val borderAlpha: Float,
    val miniContentAlpha: Float,
    val expandedContentAlpha: Float,
    val backdropAlpha: Float,
    val isMorphing: Boolean,
    val sharedArtworkX: Dp,
    val sharedArtworkY: Dp,
    val sharedArtworkSize: Dp,
    val sharedArtworkCornerRadius: Dp,
    val sharedPlayX: Dp,
    val sharedPlayY: Dp,
    val sharedPlayWidth: Dp,
    val sharedPlayHeight: Dp,
    val sharedPlayCornerRadius: Dp,
)

private data class ExpandedMorphTargets(
    val artwork: MorphRectDp,
    val play: MorphRectDp,
    val playCorner: Dp,
)

private fun computeExpandedMorphTargets(input: PlayerSheetLayoutInput): ExpandedMorphTargets {
    val fallbackArtwork = computeFallbackExpandedArtworkRect(input)
    val artwork = input.expandedArtworkRect ?: fallbackArtwork
    val play = input.expandedPlayRect ?: computeFallbackExpandedPlayRect(input, artwork)
    val playCorner =
        if (input.isPlaybackActive) ExpandedPlayPlayingRadius else ExpandedPlayPausedRadius
    return ExpandedMorphTargets(artwork = artwork, play = play, playCorner = playCorner)
}

private fun computeFallbackExpandedArtworkRect(input: PlayerSheetLayoutInput): MorphRectDp {
    val availableArtworkWidth =
        (input.viewportWidth - ExpandedArtworkMargin).coerceIn(
            ExpandedArtworkMinSize,
            ExpandedArtworkMaxSize,
        )
    val artworkSize =
        minOf(availableArtworkWidth, input.viewportHeight * EXPANDED_ARTWORK_HEIGHT_RATIO)
    return MorphRectDp(
        left = (input.viewportWidth - artworkSize) / 2f,
        top = input.statusBarTopInset + ExpandedArtworkTopOffset,
        width = artworkSize,
        height = artworkSize,
    )
}

private fun computeFallbackExpandedPlayRect(
    input: PlayerSheetLayoutInput,
    artwork: MorphRectDp,
): MorphRectDp {
    val playY =
        (input.viewportHeight - ExpandedPlayBottomOffset).coerceAtLeast(
            artwork.top + artwork.height + ExpandedPlayMinGap,
        )
    return MorphRectDp(
        left = (input.viewportWidth - ExpandedPlayWidth) / 2f,
        top = playY,
        width = ExpandedPlayWidth,
        height = ExpandedPlayHeight,
    )
}

private fun resolveCollapsedCornerRadius(isLiveStream: Boolean, dock: Float): Dp =
    lerp(if (isLiveStream) MiniLiveCapsuleRadius else MiniCapsuleRadius, 0.dp, dock)

private fun resolveSharedPlayCornerRadius(
    isLiveStream: Boolean,
    expandedCorner: Dp,
    elementProgress: Float,
): Dp =
    lerp(if (isLiveStream) MiniLivePlayRadius else MiniPlayRadius, expandedCorner, elementProgress)

private fun resolveExpandedContentAlpha(fraction: Float): Float =
    ((fraction - NOW_PLAYING_FADE_START) / (NOW_PLAYING_FADE_END - NOW_PLAYING_FADE_START))
        .coerceIn(0f, 1f)

internal fun computePlayerSheetMorphMetrics(
    fraction: Float,
    input: PlayerSheetLayoutInput,
): PlayerSheetMorphMetrics {
    val f = fraction.coerceIn(0f, 1f)
    val dock = input.dockProgress.coerceIn(0f, 1f)
    val horizontalMargin = lerp(MiniOuterMargin, 0.dp, dock)
    val collapsedBottomOffset = lerp(input.collapsedBottomInset + MiniOuterMargin, 0.dp, dock)
    val collapsedHeight =
        lerp(MiniPlayerCapsuleHeight, MiniPlayerCapsuleHeight + input.systemBottomInset, dock)
    val collapsedCornerRadius = resolveCollapsedCornerRadius(input.isLiveStream, dock)
    val collapsedWidth =
        (input.viewportWidth - input.collapsedStartInset - horizontalMargin * 2).coerceAtLeast(
            MinCollapsedWidth,
        )
    val sheetHeight = lerp(collapsedHeight, input.viewportHeight, f)
    val expanded = computeExpandedMorphTargets(input)
    val miniPlayX = (collapsedWidth - MiniInnerInset - MiniPlaySize).coerceAtLeast(0.dp)
    val expandedAlpha = resolveExpandedContentAlpha(f)
    val elementProgress = (1f - (1f - f).pow(SHARED_ELEMENT_EASE_EXPONENT)).coerceIn(0f, 1f)
    val sharedPlayHeight = lerp(MiniPlaySize, expanded.play.height, elementProgress)
    val maxPlayY = (sheetHeight - MiniInnerInset - sharedPlayHeight).coerceAtLeast(MiniInnerInset)
    val sharedPlayY =
        lerp(MiniInnerInset, expanded.play.top, elementProgress).coerceAtMost(maxPlayY)

    return PlayerSheetMorphMetrics(
        fraction = f,
        startInset = lerp(input.collapsedStartInset + horizontalMargin, 0.dp, f),
        endInset = lerp(horizontalMargin, 0.dp, f),
        bottomOffset = lerp(collapsedBottomOffset, 0.dp, f),
        sheetHeight = sheetHeight,
        expandedViewportHeight = input.viewportHeight,
        topCornerRadius = lerp(collapsedCornerRadius, 0.dp, f),
        bottomCornerRadius = lerp(collapsedCornerRadius, 0.dp, f),
        borderAlpha = (1f - dock) * (1f - f),
        miniContentAlpha = (1f - f / MINI_FADE_END).coerceIn(0f, 1f),
        expandedContentAlpha = expandedAlpha,
        backdropAlpha = f * BACKDROP_MAX_ALPHA,
        isMorphing = f > SHARED_OVERLAY_EPSILON && f < 1f - SHARED_OVERLAY_EPSILON,
        sharedArtworkX = lerp(MiniInnerInset, expanded.artwork.left, elementProgress),
        sharedArtworkY = lerp(MiniInnerInset, expanded.artwork.top, elementProgress),
        sharedArtworkSize = lerp(MiniBadgeSize, expanded.artwork.width, elementProgress),
        sharedArtworkCornerRadius = lerp(MiniDiscRadius, ExpandedArtworkRadius, elementProgress),
        sharedPlayX = lerp(miniPlayX, expanded.play.left, elementProgress),
        sharedPlayY = sharedPlayY,
        sharedPlayWidth = lerp(MiniPlaySize, expanded.play.width, elementProgress),
        sharedPlayHeight = sharedPlayHeight,
        sharedPlayCornerRadius =
            resolveSharedPlayCornerRadius(input.isLiveStream, expanded.playCorner, elementProgress),
    )
}

/** Controller driving continuous interactive expansion (`0f = mini`, `1f = Now Playing`). */
@Stable
class ExpandablePlayerSheetState(
    private val scope: CoroutineScope,
    initialExpanded: Boolean = false,
) {
    private val expansionAnimatable = Animatable(if (initialExpanded) 1f else 0f)
    private var isExpandedAtDragStart: Boolean = initialExpanded

    val fraction: Float
        get() = expansionAnimatable.value

    val isExpanded: Boolean
        get() = fraction > EXPANDED_MIDPOINT

    val isCollapsed: Boolean
        get() = fraction <= SHARED_OVERLAY_EPSILON

    fun expand() {
        scope.launch { animateTo(1f) }
    }

    fun collapse() {
        scope.launch { animateTo(0f) }
    }

    fun startDrag() {
        isExpandedAtDragStart = isExpanded
    }

    fun dragBy(deltaYPx: Float, totalTravelPx: Float) {
        if (totalTravelPx <= 0f) return
        val next = (expansionAnimatable.value - deltaYPx / totalTravelPx).coerceIn(0f, 1f)
        scope.launch { expansionAnimatable.snapTo(next) }
    }

    fun snapToFraction(targetFraction: Float) {
        scope.launch { expansionAnimatable.snapTo(targetFraction.coerceIn(0f, 1f)) }
    }

    fun finishDrag(velocityYPxPerSec: Float, flingThresholdPx: Float) {
        val isExpanding =
            shouldExpandPlayerOnRelease(
                currentFraction = expansionAnimatable.value,
                velocityYPxPerSec = velocityYPxPerSec,
                flingVelocityThresholdPx = flingThresholdPx,
                isExpandedAtStart = isExpandedAtDragStart,
            )
        val normalizedVelocity =
            if (isExpanding) {
                (-velocityYPxPerSec / VELOCITY_NORMALIZER).coerceIn(0f, MAX_SPRING_INITIAL_VELOCITY)
            } else {
                (-velocityYPxPerSec / VELOCITY_NORMALIZER).coerceIn(
                    -MAX_SPRING_INITIAL_VELOCITY,
                    0f,
                )
            }
        scope.launch {
            animateTo(if (isExpanding) 1f else 0f, initialVelocity = normalizedVelocity)
        }
    }

    private suspend fun animateTo(target: Float, initialVelocity: Float = 0f) {
        expansionAnimatable.animateTo(
            targetValue = target,
            initialVelocity = initialVelocity,
            animationSpec =
                spring(
                    dampingRatio = SETTLE_DAMPING,
                    stiffness = SETTLE_STIFFNESS,
                ),
        )
    }
}

@Composable
fun rememberExpandablePlayerSheetState(
    initialExpanded: Boolean = false,
): ExpandablePlayerSheetState {
    val scope = rememberCoroutineScope()
    return remember(scope) {
        ExpandablePlayerSheetState(scope = scope, initialExpanded = initialExpanded)
    }
}
