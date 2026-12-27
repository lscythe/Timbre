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

import androidx.datastore.core.DataStore
import dev.lscythe.app.timbre.core.common.DefaultAppDispatchers
import dev.lscythe.app.timbre.core.preferences.TimbreSettings
import dev.lscythe.app.timbre.core.preferences.TimbreSettingsRepository
import dev.lscythe.app.timbre.domain.radio.RadioCity
import dev.lscythe.app.timbre.domain.radio.RadioStation
import dev.lscythe.app.timbre.source.radio.RadioBrowserApiClient
import dev.lscythe.app.timbre.source.radio.RadioBrowserMusicSource
import dev.lscythe.app.timbre.source.radio.RadioBrowserStationDto
import io.kotest.assertions.arrow.core.shouldBeLeft
import io.kotest.assertions.arrow.core.shouldBeRight
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandler
import io.ktor.client.engine.mock.respond
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.Url
import io.ktor.http.headersOf
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first

class DefaultRadioRepositoryTest :
    FunSpec({
        test("maps stations near the city and caches them") {
            val requests = mutableListOf<Url>()
            val respondWith = { url: Url ->
                requests += url
                stationsJson((1..6).map { index -> stationJson("uuid-$index") })
            }
            withRepository(respondWith) { repo ->
                val lisbon = repo.cities().first()

                val stations = repo.stationsForCity(lisbon).shouldBeRight()
                repo.stationsForCity(lisbon).shouldBeRight() shouldBe stations

                requests shouldHaveSize 1
                requests.single().parameters["geo_lat"] shouldBe lisbon.latitude.toString()
                stations shouldHaveSize 6
                stations.first().monogram shouldBe "RM"
                stations.first().genre shouldBe "FADO & SOUL"
                stations.first().cityName shouldBe "Lisbon"
                stations.first().frequencyMhz shouldBe null
                stations.first().timeZoneId shouldBe "Europe/Lisbon"
            }
        }

        test("lists the curated cities first and then every bundled place") {
            withRepository({ stationsJson(emptyList()) }) { repo ->
                val cities = repo.cities()

                cities.first().id shouldBe "lisbon"
                cities.last() shouldBe
                    RadioCity(
                        id = "3021372",
                        name = "Déols",
                        country = "France",
                        countryCode = "FR",
                        latitude = 46.83,
                        longitude = 1.70,
                        timeZoneId = "Europe/Paris",
                    )
            }
        }

        test("leaves out stations that only have their country's default position") {
            val respondWith = { url: Url ->
                if (url.parameters["state"] == null) {
                    stationsJson(
                        listOf(
                            stationJson("vague", latitude = 46.2276, longitude = 2.2137),
                            stationJson("exact", latitude = 46.83, longitude = 1.70),
                        ),
                    )
                } else {
                    stationsJson(emptyList())
                }
            }
            withRepository(respondWith) { repo ->
                val stations = repo.stationsForCity(repo.cities().last()).shouldBeRight()

                stations.map(RadioStation::id) shouldContainExactly listOf("exact")
            }
        }

        test("tops up a city that has few nearby stations from its state") {
            val respondWith = { url: Url ->
                if (url.parameters["state"] == "Lisbon") {
                    stationsJson(listOf(stationJson("near"), stationJson("in-state")))
                } else {
                    stationsJson(listOf(stationJson("near")))
                }
            }
            withRepository(respondWith) { repo ->
                val stations = repo.stationsForCity(repo.cities().first()).shouldBeRight()

                stations.map(RadioStation::id) shouldContainExactly listOf("near", "in-state")
            }
        }

        test("drops the symbols some stations put before their name to sort first") {
            fun nameOf(rawName: String) =
                RadioBrowserStationDto(stationUuid = "a", name = rawName).toRadioStation().name

            nameOf(" # RdMix Classic Rock") shouldBe "RdMix Classic Rock"
            nameOf("- 0 N - Chillout on Radio") shouldBe "0 N - Chillout on Radio"
            nameOf("Radio Nova") shouldBe "Radio Nova"
        }

        test("reads the FM frequency only when the station name states one") {
            extractFmFrequency("Rádio Comercial 97.4 FM") shouldBe 97.4
            extractFmFrequency("Antenne 104,6") shouldBe 104.6
            extractFmFrequency("Hits 24/7") shouldBe null
            extractFmFrequency("Version 12.5") shouldBe null
        }

        test("reports a failure instead of an empty list when Radio Browser cannot be reached") {
            withRepository({ null }) { repo ->
                repo.stationsForCity(repo.cities().first()).shouldBeLeft()
                repo.forYouStations().shouldBeLeft()
            }
        }

        test("searches stations by name and remembers them") {
            val requests = mutableListOf<Url>()
            val respondWith = { url: Url ->
                requests += url
                stationsJson(listOf(stationJson("nova"), stationJson("nova")))
            }
            withRepository(respondWith) { repo ->
                val stations = repo.searchStations("nova").shouldBeRight()

                stations.map(RadioStation::id) shouldContainExactly listOf("nova")
                requests.single().parameters["name"] shouldBe "nova"
                repo.observeCachedStations().first().keys shouldBe setOf("nova")
            }
        }

        test("reports a failed station search") {
            withRepository({ null }) { repo -> repo.searchStations("nova").shouldBeLeft() }
        }

        test("puts saved stations first in For You") {
            val respondWith = { url: Url ->
                when {
                    url.encodedPath.endsWith("/byuuid") -> {
                        url.parameters["uuids"] shouldBe "saved"
                        stationsJson(listOf(stationJson("saved")))
                    }
                    url.parameters["tag"] == "jazz" -> {
                        stationsJson(listOf(stationJson("jazz")))
                    }
                    else -> {
                        stationsJson(emptyList())
                    }
                }
            }
            withRepository(respondWith) { repo ->
                repo.toggleFavoriteStation("saved")

                val stations = repo.forYouStations().shouldBeRight()

                stations.map(RadioStation::id) shouldContainExactly listOf("saved", "jazz")
            }
        }

        test("persists home city and favorite stations") {
            withRepository({ stationsJson(emptyList()) }) { repo ->
                repo.observeHomeCity().first() shouldBe null
                repo.setHomeCityId("3021372")
                repo.observeHomeCity().first()?.name shouldBe "Déols"
                repo.toggleFavoriteStation("uuid-1")
                repo.observeFavoriteStationIds().first() shouldBe setOf("uuid-1")
                repo.toggleFavoriteStation("uuid-1")
                repo.observeFavoriteStationIds().first() shouldBe emptySet()
            }
        }
    })

