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

package dev.lscythe.app.timbre.feature.radio

import androidx.compose.ui.geometry.Offset
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

internal const val DIAL_SWEEP_DEG = 270f
private const val DIAL_START_DEG = 135f
private const val FULL_TURN_DEG = 360f
private const val GAP_MIDDLE_DEG = (DIAL_SWEEP_DEG + FULL_TURN_DEG) / 2
private const val DEGREES_PER_RADIAN = 180.0 / PI
private const val SLOT_CENTER = 0.5f

internal fun stationTurn(index: Int, count: Int): Float =
    DIAL_SWEEP_DEG * (index + SLOT_CENTER) / count.coerceAtLeast(1)

internal fun stationAtTurn(turn: Float, count: Int): Int =
    (turn / DIAL_SWEEP_DEG * count).toInt().coerceIn(0, (count - 1).coerceAtLeast(0))

internal fun turnTowards(fromCenter: Offset): Float {
    val angle = atan2(fromCenter.y, fromCenter.x) * DEGREES_PER_RADIAN
    val turn = (angle.toFloat() - DIAL_START_DEG).mod(FULL_TURN_DEG)
    return if (turn > GAP_MIDDLE_DEG) 0f else turn.coerceAtMost(DIAL_SWEEP_DEG)
}

internal fun pointAtTurn(turn: Float, radius: Float): Offset {
    val radians = (DIAL_START_DEG + turn) / DEGREES_PER_RADIAN
    return Offset(radius * cos(radians).toFloat(), radius * sin(radians).toFloat())
}
