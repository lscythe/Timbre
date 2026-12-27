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
import dev.lscythe.app.timbre.domain.radio.RadioStation
import dev.lscythe.app.timbre.source.radio.RadioBrowserStationDto

private const val MAX_GENRES = 2
private const val MAX_INITIALS = 2
private const val FM_BAND_START_MHZ = 87.5
private const val FM_BAND_END_MHZ = 108.0
private val DECIMAL_NUMBER = Regex("""(?<!\d)\d{2,3}[.,]\d{1,2}(?!\d)""")

internal fun RadioBrowserStationDto.toRadioStation(city: RadioCity? = null): RadioStation {
    val countryName = city?.country ?: country.trim()
    val region = state.trim()
    val cityName = city?.name ?: region.ifEmpty { countryName }
    val stationName =
        name.trimStart { char -> !char.isLetterOrDigit() }.trimEnd().ifEmpty { cityName }
    val knownBitrate = bitrate.takeIf { rate -> rate > 0 }
    return RadioStation(
        id = stationUuid,
        name = stationName,
        streamUrl = bestStreamUrl(),
        cityName = cityName,
        country = countryName,
        genre = extractGenre(tags),
        frequencyMhz = extractFmFrequency(stationName),
        subtitle =
            listOfNotNull(region.ifEmpty { cityName }, knownBitrate?.let { rate -> "$rate kbps" })
                .filter(String::isNotEmpty)
                .joinToString(" · "),
        monogram = buildMonogram(stationName),
        codec = codec.trim().uppercase(),
        bitrateKbps = knownBitrate,
        artworkUrl = artworkUrl(),
        homepageUrl = homepageUrl(),
        timeZoneId = city?.timeZoneId,
    )
}

internal fun extractFmFrequency(stationName: String): Double? =
    DECIMAL_NUMBER.findAll(stationName)
        .mapNotNull { match -> match.value.replace(',', '.').toDoubleOrNull() }
        .firstOrNull { number -> number in FM_BAND_START_MHZ..FM_BAND_END_MHZ }

private fun extractGenre(rawTags: String): String =
    rawTags
        .splitToSequence(',')
        .map(String::trim)
        .filter(String::isNotEmpty)
        .take(MAX_GENRES)
        .joinToString(" & ", transform = String::uppercase)
        .ifEmpty { "LIVE RADIO" }

private fun buildMonogram(name: String): String {
    val words = name.split(' ', '-', '_').filter { word -> word.any(Char::isLetterOrDigit) }
    val initials =
        if (words.size >= MAX_INITIALS) {
            words.take(MAX_INITIALS).joinToString("") { word ->
                word.first(Char::isLetterOrDigit).toString()
            }
        } else {
            name.filter(Char::isLetterOrDigit).take(MAX_INITIALS)
        }
    return initials.uppercase().ifEmpty { "FM" }
}
