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

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil3.compose.LocalPlatformContext
import dev.lscythe.app.timbre.core.designsystem.glyph.DEFAULT_HALFTONE_GRID_SIZE
import dev.lscythe.app.timbre.core.designsystem.theme.LocalTimbreDarkTheme
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.player_mini_buffering
import dev.lscythe.app.timbre.core.ui.glyph.prefetchCoverGlyph
import dev.lscythe.app.timbre.core.ui.model.TrackUi
import dev.lscythe.app.timbre.feature.player.PlayerUiState
import kotlin.math.abs
import org.jetbrains.compose.resources.stringResource

private const val TRACK_TRANSITION_MS = 200
private const val TRACK_SLIDE_DIVISOR = 6
private const val AXIS_NONE = 0
private const val AXIS_HORIZONTAL = 1
private const val AXIS_VERTICAL = 2

private val MiniOuterHorizontalPadding = 8.dp
private val MiniOuterVerticalPadding = 8.dp
private val MiniCapsuleCornerRadius = 19.dp
private val MiniLiveCapsuleCornerRadius = 31.dp
private val MiniCapsuleElevation = 8.dp
private val MiniCapsuleBorderWidth = 1.dp
private val MiniInnerPadding = 7.dp
private val MiniRowSpacing = 10.dp
private val MiniCenterVerticalSpacing = 6.dp
private val MiniSwipeThreshold = 52.dp

@Immutable
private data class MiniSwipeCallbacks(
    val onSkipNext: () -> Unit,
    val onSkipPrevious: () -> Unit,
    val onVerticalDragStart: (() -> Unit)?,
    val onVerticalDragBy: ((Float) -> Unit)?,
    val onVerticalDragEnd: ((Float) -> Unit)?,
)

/**
 * Embedded mini-player content rendered inside [ExpandablePlayerSheet] using an explicit 3-color
 * shell [palette] so dynamic Now Playing colors never leak into the collapsed capsule, while the
 * parent sheet handles unified drag/swipe gestures without detaching mid-drag.
 */
@Composable
internal fun EmbeddedMiniPlayerBar(
    state: PlayerUiState,
    palette: MiniPlayerPalette,
    transitionDirection: Int,
    isHidingSharedElements: Boolean,
    onTogglePlayPause: () -> Unit,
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

    Box(
        modifier =
            modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onOpenNowPlaying),
    ) {
        MiniPlayerCapsuleContent(
            state = state,
            track = currentTrack,
            palette = palette,
            transitionDirection = transitionDirection,
            isHidingSharedElements = isHidingSharedElements,
            onTogglePlayPause = onTogglePlayPause,
        )
    }
}

/**
 * Floating mini player displayed above navigation chrome when a track or live radio stream is
 * loaded. Tapping opens Now Playing; swiping left skips to the next track, swiping right skips to
 * the previous track, and dragging upward expands smoothly into Now Playing.
 */
@Composable
fun MiniPlayerBar(
    state: PlayerUiState,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onOpenNowPlaying: () -> Unit,
    modifier: Modifier = Modifier,
    onSkipPrevious: (() -> Unit)? = null,
    isEmbeddedInSheet: Boolean = false,
    isHidingSharedElements: Boolean = false,
    onVerticalDragStart: (() -> Unit)? = null,
    onVerticalDragBy: ((Float) -> Unit)? = null,
    onVerticalDragEnd: ((Float) -> Unit)? = null,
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

    val palette =
        rememberMiniPlayerPalette(
            isDarkTheme = LocalTimbreDarkTheme.current,
            isLiveStream = state.isLiveStream,
        )
    var transitionDirection by remember { mutableIntStateOf(1) }
    val swipeCallbacks =
        MiniSwipeCallbacks(
            onSkipNext = {
                transitionDirection = 1
                onSkipNext()
            },
            onSkipPrevious = {
                transitionDirection = -1
                onSkipPrevious?.invoke()
            },
            onVerticalDragStart = onVerticalDragStart,
            onVerticalDragBy = onVerticalDragBy,
            onVerticalDragEnd = onVerticalDragEnd,
        )

    val gestureModifier = Modifier.fillMaxWidth().miniPlayerCombinedGesture(swipeCallbacks)

    if (isEmbeddedInSheet) {
        Box(
            modifier =
                modifier
                    .then(gestureModifier)
                    .clickable(role = Role.Button, onClick = onOpenNowPlaying),
        ) {
            MiniPlayerCapsuleContent(
                state = state,
                track = currentTrack,
                palette = palette,
                transitionDirection = transitionDirection,
                isHidingSharedElements = isHidingSharedElements,
                onTogglePlayPause = onTogglePlayPause,
            )
        }
        return
    }

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(
                    horizontal = MiniOuterHorizontalPadding,
                    vertical = MiniOuterVerticalPadding,
                ),
    ) {
        Surface(
            onClick = onOpenNowPlaying,
            shape =
                RoundedCornerShape(
                    if (state.isLiveStream) {
                        MiniLiveCapsuleCornerRadius
                    } else {
                        MiniCapsuleCornerRadius
                    },
                ),
            color = palette.container,
            border = palette.border?.let { BorderStroke(MiniCapsuleBorderWidth, it) },
            shadowElevation = MiniCapsuleElevation,
            modifier = gestureModifier,
        ) {
            MiniPlayerCapsuleContent(
                state = state,
                track = currentTrack,
                palette = palette,
                transitionDirection = transitionDirection,
                isHidingSharedElements = isHidingSharedElements,
                onTogglePlayPause = onTogglePlayPause,
            )
        }
    }
}

