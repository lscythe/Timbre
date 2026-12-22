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

package dev.lscythe.app.timbre.core.designsystem.navigation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.VectorPainter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import dev.lscythe.app.timbre.core.designsystem.component.snapToPixelGrid
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.sin

private const val PRE_WAVE_DIM_ALPHA = 0.24f
private const val WAVE_BAND_WIDTH = 0.36f
private const val WAVE_EDGE_SOFTNESS = 0.08f
private const val EXIT_EDGE_SOFTNESS = 0.16f
private const val ENTER_WAVE_DURATION_MS = 580
private const val EXIT_WAVE_DURATION_MS = 420
private const val ENTER_SCALE_PULSE = 0.08f

internal enum class NavIconWavePhase {
    SETTLED_INACTIVE,
    SETTLED_ACTIVE,
    ENTERING,
    EXITING,
}

@Immutable
internal data class NavIconWaveColors(
    val active: Color,
    val inactive: Color,
    val waveAccent: Color,
)

@Immutable
private data class NavIconWaveState(
    val phase: NavIconWavePhase,
    val progress: Float,
)

/**
 * Evaluates the radial wave color at normalized radius [radiusFraction] (`0f..1f`) for [phase] and
 * [progress] (`0f..1f`).
 */
internal fun evaluateNavIconWaveColor(
    radiusFraction: Float,
    phase: NavIconWavePhase,
    progress: Float,
    colors: NavIconWaveColors,
): Color {
    val r = radiusFraction.coerceIn(0f, 1f)
    val p = progress.coerceIn(0f, 1f)
    return when (phase) {
        NavIconWavePhase.SETTLED_ACTIVE -> colors.active
        NavIconWavePhase.SETTLED_INACTIVE -> colors.inactive
        NavIconWavePhase.ENTERING -> evaluateEnteringColor(r, p, colors)
        NavIconWavePhase.EXITING -> evaluateExitingColor(r, p, colors)
    }
}

/**
 * Builds strictly ordered radial gradient stops (`0f..1f`) for [phase] and [progress] (`0f..1f`).
 */
internal fun buildNavIconWaveStops(
    phase: NavIconWavePhase,
    progress: Float,
    colors: NavIconWaveColors,
): Array<Pair<Float, Color>> {
    val p = progress.coerceIn(0f, 1f)
    val positions =
        when (phase) {
            NavIconWavePhase.SETTLED_ACTIVE,
            NavIconWavePhase.SETTLED_INACTIVE -> listOf(0f, 1f)
            NavIconWavePhase.ENTERING -> enteringStopPositions(p)
            NavIconWavePhase.EXITING -> exitingStopPositions(p)
        }
    return positions
        .map { radius -> radius to evaluateNavIconWaveColor(radius, phase, p, colors) }
        .toTypedArray()
}

private fun enteringStopPositions(progress: Float): List<Float> {
    val totalSweep = 1f + WAVE_BAND_WIDTH + WAVE_EDGE_SOFTNESS
    val front = progress * totalSweep
    val back = front - WAVE_BAND_WIDTH
    return normalizeStopPositions(
        0f,
        back - WAVE_EDGE_SOFTNESS,
        back,
        front,
        front + WAVE_EDGE_SOFTNESS,
        1f,
    )
}

private fun exitingStopPositions(progress: Float): List<Float> {
    val totalCollapse = 1f + EXIT_EDGE_SOFTNESS
    val outer = totalCollapse * (1f - progress)
    return normalizeStopPositions(0f, outer - EXIT_EDGE_SOFTNESS, outer, 1f)
}

private fun normalizeStopPositions(vararg values: Float): List<Float> =
    values.asSequence().map { it.coerceIn(0f, 1f) }.distinct().sorted().toList()

private fun evaluateEnteringColor(
    radius: Float,
    progress: Float,
    colors: NavIconWaveColors,
): Color {
    val waiting = colors.inactive.copy(alpha = colors.inactive.alpha * PRE_WAVE_DIM_ALPHA)
    val totalSweep = 1f + WAVE_BAND_WIDTH + WAVE_EDGE_SOFTNESS
    val front = progress * totalSweep
    val back = front - WAVE_BAND_WIDTH
    return when {
        radius >= front + WAVE_EDGE_SOFTNESS -> {
            waiting
        }
        radius > front -> {
            val t = 1f - ((radius - front) / WAVE_EDGE_SOFTNESS).coerceIn(0f, 1f)
            lerp(waiting, colors.waveAccent, t)
        }
        radius >= back -> {
            colors.waveAccent
        }
        radius > back - WAVE_EDGE_SOFTNESS -> {
            val t = ((radius - (back - WAVE_EDGE_SOFTNESS)) / WAVE_EDGE_SOFTNESS).coerceIn(0f, 1f)
            lerp(colors.active, colors.waveAccent, t)
        }
        else -> {
            colors.active
        }
    }
}