private suspend fun withRepository(
    responseFor: (Url) -> String?,
    block: suspend (DefaultRadioRepository) -> Unit,
) {
    val handler: MockRequestHandler = { request ->
        val body = responseFor(request.url)
        respond(
            content = body ?: "unavailable",
            status = if (body == null) HttpStatusCode.ServiceUnavailable else HttpStatusCode.OK,
            headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
        )
    }
    HttpClient(MockEngine) { engine { addHandler(handler) } }
        .use { httpClient ->
            val api = RadioBrowserApiClient(httpClient, listOf("https://radio.test"))
            block(
                DefaultRadioRepository(
                    api,
                    RadioBrowserMusicSource(api),
                    TimbreSettingsRepository(InMemoryStore()),
                    RadioPlaceFiles(
                        places = {
                            listOf(
                                    "3021372",
                                    "Déols",
                                    "France",
                                    "FR",
                                    "46.83",
                                    "1.70",
                                    "Europe/Paris",
                                )
                                .joinToString("\t")
                        },
                        vaguePoints = { "46.2276\t2.2137\n" },
                    ),
                    DefaultAppDispatchers,
                ),
            )
        }
}

private fun stationsJson(stations: List<String>): String = stations.joinToString(",", "[", "]")

private fun stationJson(id: String, latitude: Double? = null, longitude: Double? = null): String =
    """{"stationuuid":"$id","name":"Rádio Maré",""" +
        """"geo_lat":${latitude ?: "null"},"geo_long":${longitude ?: "null"},""" +
        """"url_resolved":"https://stream.example.com/$id.mp3",""" +
        """"tags":"fado,soul","country":"Portugal","countrycode":"PT",""" +
        """"state":"Lisbon","codec":"MP3","bitrate":192}"""

private class InMemoryStore : DataStore<TimbreSettings> {
    private val state = MutableStateFlow(TimbreSettings())
    override val data: Flow<TimbreSettings> = state

    override suspend fun updateData(
        transform: suspend (t: TimbreSettings) -> TimbreSettings,
    ): TimbreSettings {
        val next = transform(state.value)
        state.value = next
        return next
    }
}
