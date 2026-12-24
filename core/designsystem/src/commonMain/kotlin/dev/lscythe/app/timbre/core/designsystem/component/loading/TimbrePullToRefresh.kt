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

package dev.lscythe.app.timbre.core.designsystem.component.loading

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import dev.lscythe.app.timbre.core.designsystem.theme.LocalTimbreDarkTheme
import dev.lscythe.app.timbre.core.designsystem.theme.timbreFloatShadow
import kotlin.math.floor
import kotlinx.coroutines.flow.first

private const val REFRESH_SPIN_DURATION_MS = 1200
private const val FOLD_OUT_DURATION_MS = 260
private const val MAX_PULL_DISTANCE_FRACTION = 1.2f
private const val MIN_VISIBLE_FRACTION = 0.01f
private const val FADE_IN_DISTANCE_FRACTION = 0.3f
private const val MIN_PILL_SCALE = 0.6f
private const val ARMED_PILL_SCALE = 1.13f
private const val UNLIT_DOT_ALPHA = 0.45f

private val PullRefreshThreshold = 72.dp
private val PullPillSize = 44.dp

internal enum class PullRefreshPhase {
    PULL,
    RELEASE,
    REFRESHING,
    DONE,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimbrePullToRefreshBox(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    indicatorTopPadding: Dp = 0.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val state = rememberPullToRefreshState()
    val thresholdPx = with(LocalDensity.current) { PullRefreshThreshold.toPx() }
    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        state = state,
        modifier = modifier,
        indicator = {
            TimbrePullToRefreshIndicator(
                state = state,
                isRefreshing = isRefreshing,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = indicatorTopPadding),
            )
        },
        content = {
            Box(
                modifier =
                    Modifier.fillMaxSize().graphicsLayer {
                        translationY =
                            computePullContentTranslationY(
                                distanceFraction = state.distanceFraction,
                                thresholdPx = thresholdPx,
                            )
                    },
                content = content,
            )
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimbrePullToRefreshIndicator(
    state: PullToRefreshState,
    isRefreshing: Boolean,
    modifier: Modifier = Modifier,
) {
    val motion = remember { PullRefreshMotion() }
    LaunchedEffect(isRefreshing) {
        if (isRefreshing) {
            motion.spin()
        } else {
            motion.settle { state.distanceFraction }
        }
    }

    val distanceFraction = state.distanceFraction
    val phase = resolvePullPhase(isRefreshing, motion.isSettling, distanceFraction)
    val isReadyToRelease = phase == PullRefreshPhase.RELEASE
    ReleaseHapticEffect(isReadyToRelease = isReadyToRelease)
    val armed =
        animateFloatAsState(
            targetValue = if (isReadyToRelease) 1f else 0f,
            animationSpec =
                spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
            label = "pull_refresh_armed",
        )
    if (phase == PullRefreshPhase.PULL && distanceFraction <= MIN_VISIBLE_FRACTION) return
    PullRefreshPill(
        distanceFraction = distanceFraction,
        ringProvider = {
            val isSpun = phase == PullRefreshPhase.REFRESHING || phase == PullRefreshPhase.DONE
            PullRing(
                litCount = if (isSpun) PULL_DOT_COUNT else pullLitDotCount(distanceFraction),
                turn = motion.turn.value,
                fold = motion.fold.value,
                armed = armed.value,
                isLeadAccent = isSpun,
            )
        },
        modifier = modifier,
    )
}

private class PullRefreshMotion {
    val turn = Animatable(0f)
    val fold = Animatable(0f)
    var isSettling by mutableStateOf(false)
        private set

    suspend fun spin() {
        isSettling = true
        reset()
        turn.animateTo(
            targetValue = 1f,
            animationSpec =
                infiniteRepeatable(tween(REFRESH_SPIN_DURATION_MS, easing = LinearEasing)),
        )
    }

    suspend fun settle(distanceFraction: () -> Float) {
        if (!isSettling) return
        fold.animateTo(
            targetValue = 1f,
            animationSpec = tween(FOLD_OUT_DURATION_MS, easing = FastOutSlowInEasing),
        )
        snapshotFlow(distanceFraction).first { it <= MIN_VISIBLE_FRACTION }
        reset()
        isSettling = false
    }

    private suspend fun reset() {
        turn.snapTo(0f)
        fold.snapTo(0f)
    }
}

@Composable
private fun PullRefreshPill(
    distanceFraction: Float,
    ringProvider: () -> PullRing,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val thresholdPx = with(density) { PullRefreshThreshold.toPx() }
    val pillSizePx = with(density) { PullPillSize.toPx() }
    val isDark = LocalTimbreDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    val pillColor =
        if (isDark) colorScheme.surfaceContainerHigh else colorScheme.surfaceContainerLowest
    val palette =
        PullPalette(
            lit = colorScheme.onSurface,
            unlit = colorScheme.onSurfaceVariant.copy(alpha = UNLIT_DOT_ALPHA),
            accent = colorScheme.primary,
        )

    Surface(
        shape = CircleShape,
        color = pillColor,
        modifier =
            modifier
                .graphicsLayer {
                    val ring = ringProvider()
                    val scale = pullPillScale(distanceFraction, ring.armed, ring.fold)
                    scaleX = scale
                    scaleY = scale
                    alpha = pullPillAlpha(distanceFraction, ring.fold)
                    compositingStrategy = CompositingStrategy.ModulateAlpha
                    translationY =
                        computePillTranslationY(distanceFraction, thresholdPx, pillSizePx)
                }
                .size(PullPillSize)
                .timbreFloatShadow(CircleShape, isDark),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawPullRing(ring = ringProvider(), palette = palette)
        }
    }
}

@Composable
private fun ReleaseHapticEffect(isReadyToRelease: Boolean) {
    val haptic = LocalHapticFeedback.current
    var isHapticTriggered by remember { mutableStateOf(false) }
    SideEffect {
        if (isReadyToRelease && !isHapticTriggered) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            isHapticTriggered = true
        } else if (!isReadyToRelease) {
            isHapticTriggered = false
        }
    }
}

