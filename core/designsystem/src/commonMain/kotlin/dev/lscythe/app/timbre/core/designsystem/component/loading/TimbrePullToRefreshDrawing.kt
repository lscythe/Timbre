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
private const val DOT_RADIUS_FRACTION = 0.046f
private const val LEAD_DOT_RADIUS_FRACTION = 0.06f
private const val CENTER_DOT_RADIUS_FRACTION = 0.1f
private const val RING_RADIUS_FRACTION = 0.25f
private const val FULL_TURN_RADIANS = 2.0 * PI
private const val TWELVE_OCLOCK_RADIANS = -PI / 2.0

internal data class PullPalette(
    val lit: Color,
    val unlit: Color,
    val accent: Color,
)

internal data class PullRing(
    val litCount: Int,
    val turn: Float,
    val fold: Float,
    val armed: Float,
    val isLeadAccent: Boolean,
)

internal fun DrawScope.drawPullRing(ring: PullRing, palette: PullPalette) {
    val openness = pullRingDotOffsetFactor(ring.fold)
    val ringRadius = size.minDimension * RING_RADIUS_FRACTION * openness
    for (index in 0 until PULL_DOT_COUNT) {
        val isLead = index == 0
        val radiusFraction = if (isLead) LEAD_DOT_RADIUS_FRACTION else DOT_RADIUS_FRACTION
        drawCircle(
            color =
                when {
                    isLead && ring.isLeadAccent -> palette.accent
                    isLead || index < ring.litCount -> palette.lit
                    else -> palette.unlit
                },
            radius = size.minDimension * radiusFraction * openness,
            center = pullDotCenter(index, ringRadius, center, ring.turn * FULL_TURN_RADIANS),
        )
    }
    if (ring.armed > 0f) {
        drawCircle(
            color = palette.accent,
            radius = size.minDimension * CENTER_DOT_RADIUS_FRACTION * ring.armed,
            center = center,
        )
    }
}

private fun pullDotCenter(
    index: Int,
    ringRadius: Float,
    center: Offset,
    rotationRadians: Double,
): Offset {
    val angle = TWELVE_OCLOCK_RADIANS + rotationRadians + index * FULL_TURN_RADIANS / PULL_DOT_COUNT
    return Offset(
        x = center.x + cos(angle).toFloat() * ringRadius,
        y = center.y + sin(angle).toFloat() * ringRadius,
    )
}