@Composable
private fun Modifier.miniPlayerCombinedGesture(callbacks: MiniSwipeCallbacks): Modifier {
    val density = LocalDensity.current
    val swipeThresholdPx = remember(density) { with(density) { MiniSwipeThreshold.toPx() } }
    val latestCallbacks by rememberUpdatedState(callbacks)

    return this.pointerInput(swipeThresholdPx) {
        detectMiniPlayerGesture(
            swipeThresholdPx = swipeThresholdPx,
            callbacksProvider = { latestCallbacks },
        )
    }
}

private class MiniGestureDragState {
    var totalX: Float = 0f
    var totalY: Float = 0f
    var axis: Int = AXIS_NONE

    fun onMove(
        deltaX: Float,
        deltaY: Float,
        touchSlop: Float,
        callbacks: MiniSwipeCallbacks,
    ): Boolean {
        totalX += deltaX
        totalY += deltaY
        return when (axis) {
            AXIS_HORIZONTAL -> {
                true
            }
            AXIS_VERTICAL -> {
                callbacks.onVerticalDragBy?.invoke(deltaY)
                true
            }
            else -> {
                lockAxisAndDispatch(touchSlop, callbacks)
            }
        }
    }

    private fun lockAxisAndDispatch(touchSlop: Float, callbacks: MiniSwipeCallbacks): Boolean {
        val nextAxis = resolveLockedAxis(totalX, totalY, touchSlop, callbacks)
        axis = nextAxis
        if (nextAxis == AXIS_VERTICAL) {
            callbacks.onVerticalDragStart?.invoke()
            callbacks.onVerticalDragBy?.invoke(totalY)
        }
        return nextAxis != AXIS_NONE
    }
}

private suspend fun PointerInputScope.detectMiniPlayerGesture(
    swipeThresholdPx: Float,
    callbacksProvider: () -> MiniSwipeCallbacks,
) {
    val touchSlop = viewConfiguration.touchSlop
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        val velocityTracker = VelocityTracker()
        velocityTracker.addPosition(down.uptimeMillis, down.position)
        val drag = MiniGestureDragState()
        var isTracking = true
        while (isTracking) {
            val event = awaitPointerEvent()
            val change = event.changes.firstOrNull { pointer -> pointer.id == down.id }
            if (change == null || !change.pressed) {
                handleGestureRelease(
                    axis = drag.axis,
                    totalX = drag.totalX,
                    swipeThresholdPx = swipeThresholdPx,
                    velocityY = velocityTracker.calculateVelocity().y,
                    callbacks = callbacksProvider(),
                )
                isTracking = false
            } else {
                val delta = change.positionChange()
                velocityTracker.addPosition(change.uptimeMillis, change.position)
                if (drag.onMove(delta.x, delta.y, touchSlop, callbacksProvider())) {
                    change.consume()
                }
            }
        }
    }
}

private fun resolveLockedAxis(
    totalX: Float,
    totalY: Float,
    touchSlop: Float,
    callbacks: MiniSwipeCallbacks,
): Int {
    val absX = abs(totalX)
    val absY = abs(totalY)
    if (absX <= touchSlop && absY <= touchSlop) return AXIS_NONE
    val hasVerticalExpand = callbacks.onVerticalDragBy != null
    return when {
        absY > absX && totalY < 0f && hasVerticalExpand -> AXIS_VERTICAL
        absX >= absY -> AXIS_HORIZONTAL
        else -> AXIS_NONE
    }
}

