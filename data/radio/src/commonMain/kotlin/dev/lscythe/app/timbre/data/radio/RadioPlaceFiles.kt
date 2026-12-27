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

package dev.lscythe.app.timbre.data.radio

import dev.lscythe.app.timbre.domain.radio.RadioCity

class RadioPlaceFiles(
    val places: suspend () -> String,
    val vaguePoints: suspend () -> String,
)

internal data class GeoPoint(val latitude: Double, val longitude: Double)

internal fun parsePlaces(tsv: String): List<RadioCity> =
    tsv.lineSequence()
        .filter(String::isNotEmpty)
        .map { line ->
            val columns = line.split('\t').iterator()
            RadioCity(
                id = columns.next(),
                name = columns.next(),
                country = columns.next(),
                countryCode = columns.next(),
                latitude = columns.next().toDouble(),
                longitude = columns.next().toDouble(),
                timeZoneId = columns.next(),
            )
        }
        .toList()

internal fun parseVaguePoints(tsv: String): Set<GeoPoint> =
    tsv.lineSequence()
        .filter(String::isNotEmpty)
        .map { line ->
            GeoPoint(
                latitude = line.substringBefore('\t').toDouble(),
                longitude = line.substringAfter('\t').toDouble(),
            )
        }
        .toSet()
