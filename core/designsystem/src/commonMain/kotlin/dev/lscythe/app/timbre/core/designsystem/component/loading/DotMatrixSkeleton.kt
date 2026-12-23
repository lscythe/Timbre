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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.NonRestartableComposable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.State
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import dev.lscythe.app.timbre.core.designsystem.theme.TimbreShapeTokens
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToInt

private const val SKELETON_WAVE_DURATION_MS = 1200
private const val DEFAULT_BAND_HALF_WIDTH = 0.36f
private const val WAVE_START = -0.06f
private const val WAVE_SPACING = 1.2f
private const val WAVE_SLANT = 0.12f
private const val DEFAULT_STAGGER_OFFSET = 0.14f
private const val DOT_ALPHA = 0.28f
private const val MIN_VISIBLE_INTENSITY = 0.01f
private const val DEFAULT_MIN_DOTS = 1
private const val DEFAULT_MAX_DOTS = 24
private const val COMPACT_SIZE_THRESHOLD_DP = 28
private const val COMPACT_RADIUS_STEP_FACTOR = 0.24f

private val DefaultDotPitch = 8.dp
private val DefaultMaxDotRadius = 1.7.dp
private val DefaultGridInset = 5.dp
private val DefaultCircleEdgeMargin = 2.dp

val LocalSkeletonWaveProgress: ProvidableCompositionLocal<State<Float>?> =
    staticCompositionLocalOf {
        null
    }

@Composable
fun SkeletonWaveScope(content: @Composable () -> Unit) {
    val progressState = rememberSkeletonWaveProgress()
    CompositionLocalProvider(LocalSkeletonWaveProgress provides progressState, content = content)
}

@Composable
private fun rememberSkeletonWaveProgress(): State<Float> =
    rememberInfiniteTransition(label = "skeleton_wave")
        .animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec =
                infiniteRepeatable(
                    animation = tween(SKELETON_WAVE_DURATION_MS, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart,
                ),
            label = "skeleton_wave_progress",
        )

@Composable
fun DotMatrixSkeleton(
    modifier: Modifier = Modifier,
    shape: Shape = TimbreShapeTokens.Large,
    staggerIndex: Int = 0,
    isCircular: Boolean = shape == CircleShape,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    dotColor: Color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = DOT_ALPHA),
) {
    val progressState = LocalSkeletonWaveProgress.current ?: rememberSkeletonWaveProgress()
    val staggerOffset = staggerIndex * DEFAULT_STAGGER_OFFSET

    Canvas(modifier = modifier.clip(shape)) {
        drawRect(color = containerColor)
        drawDotMatrix(
            isCircular = isCircular,
            wave = SkeletonWave(progress = progressState.value, staggerColumns = staggerOffset),
            dotColor = dotColor,
        )
    }
}

private data class DotMatrixGeometry(
    val rows: Int,
    val cols: Int,
    val insetX: Float,
    val insetY: Float,
    val stepX: Float,
    val stepY: Float,
    val maxRadiusPx: Float,
    val edgeMarginPx: Float,
)

private fun DrawScope.computeDotMatrixGeometry(): DotMatrixGeometry? {
    val minSide = min(size.width, size.height)
    if (minSide <= 0f) return null

    val baseInset = DefaultGridInset.toPx()
    val insetX = min(baseInset, size.width * COMPACT_RADIUS_STEP_FACTOR)
    val insetY = min(baseInset, size.height * COMPACT_RADIUS_STEP_FACTOR)
    val usableWidth = (size.width - 2f * insetX).coerceAtLeast(0f)
    val usableHeight = (size.height - 2f * insetY).coerceAtLeast(0f)
    val pitchPx = DefaultDotPitch.toPx()
    val cols = skeletonGridCount(usableWidth, pitchPx, DEFAULT_MIN_DOTS, DEFAULT_MAX_DOTS)
    val rows = skeletonGridCount(usableHeight, pitchPx, DEFAULT_MIN_DOTS, DEFAULT_MAX_DOTS)

    val stepX = if (cols > 1) usableWidth / (cols - 1) else 0f
    val stepY = if (rows > 1) usableHeight / (rows - 1) else 0f
    val maxRadiusPx =
        if (minSide < COMPACT_SIZE_THRESHOLD_DP.dp.toPx()) {
            val minStep = min(stepX, stepY).takeIf { it > 0f } ?: pitchPx
            min(DefaultMaxDotRadius.toPx(), minStep * COMPACT_RADIUS_STEP_FACTOR)
        } else {
            DefaultMaxDotRadius.toPx()
        }
    return DotMatrixGeometry(
        rows = rows,
        cols = cols,
        insetX = insetX,
        insetY = insetY,
        stepX = stepX,
        stepY = stepY,
        maxRadiusPx = maxRadiusPx,
        edgeMarginPx = DefaultCircleEdgeMargin.toPx(),
    )
}

