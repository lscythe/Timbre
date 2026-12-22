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

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.dp
import dev.lscythe.app.timbre.core.designsystem.component.loading.revealApertureRadius
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToInt

private const val DEFAULT_APERTURE_REVEAL_MS = 420
private const val TARGET_CELL_SIZE_DP = 24f
private const val MIN_APERTURE_DOTS = 4
private const val MAX_APERTURE_DOTS = 8

@Composable
fun DotMatrixApertureReveal(
    isRevealed: Boolean,
    base: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    durationMillis: Int = DEFAULT_APERTURE_REVEAL_MS,
    overlay: @Composable () -> Unit,
) {
    val progress by
        animateFloatAsState(
            targetValue = if (isRevealed) 1f else 0f,
            animationSpec = tween(durationMillis = durationMillis, easing = FastOutSlowInEasing),
            label = "dot_matrix_aperture_reveal",
        )
    val aperturePath = remember { Path() }

    Box(modifier = modifier, propagateMinConstraints = true) {
        base()
        if (progress > 0f) {
            Box(
                modifier =
                    Modifier.matchParentSize().drawWithContent {
                        drawApertureOverlay(aperturePath = aperturePath, progress = progress)
                    },
                propagateMinConstraints = true,
            ) {
                overlay()
            }
        }
    }
}

private fun ContentDrawScope.drawApertureOverlay(aperturePath: Path, progress: Float) {
    if (progress >= 1f) {
        drawContent()
        return
    }
    val minSide = min(size.width, size.height)
    if (minSide <= 0f) return
    val gridCount =
        floor(minSide / TARGET_CELL_SIZE_DP.dp.toPx())
            .roundToInt()
            .coerceIn(MIN_APERTURE_DOTS, MAX_APERTURE_DOTS)
    val cellStepX = size.width / gridCount
    val cellStepY = size.height / gridCount
    val maxStep = maxOf(cellStepX, cellStepY)
    val radius = revealApertureRadius(maxStep, progress)
    if (radius <= 0f) return

    aperturePath.reset()
    for (row in 0 until gridCount) {
        val cy = (row + 0.5f) * cellStepY
        for (col in 0 until gridCount) {
            val cx = (col + 0.5f) * cellStepX
            aperturePath.addOval(
                Rect(
                    left = cx - radius,
                    top = cy - radius,
                    right = cx + radius,
                    bottom = cy + radius,
                ),
            )
        }
    }
    clipPath(aperturePath) { this@drawApertureOverlay.drawContent() }
}
