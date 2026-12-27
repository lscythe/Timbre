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
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe

class NearestCityTest :
    FunSpec({
        test("picks the city closest to the point") {
            val cities = listOf(city("lisbon", 38.72, -9.14), city("madrid", 40.42, -3.70))

            cities.nearestTo(latitude = 40.0, longitude = -4.5)?.id shouldBe "madrid"
        }

        test("measures across the date line") {
            val cities = listOf(city("suva", -18.14, 178.44), city("tahiti", -17.53, -149.57))

            cities.nearestTo(latitude = -18.0, longitude = -178.0)?.id shouldBe "suva"
        }

        test("accounts for longitudes narrowing near the poles") {
            val cities = listOf(city("longyearbyen", 78.22, 15.65), city("tromso", 69.65, 18.96))

            cities.nearestTo(latitude = 78.0, longitude = 45.0)?.id shouldBe "longyearbyen"
        }

        test("finds nothing without cities") {
            emptyList<RadioCity>().nearestTo(latitude = 0.0, longitude = 0.0).shouldBeNull()
        }
    })

private fun city(id: String, latitude: Double, longitude: Double) =
    RadioCity(
        id = id,
        name = id,
        country = "",
        countryCode = "",
        latitude = latitude,
        longitude = longitude,
        timeZoneId = "UTC",
    )
