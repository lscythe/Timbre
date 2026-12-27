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

import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.sinh

private const val MASK_COLUMNS = 7200
private const val MASK_ROWS = 3600
private const val MASK_CELLS_PER_DEGREE = 20
private const val HIGHEST_BIT = 0x80
private const val DOTS_PER_TILE_SIDE = 64
private const val MAX_LATITUDE = 90.0
private const val HALF_TURN = 180.0
private const val FULL_TURN = 360.0

internal data class LandDot(val latitude: Double, val longitude: Double)

internal class LandDotTile(val settled: List<LandDot>, val growing: List<LandDot>)

internal class LandMask(private val bits: ByteArray) {
    fun isLand(latitude: Double, longitude: Double): Boolean {
        val row = ((MAX_LATITUDE - latitude) * MASK_CELLS_PER_DEGREE).toInt()
        val column = ((longitude + HALF_TURN) * MASK_CELLS_PER_DEGREE).toInt()
        val index =
            row.coerceIn(0, MASK_ROWS - 1) * MASK_COLUMNS + column.coerceIn(0, MASK_COLUMNS - 1)
        return bits[index / Byte.SIZE_BITS].toInt() and (HIGHEST_BIT shr index % Byte.SIZE_BITS) !=
            0
    }

    fun dotsIn(zoom: Int, x: Long, y: Long): LandDotTile {
        val dotsAcrossWorld = DOTS_PER_TILE_SIDE.toDouble() * (1L shl zoom)
        val settled = mutableListOf<LandDot>()
        val growing = mutableListOf<LandDot>()
        for (row in 0 until DOTS_PER_TILE_SIDE) {
            val latitude = mercatorLatitude((y * DOTS_PER_TILE_SIDE + row) / dotsAcrossWorld)
            for (column in 0 until DOTS_PER_TILE_SIDE) {
                val longitude =
                    (x * DOTS_PER_TILE_SIDE + column) / dotsAcrossWorld * FULL_TURN - HALF_TURN
                if (isLand(latitude, longitude)) {
                    val isInPreviousZoom = row % 2 == 0 && column % 2 == 0
                    (if (isInPreviousZoom) settled else growing) += LandDot(latitude, longitude)
                }
            }
        }
        return LandDotTile(settled = settled, growing = growing)
    }
}

private fun mercatorLatitude(worldY: Double): Double =
    atan(sinh(PI * (1 - 2 * worldY))) * HALF_TURN / PI
