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

package dev.lscythe.app.timbre.source.radio

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class RadioBrowserStationDto(
    @SerialName("stationuuid") val stationUuid: String = "",
    @SerialName("name") val name: String = "",
    @SerialName("url_resolved") val urlResolved: String = "",
    @SerialName("url") val url: String = "",
    @SerialName("favicon") val favicon: String = "",
    @SerialName("tags") val tags: String = "",
    @SerialName("country") val country: String = "",
    @SerialName("countrycode") val countryCode: String = "",
    @SerialName("state") val state: String = "",
    @SerialName("codec") val codec: String = "",
    @SerialName("bitrate") val bitrate: Int = 0,
    @SerialName("votes") val votes: Int = 0,
    @SerialName("lastcheckok") val lastCheckOk: Int = 0,
    @SerialName("homepage") val homepage: String = "",
    @SerialName("hls") val hls: Int = 0,
    @SerialName("geo_lat") val latitude: Double? = null,
    @SerialName("geo_long") val longitude: Double? = null,
) {
    val isPlayable: Boolean
        get() = stationUuid.isNotBlank() && hls == 0 && bestStreamUrl().isNotEmpty()

    fun bestStreamUrl(): String =
        listOf(urlResolved, url).map(String::trim).firstOrNull(String::isHttps).orEmpty()

    fun artworkUrl(): String? = favicon.trim().takeIf(String::isHttps)

    fun homepageUrl(): String? =
        homepage.trim().takeIf { page -> page.isHttps() || page.startsWith("http://", true) }
}

private fun String.isHttps(): Boolean = startsWith("https://", ignoreCase = true)
