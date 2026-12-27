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

package dev.lscythe.app.timbre.source.jellyfin

import dev.lscythe.app.timbre.extension.api.SourceAudioQuality
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.ktor.client.engine.mock.MockRequestHandler
import io.ktor.client.engine.mock.respond
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf

class JellyfinMusicSourceTest :
    FunSpec({
        test("scans paginated catalog and maps audio metadata") {
            val config =
                JellyfinServerConfig(
                    accountId = "acc-jf",
                    displayName = "Jellyfin",
                    baseUrl = "https://jf.example.com",
                    username = "alice",
                    passwordProvider = { "secret" },
                )
            val handler: MockRequestHandler = { request ->
                when (request.url.encodedPath) {
                    JellyfinEndpoints.AUTH_BY_NAME_PATH ->
                        respond(
                            content = """{"AccessToken":"tok","User":{"Id":"u-1"}}""",
                            status = HttpStatusCode.OK,
                            headers = jsonHeaders(),
                        )
                    "/Users/u-1/Items" ->
                        respond(
                            content = """{"Items":[$CATALOG_ITEM_JSON],"TotalRecordCount":1}""",
                            status = HttpStatusCode.OK,
                            headers = jsonHeaders(),
                        )
                    else -> respond("", HttpStatusCode.NotFound)
                }
            }
            val scan =
                withMockClient(handler) { httpClient ->
                    JellyfinMusicSource(config, JellyfinApiClient(httpClient, config))
                        .scanCatalog()
                        .getOrNull()
                        .shouldNotBeNull()
                }
            scan.tracks shouldHaveSize 1
            val track = scan.tracks.single()
            track.title shouldBe "Night Drive"
            track.artistName shouldBe "Marlowe"
            track.durationMs shouldBe 180_000L
            track.artworkUri shouldBe JellyfinArtworkUri.encode("acc-jf", "alb-1", "img-1")
            track.bitrateKbps shouldBe 900
        }

        test("resolves direct stream for lossless and transcoded fallback for low quality") {
            val config =
                JellyfinServerConfig(
                    accountId = "acc-jf",
                    displayName = "Jellyfin",
                    baseUrl = "https://jf.example.com",
                    username = "alice",
                    passwordProvider = { "secret" },
                )
            val handler: MockRequestHandler = { request ->
                when (request.url.encodedPath) {
                    JellyfinEndpoints.AUTH_BY_NAME_PATH ->
                        respond(
                            content = """{"AccessToken":"tok","User":{"Id":"u-1"}}""",
                            status = HttpStatusCode.OK,
                            headers = jsonHeaders(),
                        )
                    "/Users/u-1/Items/t-1" ->
                        respond(
                            content =
                                """{"Id":"t-1","MediaSources":[{"Container":"flac",""" +
                                    """$MEDIA_STREAMS_JSON}]}""",
                            status = HttpStatusCode.OK,
                            headers = jsonHeaders(),
                        )
                    else -> respond("", HttpStatusCode.NotFound)
                }
            }
            withMockClient(handler) { httpClient ->
                val source = JellyfinMusicSource(config, JellyfinApiClient(httpClient, config))
                val lossless =
                    source
                        .resolveStreams("t-1", SourceAudioQuality.LOSSLESS)
                        .getOrNull()
                        .shouldNotBeNull()
                lossless shouldHaveSize 1
                lossless.first().url shouldContain "/Audio/t-1/stream"

                val low =
                    source
                        .resolveStreams("t-1", SourceAudioQuality.LOW)
                        .getOrNull()
                        .shouldNotBeNull()
                low shouldHaveSize 2
                low.first().url shouldContain "/Audio/t-1/universal"
                low.first().codec shouldBe "OPUS"
            }
        }
    })

private const val MEDIA_STREAMS_JSON =
    """"MediaStreams":[{"Type":"Audio","Codec":"flac","SampleRate":44100,""" +
        """"BitDepth":16,"BitRate":900000,"Channels":2}]"""

private const val CATALOG_ITEM_JSON =
    """{"Id":"t-1","Name":"Night Drive","Artists":["Marlowe"],"Album":"Low Tide",""" +
        """"AlbumId":"alb-1","AlbumPrimaryImageTag":"img-1","RunTimeTicks":1800000000,""" +
        """"ProductionYear":2024,"Genres":["Synthwave"],""" +
        """"MediaSources":[{"Container":"flac","Size":25000000,$MEDIA_STREAMS_JSON}]}"""

private fun jsonHeaders() =
    headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())
