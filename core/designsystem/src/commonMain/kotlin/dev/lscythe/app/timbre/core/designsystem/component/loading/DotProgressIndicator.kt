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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.math.floor
import kotlin.math.roundToInt

private const val SWEEP_DURATION_MS = 1600
private const val TAIL_LENGTH = 7
private const val UNLIT_DOT_ALPHA = 0.28f
private val DotRadius = 2.6.dp
private val DotPitch = 10.dp
private val IndicatorHeight = 8.dp

@Composable
fun DotProgressIndicator(
    modifier: Modifier = Modifier,
    litColor: Color = MaterialTheme.colorScheme.onSurface,
    unlitColor: Color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = UNLIT_DOT_ALPHA),
) {
    val sweep by
        rememberInfiniteTransition(label = "dot_progress_sweep")
            .animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec =
                    infiniteRepeatable(
                        animation = tween(SWEEP_DURATION_MS, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart,
                    ),
                label = "dot_progress_head",
            )
    Canvas(
        modifier =
            modifier.fillMaxWidth().height(IndicatorHeight).semantics {
                progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
            },
    ) {
        val radiusPx = DotRadius.toPx()
        val dotCount = dotCountForWidth(widthPx = size.width, pitchPx = DotPitch.toPx())
        val gridWidth = size.width / dotCount
        val head = sweep * dotCount
        for (index in 0 until dotCount) {
            val intensity = dotIntensity(index, dotCount, head, TAIL_LENGTH)
            drawCircle(
                color = lerp(unlitColor, litColor, intensity),
                radius = radiusPx,
                center = Offset(x = gridWidth * (index + 0.5f), y = size.height / 2f),
            )
        }
    }
}

internal fun dotCountForWidth(widthPx: Float, pitchPx: Float): Int =
    floor(widthPx / pitchPx).roundToInt().coerceAtLeast(1)

internal fun dotIntensity(index: Int, dotCount: Int, head: Float, tailLength: Int): Float {
    val behindHead = ((head - index) % dotCount + dotCount) % dotCount
    return if (behindHead >= tailLength) 0f else 1f - behindHead / tailLength
}
