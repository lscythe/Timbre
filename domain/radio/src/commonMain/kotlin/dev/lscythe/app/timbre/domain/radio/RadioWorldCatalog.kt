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

package dev.lscythe.app.timbre.domain.radio

/** Curated world cities available for privacy-first Live Radio home selection and browsing. */
object RadioWorldCatalog {
    val cities: List<RadioCity> =
        listOf(
            RadioCity("lisbon", "Lisbon", "Portugal", "PT", 38.72, -9.14, "Europe/Lisbon"),
            RadioCity("london", "London", "United Kingdom", "GB", 51.51, -0.13, "Europe/London"),
            RadioCity("paris", "Paris", "France", "FR", 48.86, 2.35, "Europe/Paris"),
            RadioCity("berlin", "Berlin", "Germany", "DE", 52.52, 13.41, "Europe/Berlin"),
            RadioCity(
                "amsterdam",
                "Amsterdam",
                "Netherlands",
                "NL",
                52.37,
                4.90,
                "Europe/Amsterdam",
            ),
            RadioCity("stockholm", "Stockholm", "Sweden", "SE", 59.33, 18.07, "Europe/Stockholm"),
            RadioCity(
                "reykjavik",
                "Reykjavik",
                "Iceland",
                "IS",
                64.15,
                -21.94,
                "Atlantic/Reykjavik",
            ),
            RadioCity("prague", "Prague", "Czechia", "CZ", 50.08, 14.44, "Europe/Prague"),
            RadioCity("athens", "Athens", "Greece", "GR", 37.98, 23.73, "Europe/Athens"),
            RadioCity("istanbul", "Istanbul", "Turkey", "TR", 41.01, 28.98, "Europe/Istanbul"),
            RadioCity("cairo", "Cairo", "Egypt", "EG", 30.04, 31.24, "Africa/Cairo"),
            RadioCity("lagos", "Lagos", "Nigeria", "NG", 6.52, 3.38, "Africa/Lagos"),
            RadioCity(
                "cape_town",
                "Cape Town",
                "South Africa",
                "ZA",
                -33.92,
                18.42,
                "Africa/Johannesburg",
            ),
            RadioCity(
                "new_york",
                "New York",
                "United States",
                "US",
                40.71,
                -74.01,
                "America/New_York",
            ),
            RadioCity(
                "los_angeles",
                "Los Angeles",
                "United States",
                "US",
                34.05,
                -118.24,
                "America/Los_Angeles",
            ),
            RadioCity(
                "mexico_city",
                "Mexico City",
                "Mexico",
                "MX",
                19.43,
                -99.13,
                "America/Mexico_City",
            ),
            RadioCity("montreal", "Montreal", "Canada", "CA", 45.50, -73.57, "America/Toronto"),
            RadioCity(
                "sao_paulo",
                "São Paulo",
                "Brazil",
                "BR",
                -23.55,
                -46.63,
                "America/Sao_Paulo",
            ),
            RadioCity(
                "buenos_aires",
                "Buenos Aires",
                "Argentina",
                "AR",
                -34.60,
                -58.38,
                "America/Argentina/Buenos_Aires",
            ),
            RadioCity("tokyo", "Tokyo", "Japan", "JP", 35.68, 139.65, "Asia/Tokyo"),
            RadioCity("osaka", "Osaka", "Japan", "JP", 34.69, 135.50, "Asia/Tokyo"),
            RadioCity("seoul", "Seoul", "South Korea", "KR", 37.57, 126.98, "Asia/Seoul"),
            RadioCity("jakarta", "Jakarta", "Indonesia", "ID", -6.21, 106.85, "Asia/Jakarta"),
            RadioCity("mumbai", "Mumbai", "India", "IN", 19.08, 72.88, "Asia/Kolkata"),
            RadioCity(
                "melbourne",
                "Melbourne",
                "Australia",
                "AU",
                -37.81,
                144.96,
                "Australia/Melbourne",
            ),
        )

    fun findCityById(cityId: String?): RadioCity? = cityId?.let { id ->
        cities.firstOrNull { it.id == id }
    }
}
