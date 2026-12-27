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

package dev.lscythe.app.timbre.feature.settings.hub

import dev.lscythe.app.timbre.domain.radio.RadioCity
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly

private fun city(name: String, country: String) =
    RadioCity(
        id = name,
        name = name,
        country = country,
        countryCode = "",
        latitude = 0.0,
        longitude = 0.0,
        timeZoneId = "UTC",
    )

private val Medan = city("Medan", "Indonesia")
private val Bandung = city("Bandung", "Indonesia")
private val SaoPaulo = city("São Paulo", "Brazil")
private val Cities = listOf(Medan, SaoPaulo, Bandung)

class RadioCityPickerTest :
    FunSpec({
        test("lists cities by country, then by name") {
            Cities.inPickerOrder() shouldContainExactly listOf(SaoPaulo, Bandung, Medan)
        }

        test("a blank search keeps every city") {
            Cities.matchingSearch("  ") shouldContainExactly Cities
        }

        test("finds cities by the start of a word in the city or country") {
            Cities.matchingSearch("indo") shouldContainExactly listOf(Medan, Bandung)
            Cities.matchingSearch("pau") shouldContainExactly listOf(SaoPaulo)
            Cities.matchingSearch("dan").shouldBeEmpty()
        }

        test("puts the home city first, even when the list doesn't have it") {
            Cities.withHomeFirst(Bandung) shouldContainExactly listOf(Bandung, Medan, SaoPaulo)
            listOf(Medan).withHomeFirst(Bandung) shouldContainExactly listOf(Bandung, Medan)
            Cities.withHomeFirst(null) shouldContainExactly Cities
        }

        test("ignores accents and letter case") {
            Cities.matchingSearch("SAO PAULO") shouldContainExactly listOf(SaoPaulo)
            Cities.matchingSearch("são") shouldContainExactly listOf(SaoPaulo)
        }
    })
