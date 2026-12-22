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

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal const val PULL_DOT_COUNT = 8
private const val DOT_RADIUS_FRACTION = 0.058f
private const val CENTER_DOT_RADIUS_FRACTION = 0.088f
private const val RING_RADIUS_FRACTION = 0.25f
private const val FULL_TURN_RADIANS = 2.0 * PI
private const val TWELVE_OCLOCK_RADIANS = -PI / 2.0

internal data class PullPalette(
    val lit: Color,
    val unlit: Color,
    val accent: Color,
)

internal fun DrawScope.drawPullDots(litCount: Int, palette: PullPalette) {
    val radius = size.minDimension * DOT_RADIUS_FRACTION
    val ringRadius = size.minDimension * RING_RADIUS_FRACTION
    val center = Offset(size.width / 2f, size.height / 2f)
    for (index in 0 until PULL_DOT_COUNT) {
        val color = if (index < litCount) palette.lit else palette.unlit
        drawCircle(
            color = color,
            radius = radius,
            center = pullDotCenter(index, ringRadius, center),
        )
    }
}

internal fun DrawScope.drawReleaseDots(palette: PullPalette) {
    val radius = size.minDimension * DOT_RADIUS_FRACTION
    val ringRadius = size.minDimension * RING_RADIUS_FRACTION
    val center = Offset(size.width / 2f, size.height / 2f)
    for (index in 0 until PULL_DOT_COUNT) {
        drawCircle(
            color = palette.lit,
            radius = radius,
            center = pullDotCenter(index, ringRadius, center),
        )
    }
    drawCircle(
        color = palette.accent,
        radius = size.minDimension * CENTER_DOT_RADIUS_FRACTION,
        center = center,
    )
}

internal fun DrawScope.drawRefreshingDots(spinProgress: Float, palette: PullPalette) {
    val radius = size.minDimension * DOT_RADIUS_FRACTION
    val ringRadius = size.minDimension * RING_RADIUS_FRACTION
    val center = Offset(size.width / 2f, size.height / 2f)
    val rotationRadians = spinProgress * FULL_TURN_RADIANS
    for (index in 0 until PULL_DOT_COUNT) {
        val color = if (index == 0) palette.accent else palette.lit
        drawCircle(
            color = color,
            radius = radius,
            center = pullDotCenter(index, ringRadius, center, rotationRadians),
        )
    }
}

internal fun DrawScope.drawDoneDots(foldProgress: Float, palette: PullPalette) {
    val radius = size.minDimension * DOT_RADIUS_FRACTION
    val ringRadius =
        size.minDimension * RING_RADIUS_FRACTION * pullRingDotOffsetFactor(foldProgress)
    val center = Offset(size.width / 2f, size.height / 2f)
    for (index in 0 until PULL_DOT_COUNT) {
        drawCircle(
            color = palette.lit,
            radius = radius,
            center = pullDotCenter(index, ringRadius, center),
        )
    }
}

private fun pullDotCenter(
    index: Int,
    ringRadius: Float,
    center: Offset,
    rotationRadians: Double = 0.0,
): Offset {
    val angle = TWELVE_OCLOCK_RADIANS + rotationRadians + index * FULL_TURN_RADIANS / PULL_DOT_COUNT
    return Offset(
        x = center.x + cos(angle).toFloat() * ringRadius,
        y = center.y + sin(angle).toFloat() * ringRadius,
    )
}
