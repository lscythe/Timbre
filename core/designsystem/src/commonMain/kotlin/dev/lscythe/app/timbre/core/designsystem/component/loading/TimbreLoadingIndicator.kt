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

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin

private const val RING_DOT_COUNT = 12
private const val INDETERMINATE_CYCLE_MS = 1080
private const val TAIL_LENGTH = 3
private const val HEAD_RADIUS_MULTIPLIER = 1.32f
private const val DOT_RADIUS_FRACTION = 0.085f
private const val RING_RADIUS_FRACTION = 0.39f
private const val UNLIT_ALPHA = 0.35f
private const val PERCENT_SCALE = 100
private const val FULL_TURN_RADIANS = 2.0 * PI
private const val TWELVE_OCLOCK_RADIANS = -PI / 2.0

private val DefaultIndicatorSize = 48.dp
private val DefaultDeterminateSize = 84.dp

internal sealed interface LoadingDotRole {
    data object Head : LoadingDotRole

    data object Filled : LoadingDotRole

    data class Tail(val intensity: Float) : LoadingDotRole

    data object Unlit : LoadingDotRole
}

private data class RingPalette(
    val filled: Color,
    val unlit: Color,
    val accent: Color,
)

@Composable
fun TimbreLoadingIndicator(
    modifier: Modifier = Modifier,
    dotColor: Color = MaterialTheme.colorScheme.onSurface,
    unlitDotColor: Color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = UNLIT_ALPHA),
    accentColor: Color = MaterialTheme.colorScheme.primary,
) {
    val progress =
        rememberInfiniteTransition(label = "timbre_loading_ring")
            .animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec =
                    infiniteRepeatable(
                        animation = tween(INDETERMINATE_CYCLE_MS, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart,
                    ),
                label = "timbre_loading_head",
            )
    val palette = RingPalette(filled = dotColor, unlit = unlitDotColor, accent = accentColor)
    Canvas(
        modifier =
            modifier.size(DefaultIndicatorSize).semantics {
                progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
            },
    ) {
        val headIndex = floor(progress.value * RING_DOT_COUNT).toInt() % RING_DOT_COUNT
        drawRingDots(palette = palette) { index ->
            indeterminateRingDotRole(
                index = index,
                dotCount = RING_DOT_COUNT,
                headIndex = headIndex,
            )
        }
    }
}

@Composable
fun TimbreLoadingIndicator(
    progress: () -> Float,
    modifier: Modifier = Modifier,
    showLabel: Boolean = true,
    dotColor: Color = MaterialTheme.colorScheme.onSurface,
    unlitDotColor: Color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = UNLIT_ALPHA),
    accentColor: Color = MaterialTheme.colorScheme.primary,
) {
    val palette = RingPalette(filled = dotColor, unlit = unlitDotColor, accent = accentColor)
    val clampedProgress = progress().coerceIn(0f, 1f)
    Box(
        modifier =
            modifier.size(DefaultDeterminateSize).semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(clampedProgress, 0f..1f)
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRingDots(palette = palette) { index ->
                determinateRingDotRole(
                    index = index,
                    dotCount = RING_DOT_COUNT,
                    progress = clampedProgress,
                )
            }
        }
        if (showLabel) {
            Text(
                text = formatProgressPercent(clampedProgress),
                style =
                    MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace),
                color = dotColor,
            )
        }
    }
}

private fun DrawScope.drawRingDots(
    palette: RingPalette,
    roleForIndex: (Int) -> LoadingDotRole,
) {
    val minSide = size.minDimension
    if (minSide <= 0f) return
    val baseRadius = minSide * DOT_RADIUS_FRACTION
    val ringRadius = minSide * RING_RADIUS_FRACTION
    val centerX = size.width / 2f
    val centerY = size.height / 2f

    for (index in 0 until RING_DOT_COUNT) {
        val angle = TWELVE_OCLOCK_RADIANS + index * FULL_TURN_RADIANS / RING_DOT_COUNT
        val cx = centerX + cos(angle).toFloat() * ringRadius
        val cy = centerY + sin(angle).toFloat() * ringRadius
        val role = roleForIndex(index)
        val color = roleColor(role = role, palette = palette)
        val radius =
            if (role == LoadingDotRole.Head) baseRadius * HEAD_RADIUS_MULTIPLIER else baseRadius
        drawCircle(color = color, radius = radius, center = Offset(cx, cy))
    }
}

private fun roleColor(role: LoadingDotRole, palette: RingPalette): Color =
    when (role) {
        LoadingDotRole.Head -> palette.accent
        LoadingDotRole.Filled -> palette.filled
        is LoadingDotRole.Tail -> lerp(palette.unlit, palette.filled, role.intensity)
        LoadingDotRole.Unlit -> palette.unlit
    }

internal fun indeterminateRingDotRole(
    index: Int,
    dotCount: Int,
    headIndex: Int,
): LoadingDotRole {
    val behindHead = ((headIndex - index) % dotCount + dotCount) % dotCount
    return when {
        behindHead == 0 -> LoadingDotRole.Head
        behindHead <= TAIL_LENGTH ->
            LoadingDotRole.Tail(intensity = 1f - (behindHead - 1).toFloat() / TAIL_LENGTH)
        else -> LoadingDotRole.Unlit
    }
}

internal fun determinateRingDotRole(
    index: Int,
    dotCount: Int,
    progress: Float,
): LoadingDotRole {
    val clamped = progress.coerceIn(0f, 1f)
    if (clamped <= 0f) return LoadingDotRole.Unlit
    val activeCount = ceil(clamped * dotCount).toInt().coerceIn(1, dotCount)
    val headIndex = activeCount - 1
    return when {
        index < headIndex -> LoadingDotRole.Filled
        index == headIndex -> LoadingDotRole.Head
        else -> LoadingDotRole.Unlit
    }
}

internal fun formatProgressPercent(progress: Float): String {
    val percent = (progress.coerceIn(0f, 1f) * PERCENT_SCALE).roundToInt()
    return "$percent%"
}
