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

import arrow.core.Either
import arrow.core.left
import dev.lscythe.app.timbre.core.network.TimbreNetworkJson
import dev.lscythe.app.timbre.extension.api.ExtensionError
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import kotlinx.serialization.json.Json

private const val SEARCH_PATH = "/json/stations/search"
private const val BY_ID_PATH = "/json/stations/byuuid"
private const val CITY_RADIUS_METERS = 40_000

class RadioBrowserApiClient(
    private val httpClient: HttpClient,
    private val mirrors: List<String> = RadioBrowserConfig.MIRROR_BASE_URLS,
    private val json: Json = TimbreNetworkJson,
) {
    suspend fun searchNear(
        latitude: Double,
        longitude: Double,
        limit: Int,
    ): Either<ExtensionError, List<RadioBrowserStationDto>> =
        search(
            limit,
            "geo_lat" to latitude.toString(),
            "geo_long" to longitude.toString(),
            "geo_distance" to CITY_RADIUS_METERS.toString(),
        )

    suspend fun searchByState(
        countryCode: String,
        state: String,
        limit: Int,
    ): Either<ExtensionError, List<RadioBrowserStationDto>> =
        search(limit, "countrycode" to countryCode.uppercase(), "state" to state)

    suspend fun searchByTag(
        tag: String,
        limit: Int,
    ): Either<ExtensionError, List<RadioBrowserStationDto>> =
        search(limit, "tag" to tag.lowercase())

    suspend fun searchByName(
        query: String,
        limit: Int,
    ): Either<ExtensionError, List<RadioBrowserStationDto>> = search(limit, "name" to query.trim())

    suspend fun stationsByIds(
        stationIds: Collection<String>,
    ): Either<ExtensionError, List<RadioBrowserStationDto>> =
        queryStations(BY_ID_PATH, mapOf("uuids" to stationIds.joinToString(",")))

    private suspend fun search(
        limit: Int,
        vararg filters: Pair<String, String>,
    ): Either<ExtensionError, List<RadioBrowserStationDto>> =
        queryStations(
            SEARCH_PATH,
            mapOf(
                *filters,
                "limit" to limit.toString(),
                "is_https" to "true",
                "hidebroken" to "true",
                "order" to "votes",
                "reverse" to "true",
            ),
        )

    private suspend fun queryStations(
        path: String,
        params: Map<String, String>,
    ): Either<ExtensionError, List<RadioBrowserStationDto>> {
        var lastError: ExtensionError =
            ExtensionError.Network("No Radio Browser mirrors configured")
        for (baseUrl in mirrors) {
            val attempt =
                Either.catch {
                        val response =
                            httpClient.get("${baseUrl.trimEnd('/')}$path") {
                                header(HttpHeaders.UserAgent, RadioBrowserConfig.USER_AGENT)
                                params.forEach { (key, value) -> parameter(key, value) }
                            }
                        val body = response.bodyAsText()
                        json.decodeFromString<List<RadioBrowserStationDto>>(body)
                    }
                    .mapLeft { error ->
                        ExtensionError.Network(
                            message = error.message ?: "Failed to query Radio Browser",
                            cause = error,
                        )
                    }
            when (attempt) {
                is Either.Right -> {
                    return attempt
                }
                is Either.Left -> {
                    lastError = attempt.value
                }
            }
        }
        return lastError.left()
    }
}
