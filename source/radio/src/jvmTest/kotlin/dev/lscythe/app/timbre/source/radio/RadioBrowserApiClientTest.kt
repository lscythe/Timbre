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

import dev.lscythe.app.timbre.extension.api.SourceAudioQuality
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandler
import io.ktor.client.engine.mock.respond
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf

class RadioBrowserApiClientTest :
    FunSpec({
        test("offers only stations that can play over https without HLS") {
            fun station(url: String, resolved: String = "", hls: Int = 0) =
                RadioBrowserStationDto(
                    stationUuid = "st-1",
                    url = url,
                    urlResolved = resolved,
                    hls = hls,
                )

            station(url = "http://stream.example.com/live").isPlayable shouldBe false
            station(url = "https://stream.example.com/live", hls = 1).isPlayable shouldBe false
            station(
                    url = "https://stream.example.com/live",
                    resolved = "http://stream.example.com/live",
                )
                .bestStreamUrl() shouldBe "https://stream.example.com/live"
        }

        test("searches around a city and falls back across mirrors") {
            var calls = 0
            val handler: MockRequestHandler = { request ->
                calls += 1
                request.url.parameters["geo_lat"] shouldBe "38.72"
                request.url.parameters["geo_long"] shouldBe "-9.14"
                request.url.parameters["is_https"] shouldBe "true"
                if (request.url.host == "bad.mirror") {
                    respond("error", HttpStatusCode.InternalServerError)
                } else {
                    respond(
                        content =
                            """[{"stationuuid":"st-1","name":"Antena Fado",""" +
                                """"url_resolved":"https://stream.example.com/fado.mp3",""" +
                                """"tags":"fado,soul","country":"Portugal","countrycode":"PT",""" +
                                """"codec":"MP3","bitrate":128,"lastcheckok":1}]""",
                        status = HttpStatusCode.OK,
                        headers =
                            headersOf(
                                HttpHeaders.ContentType,
                                ContentType.Application.Json.toString(),
                            ),
                    )
                }
            }
            val stations =
                withMockClient(handler) { httpClient ->
                    RadioBrowserApiClient(
                            httpClient = httpClient,
                            mirrors = listOf("https://bad.mirror", "https://good.mirror"),
                        )
                        .searchNear(38.72, -9.14, limit = 5)
                        .getOrNull()
                        .shouldNotBeNull()
                }
            calls shouldBe 2
            stations shouldHaveSize 1
            stations.single().name shouldBe "Antena Fado"
        }

        test("resolves registered station stream candidates") {
            val streams =
                withMockClient({ respond("", HttpStatusCode.OK) }) { httpClient ->
                    val source = RadioBrowserMusicSource(RadioBrowserApiClient(httpClient))
                    source.registerStationStream(
                        stationId = "st-42",
                        streamUrl = "https://stream.example.com/live.aac",
                        codec = "AAC+",
                        bitrateKbps = 96,
                    )
                    source
                        .resolveStreams("st-42", SourceAudioQuality.HIGH)
                        .getOrNull()
                        .shouldNotBeNull()
                }
            streams shouldHaveSize 1
            streams.single().codec shouldBe "AAC"
            streams.single().bitrateKbps shouldBe 96
        }
    })

private inline fun <T> withMockClient(
    noinline handler: MockRequestHandler,
    block: (HttpClient) -> T,
): T = HttpClient(MockEngine) { engine { addHandler(handler) } }.use(block)
