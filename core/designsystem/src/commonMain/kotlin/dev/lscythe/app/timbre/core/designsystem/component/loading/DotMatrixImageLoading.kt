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
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToInt

private const val IMAGE_LOADING_DURATION_MS = 1600
private const val IMAGE_REVEAL_DURATION_MS = 420
private const val IMAGE_LOADING_DOT_ALPHA = 0.42f
private const val MIN_LOADING_DOTS = 4
private const val MAX_LOADING_DOTS = 8
private const val MIN_RADIUS_FACTOR = 0.25f
private const val MAX_RADIUS_FACTOR = 1.0f
private const val RADIUS_FACTOR_SPAN = MAX_RADIUS_FACTOR - MIN_RADIUS_FACTOR
private const val MAX_RADIUS_CELL_FRACTION = 0.26f
private const val REVEAL_FULL_CELL_FACTOR = 0.74f
private const val FULL_CYCLE_RADIANS = 2.0 * PI
private const val TARGET_CELL_SIZE_DP = 24f

private val MinLoadingInset = 6.dp

@Composable
fun DotMatrixImageLoadingOverlay(
    isLoading: Boolean,
    isRevealing: Boolean,
    onRevealFinish: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    dotColor: Color =
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = IMAGE_LOADING_DOT_ALPHA),
    accentColor: Color = MaterialTheme.colorScheme.primary,
) {
    if (!isLoading && !isRevealing) return

    if (isRevealing) {
        ImageRevealMask(
            containerColor = containerColor,
            onRevealFinish = onRevealFinish,
            modifier = modifier,
        )
    } else {
        ImageLoadingDotGrid(
            containerColor = containerColor,
            dotColor = dotColor,
            accentColor = accentColor,
            modifier = modifier,
        )
    }
}

@Composable
private fun ImageLoadingDotGrid(
    containerColor: Color,
    dotColor: Color,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val progress =
        rememberInfiniteTransition(label = "image_loading_wave")
            .animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec =
                    infiniteRepeatable(
                        animation = tween(IMAGE_LOADING_DURATION_MS, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart,
                    ),
                label = "image_loading_progress",
            )
    Canvas(modifier = modifier) {
        drawRect(color = containerColor)
        drawImageLoadingGrid(
            progress = progress.value,
            dotColor = dotColor,
            accentColor = accentColor,
        )
    }
}

@Composable
private fun ImageRevealMask(
    containerColor: Color,
    onRevealFinish: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val reveal = remember { Animatable(0f) }
    val currentOnRevealFinish by rememberUpdatedState(onRevealFinish)
    LaunchedEffect(Unit) {
        reveal.animateTo(
            targetValue = 1f,
            animationSpec = tween(IMAGE_REVEAL_DURATION_MS, easing = FastOutSlowInEasing),
        )
        currentOnRevealFinish()
    }
    Canvas(
        modifier = modifier.graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen },
    ) {
        drawRect(color = containerColor)
        drawRevealApertures(revealProgress = reveal.value)
    }
}

private fun DrawScope.drawImageLoadingGrid(
    progress: Float,
    dotColor: Color,
    accentColor: Color,
) {
    val minSide = min(size.width, size.height)
    if (minSide <= 0f) return
    val gridCount = imageLoadingGridCount(minSide / TARGET_CELL_SIZE_DP.dp.toPx())
    val inset = min(MinLoadingInset.toPx(), minSide * MAX_RADIUS_CELL_FRACTION)
    val usable = (minSide - 2f * inset).coerceAtLeast(0f)
    val cellStepX = (size.width - 2f * inset).coerceAtLeast(0f) / (gridCount - 1).coerceAtLeast(1)
    val cellStepY = (size.height - 2f * inset).coerceAtLeast(0f) / (gridCount - 1).coerceAtLeast(1)
    val maxRadius = usable / gridCount * MAX_RADIUS_CELL_FRACTION

    for (row in 0 until gridCount) {
        val cy = inset + row * cellStepY
        for (col in 0 until gridCount) {
            val cx = inset + col * cellStepX
            val factor = imageLoadingDotRadiusFactor(row, col, gridCount, gridCount, progress)
            val color = if (isAccentAnchorDot(row, col, gridCount)) accentColor else dotColor
            drawCircle(color = color, radius = maxRadius * factor, center = Offset(cx, cy))
        }
    }
}

private fun DrawScope.drawRevealApertures(revealProgress: Float) {
    val minSide = min(size.width, size.height)
    if (minSide <= 0f) return
    val gridCount = imageLoadingGridCount(minSide / TARGET_CELL_SIZE_DP.dp.toPx())
    val cellStepX = size.width / gridCount
    val cellStepY = size.height / gridCount
    val maxStep = maxOf(cellStepX, cellStepY)
    val radius = revealApertureRadius(maxStep, revealProgress)
    if (radius <= 0f) return

    for (row in 0 until gridCount) {
        val cy = (row + 0.5f) * cellStepY
        for (col in 0 until gridCount) {
            val cx = (col + 0.5f) * cellStepX
            drawCircle(
                color = Color.Black,
                radius = radius,
                center = Offset(cx, cy),
                blendMode = BlendMode.DstOut,
            )
        }
    }
}

private fun imageLoadingGridCount(rawCount: Float): Int =
    floor(rawCount).roundToInt().coerceIn(MIN_LOADING_DOTS, MAX_LOADING_DOTS)

internal fun imageLoadingDotRadiusFactor(
    row: Int,
    col: Int,
    rows: Int,
    cols: Int,
    progress: Float,
): Float {
    val maxDiagonal = (rows + cols - 2).coerceAtLeast(1)
    val phase = progress - (row + col).toFloat() / maxDiagonal
    val wave = ((1.0 + cos(phase * FULL_CYCLE_RADIANS)) / 2.0).toFloat()
    return MIN_RADIUS_FACTOR + wave * RADIUS_FACTOR_SPAN
}

internal fun isAccentAnchorDot(row: Int, col: Int, rows: Int): Boolean = row == rows - 1 && col == 0

internal fun revealApertureRadius(cellStep: Float, revealProgress: Float): Float =
    cellStep * REVEAL_FULL_CELL_FACTOR * revealProgress.coerceIn(0f, 1f)