private fun DrawScope.drawDotMatrix(
    isCircular: Boolean,
    wave: SkeletonWave,
    dotColor: Color,
) {
    val geometry = computeDotMatrixGeometry() ?: return
    val bounds =
        CircleBounds(
            width = size.width,
            height = size.height,
            edgeMargin = geometry.edgeMarginPx,
        )
    for (col in 0 until geometry.cols) {
        val cx = dotCenter(col, geometry.cols, geometry.insetX, geometry.stepX, size.width)
        for (row in 0 until geometry.rows) {
            val cy = dotCenter(row, geometry.rows, geometry.insetY, geometry.stepY, size.height)
            val intensity = skeletonDotIntensity(col, geometry.cols, wave, y = cy / size.height)
            val isHidden =
                intensity <= MIN_VISIBLE_INTENSITY ||
                    isCircular && !isDotInsideCircle(cx, cy, geometry.maxRadiusPx, bounds)
            if (isHidden) continue
            drawCircle(
                color = dotColor,
                radius = geometry.maxRadiusPx,
                center = Offset(cx, cy),
                alpha = intensity,
            )
        }
    }
}

private fun dotCenter(index: Int, count: Int, insetPx: Float, stepPx: Float, sizePx: Float): Float =
    if (count > 1) insetPx + index * stepPx else sizePx / 2f

@Composable
@NonRestartableComposable
fun SkeletonBar(
    modifier: Modifier = Modifier,
    shape: Shape = CircleShape,
    staggerIndex: Int = 0,
    baseColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    dotColor: Color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = DOT_ALPHA),
) {
    DotMatrixSkeleton(
        modifier = modifier,
        shape = shape,
        staggerIndex = staggerIndex,
        isCircular = false,
        containerColor = baseColor,
        dotColor = dotColor,
    )
}

internal data class SkeletonWave(
    val progress: Float,
    val staggerColumns: Float = 0f,
    val bandHalfWidth: Float = DEFAULT_BAND_HALF_WIDTH,
)

internal data class CircleBounds(
    val width: Float,
    val height: Float,
    val edgeMargin: Float,
)

internal fun skeletonGridCount(sizePx: Float, pitchPx: Float, minCount: Int, maxCount: Int): Int {
    if (pitchPx <= 0f || sizePx <= 0f) return minCount
    return floor(sizePx / pitchPx).roundToInt().coerceIn(minCount, maxCount)
}

internal fun skeletonDotIntensity(
    col: Int,
    cols: Int,
    wave: SkeletonWave,
    y: Float = 0.5f,
): Float {
    val x = if (cols > 1) col.toFloat() / (cols - 1) else 0.5f
    val waveX =
        WAVE_START + wave.progress * WAVE_SPACING - wave.staggerColumns + (0.5f - y) * WAVE_SLANT
    val offsetFromWave = (x - waveX).mod(WAVE_SPACING)
    val distance = min(offsetFromWave, WAVE_SPACING - offsetFromWave)
    if (distance >= wave.bandHalfWidth) return 0f
    val normalized = distance / wave.bandHalfWidth
    return ((1.0 + cos(normalized * PI)) / 2.0).toFloat()
}

internal fun isDotInsideCircle(
    cx: Float,
    cy: Float,
    dotRadius: Float,
    bounds: CircleBounds,
): Boolean {
    val rx = bounds.width / 2f - dotRadius - bounds.edgeMargin
    val ry = bounds.height / 2f - dotRadius - bounds.edgeMargin
    if (rx <= 0f || ry <= 0f) return false
    val dx = (cx - bounds.width / 2f) / rx
    val dy = (cy - bounds.height / 2f) / ry
    return dx * dx + dy * dy <= 1f
}