private fun evaluateExitingColor(
    radius: Float,
    progress: Float,
    colors: NavIconWaveColors,
): Color {
    val totalCollapse = 1f + EXIT_EDGE_SOFTNESS
    val outer = totalCollapse * (1f - progress)
    val inner = outer - EXIT_EDGE_SOFTNESS
    val t = ((radius - inner) / EXIT_EDGE_SOFTNESS).coerceIn(0f, 1f)
    return lerp(colors.active, colors.inactive, t)
}

private fun settledPhaseFor(isSelected: Boolean): NavIconWavePhase =
    if (isSelected) NavIconWavePhase.SETTLED_ACTIVE else NavIconWavePhase.SETTLED_INACTIVE

private fun waveAnimationSpec(isEntering: Boolean) =
    tween<Float>(
        durationMillis = if (isEntering) ENTER_WAVE_DURATION_MS else EXIT_WAVE_DURATION_MS,
        easing = if (isEntering) LinearEasing else FastOutSlowInEasing,
    )

@Composable
private fun rememberNavIconWaveState(isSelected: Boolean): NavIconWaveState {
    var isPreviousSelected by remember { mutableStateOf(isSelected) }
    var phase by remember { mutableStateOf(settledPhaseFor(isSelected)) }
    val progress = remember { Animatable(1f) }

    LaunchedEffect(isSelected) {
        if (isSelected == isPreviousSelected) return@LaunchedEffect
        isPreviousSelected = isSelected
        phase = if (isSelected) NavIconWavePhase.ENTERING else NavIconWavePhase.EXITING
        progress.snapTo(0f)
        progress.animateTo(targetValue = 1f, animationSpec = waveAnimationSpec(isSelected))
        phase = settledPhaseFor(isSelected)
    }

    return NavIconWaveState(phase = phase, progress = progress.value)
}

@Composable
internal fun RadialWaveNavIcon(
    imageVector: ImageVector,
    isSelected: Boolean,
    colors: NavIconWaveColors,
    contentDescription: String?,
    modifier: Modifier = Modifier,
) {
    val painter = rememberVectorPainter(imageVector)
    val waveState = rememberNavIconWaveState(isSelected = isSelected)
    val isAnimating =
        waveState.phase == NavIconWavePhase.ENTERING || waveState.phase == NavIconWavePhase.EXITING
    val scale =
        if (waveState.phase == NavIconWavePhase.ENTERING) {
            1f + sin(waveState.progress * PI).toFloat() * ENTER_SCALE_PULSE
        } else {
            1f
        }
    val semanticsModifier =
        if (contentDescription != null) {
            modifier.semantics { this.contentDescription = contentDescription }
        } else {
            modifier
        }

    Canvas(
        modifier =
            semanticsModifier.snapToPixelGrid(imageVector).graphicsLayer {
                scaleX = scale
                scaleY = scale
                if (isAnimating) {
                    compositingStrategy = CompositingStrategy.Offscreen
                }
            },
    ) {
        drawRadialWaveIcon(
            painter = painter,
            waveState = waveState,
            isSelected = isSelected,
            isAnimating = isAnimating,
            colors = colors,
        )
    }
}

private fun DrawScope.drawRadialWaveIcon(
    painter: VectorPainter,
    waveState: NavIconWaveState,
    isSelected: Boolean,
    isAnimating: Boolean,
    colors: NavIconWaveColors,
) {
    if (!isAnimating) {
        val settledColor = if (isSelected) colors.active else colors.inactive
        with(painter) { draw(size = size, colorFilter = ColorFilter.tint(settledColor)) }
        return
    }
    val radius = hypot(size.width / 2f, size.height / 2f)
    if (radius <= 0f) return
    val stops = buildNavIconWaveStops(waveState.phase, waveState.progress, colors)
    with(painter) { draw(size = size, colorFilter = ColorFilter.tint(Color.White)) }
    drawRect(
        brush = Brush.radialGradient(colorStops = stops, center = center, radius = radius),
        blendMode = BlendMode.SrcIn,
    )
}
