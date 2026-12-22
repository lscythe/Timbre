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
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.lscythe.app.timbre.core.designsystem.theme.LocalTimbreDarkTheme
import dev.lscythe.app.timbre.core.designsystem.theme.timbreFloatShadow
import kotlin.math.floor

private const val REFRESH_SPIN_DURATION_MS = 960
private const val FOLD_OUT_DURATION_MS = 260
private const val MAX_PULL_DISTANCE_FRACTION = 1.2f
private const val MIN_VISIBLE_FRACTION = 0.01f
private const val UNLIT_DOT_ALPHA = 0.25f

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
    var isPreviouslyRefreshing by remember { mutableStateOf(false) }
    var isFoldingOut by remember { mutableStateOf(false) }
    val foldProgress = remember { Animatable(0f) }

    LaunchedEffect(isRefreshing) {
        if (isPreviouslyRefreshing && !isRefreshing) {
            isFoldingOut = true
            foldProgress.snapTo(0f)
            foldProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(FOLD_OUT_DURATION_MS, easing = FastOutSlowInEasing),
            )
            isFoldingOut = false
        }
        isPreviouslyRefreshing = isRefreshing
    }

    val distanceFraction = state.distanceFraction
    val isReadyToRelease = !isRefreshing && !isFoldingOut && distanceFraction >= 1f
    ReleaseHapticEffect(isReadyToRelease = isReadyToRelease)

    val phase = resolvePullPhase(isRefreshing, isFoldingOut, distanceFraction)
    if (phase == PullRefreshPhase.PULL && distanceFraction <= MIN_VISIBLE_FRACTION) return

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
                    translationY =
                        computePillTranslationY(
                            phase = phase,
                            distanceFraction = distanceFraction,
                            foldValue = foldProgress.value,
                            thresholdPx = thresholdPx,
                            pillSizePx = pillSizePx,
                        )
                }
                .size(PullPillSize)
                .timbreFloatShadow(CircleShape, isDark),
    ) {
        PullRefreshRingContent(
            phase = phase,
            distanceFraction = distanceFraction,
            foldProgressProvider = { foldProgress.value },
            palette = palette,
        )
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

@Composable
private fun PullRefreshRingContent(
    phase: PullRefreshPhase,
    distanceFraction: Float,
    foldProgressProvider: () -> Float,
    palette: PullPalette,
) {
    val spinState: State<Float>? =
        if (phase == PullRefreshPhase.REFRESHING) {
            rememberInfiniteTransition(label = "pull_refresh_spin")
                .animateFloat(
                    initialValue = 0f,
                    targetValue = 1f,
                    animationSpec =
                        infiniteRepeatable(
                            animation = tween(REFRESH_SPIN_DURATION_MS, easing = LinearEasing),
                            repeatMode = RepeatMode.Restart,
                        ),
                    label = "pull_refresh_angle",
                )
        } else {
            null
        }

    Box(modifier = Modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            when (phase) {
                PullRefreshPhase.PULL ->
                    drawPullDots(
                        litCount = pullLitDotCount(distanceFraction, PULL_DOT_COUNT),
                        palette = palette,
                    )
                PullRefreshPhase.RELEASE -> drawReleaseDots(palette = palette)
                PullRefreshPhase.REFRESHING ->
                    drawRefreshingDots(spinProgress = spinState?.value ?: 0f, palette = palette)
                PullRefreshPhase.DONE ->
                    drawDoneDots(foldProgress = foldProgressProvider(), palette = palette)
            }
        }
    }
}

private fun computePillTranslationY(
    phase: PullRefreshPhase,
    distanceFraction: Float,
    foldValue: Float,
    thresholdPx: Float,
    pillSizePx: Float,
): Float =
    when (phase) {
        PullRefreshPhase.REFRESHING -> thresholdPx
        PullRefreshPhase.DONE -> (thresholdPx + pillSizePx) * (1f - foldValue) - pillSizePx
        PullRefreshPhase.PULL,
        PullRefreshPhase.RELEASE ->
            distanceFraction.coerceIn(0f, MAX_PULL_DISTANCE_FRACTION) * thresholdPx -
                pillSizePx * (1f - distanceFraction.coerceIn(0f, 1f))
    }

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