private fun handleGestureRelease(
    axis: Int,
    totalX: Float,
    swipeThresholdPx: Float,
    velocityY: Float,
    callbacks: MiniSwipeCallbacks,
) {
    if (axis == AXIS_HORIZONTAL) {
        if (totalX >= swipeThresholdPx) {
            callbacks.onSkipPrevious()
        } else if (totalX <= -swipeThresholdPx) {
            callbacks.onSkipNext()
        }
    } else if (axis == AXIS_VERTICAL) {
        callbacks.onVerticalDragEnd?.invoke(velocityY)
    }
}

@Composable
private fun MiniPlayerCapsuleContent(
    state: PlayerUiState,
    track: TrackUi,
    palette: MiniPlayerPalette,
    transitionDirection: Int,
    isHidingSharedElements: Boolean,
    onTogglePlayPause: () -> Unit,
) {
    val latestProgress by rememberUpdatedState(state.progressFraction)
    val isLiveStream by rememberUpdatedState(state.isLiveStream)
    val latestLiveLabel by rememberUpdatedState(state.liveNowPlayingLabel)
    val isPlaybackActive by rememberUpdatedState(state.isPlaybackActive)
    val isBuffering by rememberUpdatedState(state.isBuffering)
    val sharedAlpha = if (isHidingSharedElements) 0f else 1f

    Row(
        modifier = Modifier.fillMaxWidth().padding(MiniInnerPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MiniRowSpacing),
    ) {
        AnimatedContent(
            targetState = track,
            contentKey = { target -> target.id },
            transitionSpec = { miniTrackTransitionSpec(transitionDirection) },
            label = "mini_player_track",
            modifier = Modifier.weight(1f).clipToBounds(),
        ) { displayedTrack ->
            MiniPlayerTrackSlot(
                track = displayedTrack,
                isLiveStream = isLiveStream,
                liveNowPlayingLabel = latestLiveLabel,
                progressFraction = latestProgress,
                palette = palette,
                badgeAlpha = sharedAlpha,
                isPlaying = isPlaybackActive,
                isBuffering = isBuffering,
            )
        }
        MiniPlayPauseSquircle(
            isPlaying = state.isPlaybackActive,
            isBuffering = state.isBuffering,
            isLiveStream = isLiveStream,
            palette = palette,
            onClick = onTogglePlayPause,
            modifier = Modifier.alpha(sharedAlpha),
        )
    }
}

@Composable
private fun MiniPlayerTrackSlot(
    track: TrackUi,
    isLiveStream: Boolean,
    liveNowPlayingLabel: String?,
    progressFraction: Float,
    palette: MiniPlayerPalette,
    badgeAlpha: Float,
    isPlaying: Boolean,
    isBuffering: Boolean,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MiniRowSpacing),
    ) {
        MiniPlayerLeadingBadge(
            isLiveStream = isLiveStream,
            title = track.title,
            artworkUri = track.artworkUri,
            accentColor = palette.accent,
            isPlaying = isPlaying,
            modifier = Modifier.alpha(badgeAlpha),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(MiniCenterVerticalSpacing),
        ) {
            MiniPlayerHeaderLine(
                trackKey = track.id.value,
                title = track.title,
                subtitle =
                    if (isBuffering) {
                        stringResource(I18nRes.string.player_mini_buffering)
                    } else {
                        track.artistDisplayName
                    },
                titleColor = palette.title,
                subtitleColor = palette.subtitle,
            )
            if (isLiveStream) {
                MiniLiveSignalRow(
                    liveNowPlayingLabel = liveNowPlayingLabel,
                    palette = palette,
                )
            } else {
                MiniDotProgressBar(
                    progressFraction = progressFraction,
                    palette = palette,
                )
            }
        }
    }
}

private fun miniTrackTransitionSpec(direction: Int): ContentTransform {
    val slideSpec = tween<IntOffset>(TRACK_TRANSITION_MS, easing = FastOutSlowInEasing)
    val fadeSpec = tween<Float>(TRACK_TRANSITION_MS)
    val sign = if (direction >= 0) 1 else -1
    val enter =
        slideInHorizontally(slideSpec) { width -> -sign * width / TRACK_SLIDE_DIVISOR } +
            fadeIn(fadeSpec)
    val exit =
        slideOutHorizontally(slideSpec) { width -> sign * width / TRACK_SLIDE_DIVISOR } +
            fadeOut(fadeSpec)
    return enter togetherWith exit
}
