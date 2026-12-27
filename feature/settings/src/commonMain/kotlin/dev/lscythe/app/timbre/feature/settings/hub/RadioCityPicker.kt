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

private val PlainLetters: Map<Char, String> =
    mapOf(
            "a" to "àáâãäåāăą",
            "c" to "çćč",
            "d" to "đ",
            "e" to "èéêëēėę",
            "g" to "ğģ",
            "h" to "ħḩ",
            "i" to "ìíîïīı",
            "k" to "ķ",
            "l" to "ł",
            "n" to "ñń",
            "o" to "òóôõöøō",
            "s" to "śşšș",
            "ss" to "ß",
            "t" to "ţťț",
            "u" to "ùúûüūŭ",
            "z" to "źżž",
            " " to "-/(",
            "" to "'‘’\u0307",
        )
        .flatMap { (plain, letters) -> letters.map { letter -> letter to plain } }
        .toMap()

private fun String.searchKey(): String = buildString {
    this@searchKey.lowercase().forEach { letter -> append(PlainLetters[letter] ?: letter) }
}

internal fun List<RadioCity>.inPickerOrder(): List<RadioCity> {
    val sortKeys = associateWith { city ->
        "${city.country.searchKey()}\n${city.name.searchKey()}"
    }
    return sortedBy(sortKeys::getValue)
}

internal fun List<RadioCity>.withHomeFirst(home: RadioCity?): List<RadioCity> =
    if (home == null) this else listOf(home) + filterNot { city -> city.id == home.id }

internal fun List<RadioCity>.matchingSearch(query: String): List<RadioCity> {
    val wanted = query.trim().searchKey()
    return if (wanted.isBlank()) {
        this
    } else {
        filter { city ->
            " ${city.name.searchKey()}".contains(" $wanted") ||
                " ${city.country.searchKey()}".contains(" $wanted")
        }
    }
}
