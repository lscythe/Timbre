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

package dev.lscythe.app.timbre.core.designsystem.component.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sin

private const val REVEAL_EDGE_SOFTNESS = 0.12f
private const val ACCENT_BAND_HALF_WIDTH = 0.1f
private const val ACCENT_PEAK_ALPHA = 0.85f
private const val REVEAL_DURATION_MS = 560
private const val HIDE_DURATION_MS = 420

internal fun radialRevealMaskAlpha(radiusFraction: Float, progress: Float): Float {
    if (progress <= 0f) return 0f
    if (progress >= 1f) return 1f
    val front = progress * (1f + REVEAL_EDGE_SOFTNESS)
    val inner = front - REVEAL_EDGE_SOFTNESS
    val radius = radiusFraction.coerceIn(0f, 1f)
    return when {
        radius <= inner -> 1f
        radius >= front -> 0f
        else -> (front - radius) / REVEAL_EDGE_SOFTNESS
    }
}

internal fun radialRevealAccentAlpha(radiusFraction: Float, progress: Float): Float {
    if (progress <= 0f || progress >= 1f) return 0f
    val distance = abs(radiusFraction.coerceIn(0f, 1f) - accentBandCenter(progress))
    if (distance >= ACCENT_BAND_HALF_WIDTH) return 0f
    val envelope = sin(progress * PI).toFloat()
    return ACCENT_PEAK_ALPHA * (1f - distance / ACCENT_BAND_HALF_WIDTH) * envelope
}

internal fun buildRadialRevealMaskStops(progress: Float): Array<Pair<Float, Color>> {
    val front = progress.coerceIn(0f, 1f) * (1f + REVEAL_EDGE_SOFTNESS)
    return normalizeStops(0f, front - REVEAL_EDGE_SOFTNESS, front, 1f)
        .map { radius ->
            radius to Color.Black.copy(alpha = radialRevealMaskAlpha(radius, progress))
        }
        .toTypedArray()
}

internal fun buildRadialRevealAccentStops(
    progress: Float,
    accentColor: Color,
): Array<Pair<Float, Color>> {
    val center = accentBandCenter(progress.coerceIn(0f, 1f))
    return normalizeStops(
            0f,
            center - ACCENT_BAND_HALF_WIDTH,
            center,
            center + ACCENT_BAND_HALF_WIDTH,
            1f,
        )
        .map { radius ->
            val alpha = accentColor.alpha * radialRevealAccentAlpha(radius, progress)
            radius to accentColor.copy(alpha = alpha)
        }
        .toTypedArray()
}

private fun accentBandCenter(progress: Float): Float =
    progress * (1f + REVEAL_EDGE_SOFTNESS) - REVEAL_EDGE_SOFTNESS / 2f

private fun normalizeStops(vararg values: Float): List<Float> =
    values.asSequence().map { it.coerceIn(0f, 1f) }.distinct().sorted().toList()

@Composable
fun RadialReveal(
    isRevealed: Boolean,
    base: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    revealed: @Composable () -> Unit,
) {
    val progress = remember { Animatable(if (isRevealed) 1f else 0f) }
    LaunchedEffect(isRevealed) {
        progress.animateTo(
            targetValue = if (isRevealed) 1f else 0f,
            animationSpec =
                tween(
                    durationMillis = if (isRevealed) REVEAL_DURATION_MS else HIDE_DURATION_MS,
                    easing = FastOutSlowInEasing,
                ),
        )
    }
    val isBaseVisible by remember { derivedStateOf { progress.value < 1f } }
    val isRevealedVisible by remember { derivedStateOf { progress.value > 0f } }

    Box(
        modifier =
            modifier.drawWithContent {
                drawContent()
                drawRevealAccent(progress.value, accentColor)
            },
        propagateMinConstraints = true,
    ) {
        if (isBaseVisible) {
            base()
        }
        if (isRevealedVisible) {
            Box(
                modifier = Modifier.radialRevealMask { progress.value },
                propagateMinConstraints = true,
            ) {
                revealed()
            }
        }
    }
}

private fun Modifier.radialRevealMask(progress: () -> Float): Modifier = graphicsLayer {
    compositingStrategy =
        if (progress() < 1f) CompositingStrategy.Offscreen else CompositingStrategy.Auto
}
    .drawWithContent {
        drawContent()
        val current = progress()
        val radius = hypot(size.width / 2f, size.height / 2f)
        if (current >= 1f || radius <= 0f) return@drawWithContent
        drawRect(
            brush =
                Brush.radialGradient(
                    colorStops = buildRadialRevealMaskStops(current),
                    center = center,
                    radius = radius,
                ),
            blendMode = BlendMode.DstIn,
        )
    }

private fun DrawScope.drawRevealAccent(progress: Float, accentColor: Color) {
    val radius = hypot(size.width / 2f, size.height / 2f)
    if (progress <= 0f || progress >= 1f || radius <= 0f) return
    drawRect(
        brush =
            Brush.radialGradient(
                colorStops = buildRadialRevealAccentStops(progress, accentColor),
                center = center,
                radius = radius,
            ),
    )
}