internal fun computePillTranslationY(
    distanceFraction: Float,
    thresholdPx: Float,
    pillSizePx: Float,
): Float = (computePullContentTranslationY(distanceFraction, thresholdPx) - pillSizePx) / 2f

internal fun pullPillScale(distanceFraction: Float, armed: Float, fold: Float): Float =
    lerp(MIN_PILL_SCALE, 1f, distanceFraction.coerceIn(0f, 1f)) *
        lerp(1f, ARMED_PILL_SCALE, armed) *
        lerp(1f, MIN_PILL_SCALE, fold)

internal fun pullPillAlpha(distanceFraction: Float, fold: Float): Float =
    (distanceFraction / FADE_IN_DISTANCE_FRACTION).coerceIn(0f, 1f) * (1f - fold)

internal fun pullLitDotCount(distanceFraction: Float, dotCount: Int = PULL_DOT_COUNT): Int =
    floor(distanceFraction.coerceIn(0f, 1f) * dotCount).toInt().coerceIn(0, dotCount)

internal fun resolvePullPhase(
    isRefreshing: Boolean,
    isFoldingOut: Boolean,
    distanceFraction: Float,
): PullRefreshPhase =
    when {
        isRefreshing -> PullRefreshPhase.REFRESHING
        isFoldingOut -> PullRefreshPhase.DONE
        distanceFraction >= 1f -> PullRefreshPhase.RELEASE
        else -> PullRefreshPhase.PULL
    }

internal fun computePullContentTranslationY(
    distanceFraction: Float,
    thresholdPx: Float,
): Float = distanceFraction.coerceIn(0f, MAX_PULL_DISTANCE_FRACTION) * thresholdPx

internal fun pullRingDotOffsetFactor(foldProgress: Float): Float =
    1f - foldProgress.coerceIn(0f, 1f)
