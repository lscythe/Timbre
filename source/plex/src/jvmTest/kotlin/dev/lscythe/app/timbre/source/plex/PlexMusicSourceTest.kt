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

package dev.lscythe.app.timbre.source.plex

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

class PlexMusicSourceTest :
    FunSpec({
        test("scans music section catalog and maps metadata") {
            val config =
                PlexServerConfig(
                    accountId = "acc-plex",
                    displayName = "Plex",
                    baseUrl = "http://127.0.0.1:32400",
                    username = "token",
                    passwordProvider = { "tok" },
                )
            val handler: MockRequestHandler = { request ->
                when (request.url.encodedPath) {
                    PlexEndpoints.SECTIONS_PATH ->
                        respond(
                            content =
                                """{"MediaContainer":{"Directory":[""" +
                                    """{"key":"1","type":"movie","title":"Movies"},""" +
                                    """{"key":"2","type":"artist","title":"Music"}]}}""",
                            status = HttpStatusCode.OK,
                            headers = jsonHeaders(),
                        )
                    "/library/sections/2/all" ->
                        respond(
                            content = trackEnvelopeJson(),
                            status = HttpStatusCode.OK,
                            headers = jsonHeaders(),
                        )
                    else -> respond("", HttpStatusCode.NotFound)
                }
            }
            val scan =
                withMockClient(handler) { httpClient ->
                    PlexMusicSource(config, PlexApiClient(httpClient, config))
                        .scanCatalog()
                        .getOrNull()
                        .shouldNotBeNull()
                }
            scan.tracks shouldHaveSize 1
            val track = scan.tracks.single()
            track.title shouldBe "Midnight Run"
            track.artistName shouldBe "Marlowe"
            track.albumTitle shouldBe "Low Tide"
            track.durationMs shouldBe 180_000L
            track.artworkUri shouldBe
                PlexArtworkUri.encode("acc-plex", "/library/metadata/100/thumb/1")
            track.bitrateKbps shouldBe 900
        }

        test("resolves direct stream for lossless and transcoded fallback for low quality") {
            val config =
                PlexServerConfig(
                    accountId = "acc-plex",
                    displayName = "Plex",
                    baseUrl = "http://127.0.0.1:32400",
                    username = "token",
                    passwordProvider = { "tok" },
                )
            val handler: MockRequestHandler = { request ->
                if (request.url.encodedPath == "/library/metadata/101") {
                    respond(
                        content = trackEnvelopeJson(),
                        status = HttpStatusCode.OK,
                        headers = jsonHeaders(),
                    )
                } else {
                    respond("", HttpStatusCode.NotFound)
                }
            }
            withMockClient(handler) { httpClient ->
                val source = PlexMusicSource(config, PlexApiClient(httpClient, config))
                val lossless =
                    source
                        .resolveStreams("101", SourceAudioQuality.LOSSLESS)
                        .getOrNull()
                        .shouldNotBeNull()
                lossless shouldHaveSize 1
                lossless.first().url shouldContain "/library/parts/55/file.flac"

                val low =
                    source
                        .resolveStreams("101", SourceAudioQuality.LOW)
                        .getOrNull()
                        .shouldNotBeNull()
                low shouldHaveSize 2
                low.first().url shouldContain PlexEndpoints.AUDIO_TRANSCODE_PATH
                low.first().codec shouldBe "MP3"
            }
        }
    })

private fun trackEnvelopeJson(): String =
    """{"MediaContainer":{"totalSize":1,"size":1,"Metadata":[{""" +
        """"ratingKey":"101","title":"Midnight Run","grandparentTitle":"Marlowe",""" +
        """"parentTitle":"Low Tide","duration":180000,"parentYear":2024,""" +
        """"parentThumb":"/library/metadata/100/thumb/1","Media":[{""" +
        """"bitrate":900,"audioChannels":2,"audioCodec":"flac","container":"flac",""" +
        """"Part":[{"key":"/library/parts/55/file.flac","size":25000000,"container":"flac",""" +
        """"Stream":[{"streamType":2,"codec":"flac","samplingRate":44100,"bitDepth":16,""" +
        """"bitrate":900,"channels":2}]}]}]}]}}"""

private fun jsonHeaders() =
    headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())
