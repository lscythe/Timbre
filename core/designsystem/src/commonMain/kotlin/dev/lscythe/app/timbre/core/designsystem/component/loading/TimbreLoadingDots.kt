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
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin

private const val DOT_COUNT = 3
private const val CYCLE_MS = 900
private const val MIN_ALPHA = 0.45f
private const val ALPHA_SPAN = 0.55f
private const val MIN_SCALE = 0.85f
private const val SCALE_SPAN = 0.2f
private const val FULL_TURN_RADIANS = 2.0 * PI

private val DotsWidth = 24.dp
private val DotsHeight = 14.dp
private val DotRadius = 2.5.dp
private val DotSpacing = 7.dp
private val BounceAmplitude = 2.5.dp

@Composable
fun TimbreLoadingDots(
    modifier: Modifier = Modifier,
    color: Color = LocalContentColor.current,
) {
    val phase by
        rememberInfiniteTransition(label = "timbre_loading_dots")
            .animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec =
                    infiniteRepeatable(
                        animation = tween(CYCLE_MS, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart,
                    ),
                label = "timbre_loading_dots_phase",
            )
    Canvas(
        modifier =
            modifier.size(width = DotsWidth, height = DotsHeight).semantics {
                progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
            },
    ) {
        val baseRadius = DotRadius.toPx()
        val spacing = DotSpacing.toPx()
        val amplitude = BounceAmplitude.toPx()
        val startX = (size.width - spacing * (DOT_COUNT - 1)) / 2f
        val baseY = size.height / 2f
        for (index in 0 until DOT_COUNT) {
            val offsetPhase = (phase - index.toFloat() / DOT_COUNT) * FULL_TURN_RADIANS
            val wave = ((sin(offsetPhase) + 1.0) / 2.0).toFloat()
            drawCircle(
                color = color.copy(alpha = MIN_ALPHA + ALPHA_SPAN * wave),
                radius = baseRadius * (MIN_SCALE + SCALE_SPAN * wave),
                center = Offset(x = startX + index * spacing, y = baseY - amplitude * wave),
            )
        }
    }
}
