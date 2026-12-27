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

import dev.lscythe.app.timbre.domain.radio.RadioCity
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val RADIANS_PER_DEGREE = PI / 180.0

internal fun List<RadioCity>.nearestTo(latitude: Double, longitude: Double): RadioCity? =
    maxByOrNull { city ->
        cosineOfAngleBetween(latitude, longitude, city.latitude, city.longitude)
    }

private fun cosineOfAngleBetween(
    fromLatitude: Double,
    fromLongitude: Double,
    toLatitude: Double,
    toLongitude: Double,
): Double {
    val from = fromLatitude.toRadians()
    val to = toLatitude.toRadians()
    val turn = (toLongitude - fromLongitude).toRadians()
    return sin(from) * sin(to) + cos(from) * cos(to) * cos(turn)
}

private fun Double.toRadians(): Double = this * RADIANS_PER_DEGREE
