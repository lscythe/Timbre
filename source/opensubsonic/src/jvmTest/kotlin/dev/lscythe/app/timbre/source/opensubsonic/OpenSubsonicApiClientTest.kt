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

package dev.lscythe.app.timbre.source.opensubsonic

import dev.lscythe.app.timbre.core.network.createTimbreHttpClient
import dev.lscythe.app.timbre.extension.api.ExtensionError
import io.kotest.assertions.arrow.core.shouldBeLeft
import io.kotest.assertions.arrow.core.shouldBeRight
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import io.kotest.matchers.types.shouldBeInstanceOf
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.MockRequestHandler
import io.ktor.client.engine.mock.respond
import io.ktor.http.ContentType
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.Url
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest

class OpenSubsonicApiClientTest :
    FunSpec({
        context("ping and OpenSubsonic extensions") {
            test("parses Navidrome ping metadata and fetches OpenSubsonic extensions") {
                runTest {
                    val requestedPaths = mutableListOf<String>()
                    val handler: MockRequestHandler = { request ->
                        requestedPaths += request.url.encodedPath
                        when (request.url.encodedPath) {
                            OpenSubsonicEndpoints.PING_PATH ->
                                jsonResponse(
                                    """
                                    {
                                      "subsonic-response": {
                                        "status": "ok",
                                        "version": "1.16.1",
                                        "type": "navidrome",
                                        "serverVersion": "0.53.3",
                                        "openSubsonic": true
                                      }
                                    }
                                    """
                                        .trimIndent(),
                                )
                            OpenSubsonicEndpoints.GET_EXTENSIONS_PATH ->
                                jsonResponse(
                                    """
                                    {
                                      "subsonic-response": {
                                        "status": "ok",
                                        "version": "1.16.1",
                                        "openSubsonicExtensions": [
                                          {"name": "transcodeOffset", "versions": [1]},
                                          {"name": "songLyrics", "versions": [1]}
                                        ]
                                      }
                                    }
                                    """
                                        .trimIndent(),
                                )
                            else -> respond(content = "", status = HttpStatusCode.NotFound)
                        }
                    }

                    createTimbreHttpClient(MockEngine) { addHandler(handler) }
                        .use { httpClient ->
                            val client =
                                OpenSubsonicApiClient(
                                    httpClient = httpClient,
                                    config = testConfig(),
                                    saltGenerator = { "c19b2d" },
                                )
                            val info = client.ping().shouldBeRight()
                            info shouldBe
                                OpenSubsonicPingInfo(
                                    serverType = "navidrome",
                                    serverVersion = "0.53.3",
                                    apiVersion = "1.16.1",
                                    isOpenSubsonic = true,
                                    extensions = listOf("transcodeOffset", "songLyrics"),
                                )
                        }

                    requestedPaths.shouldContainExactly(
                        OpenSubsonicEndpoints.PING_PATH,
                        OpenSubsonicEndpoints.GET_EXTENSIONS_PATH,
                    )
                }
            }

            test(
                "returns ping success with empty extensions when extensions endpoint returns 404",
            ) {
                runTest {
                    val handler: MockRequestHandler = { request ->
                        when (request.url.encodedPath) {
                            OpenSubsonicEndpoints.PING_PATH ->
                                jsonResponse(
                                    """
                                    {
                                      "subsonic-response": {
                                        "status": "ok",
                                        "version": "1.16.1",
                                        "type": "navidrome",
                                        "serverVersion": "0.52.0",
                                        "openSubsonic": true
                                      }
                                    }
                                    """
                                        .trimIndent(),
                                )
                            OpenSubsonicEndpoints.GET_EXTENSIONS_PATH ->
                                respond(content = "Not Found", status = HttpStatusCode.NotFound)
                            else -> respond(content = "", status = HttpStatusCode.NotFound)
                        }
                    }

                    createTimbreHttpClient(MockEngine) { addHandler(handler) }
                        .use { httpClient ->
                            val client =
                                OpenSubsonicApiClient(
                                    httpClient = httpClient,
                                    config = testConfig(),
                                    saltGenerator = { "c19b2d" },
                                )
                            val info = client.ping().shouldBeRight()
                            info.isOpenSubsonic shouldBe true
                            info.extensions.shouldBeEmpty()
                        }
                }
            }

            test("skips extensions probe when server is legacy Subsonic") {
                runTest {
                    val requestedPaths = mutableListOf<String>()
                    val handler: MockRequestHandler = { request ->
                        requestedPaths += request.url.encodedPath
                        jsonResponse(
                            """
                            {
                              "subsonic-response": {
                                "status": "ok",
                                "version": "1.16.1",
                                "type": "subsonic",
                                "serverVersion": "6.1.6",
                                "openSubsonic": false
                              }
                            }
                            """
                                .trimIndent(),
                        )
                    }

                    createTimbreHttpClient(MockEngine) { addHandler(handler) }
                        .use { httpClient ->
                            val client =
                                OpenSubsonicApiClient(
                                    httpClient = httpClient,
                                    config = testConfig(),
                                    saltGenerator = { "c19b2d" },
                                )
                            val info = client.ping().shouldBeRight()
                            info.isOpenSubsonic shouldBe false
                            info.extensions.shouldBeEmpty()
                        }

                    requestedPaths.shouldContainExactly(OpenSubsonicEndpoints.PING_PATH)
                }
            }
        }

        context("error mapping") {
            test("maps Subsonic JSON error codes 40, 70, and 0 to ExtensionError") {
                runTest {
                    suspend fun pingWithSubsonicCode(code: Int, message: String): ExtensionError {
                        val handler: MockRequestHandler = {
                            jsonResponse(
                                """
                                {
                                  "subsonic-response": {
                                    "status": "failed",
                                    "version": "1.16.1",
                                    "error": {"code": $code, "message": "$message"}
                                  }
                                }
                                """
                                    .trimIndent(),
                            )
                        }
                        return createTimbreHttpClient(MockEngine) { addHandler(handler) }
                            .use { httpClient ->
                                OpenSubsonicApiClient(
                                        httpClient = httpClient,
                                        config = testConfig(),
                                        saltGenerator = { "c19b2d" },
                                    )
                                    .ping()
                                    .shouldBeLeft()
                            }
                    }

                    pingWithSubsonicCode(40, "Wrong username or password")
                        .shouldBeInstanceOf<ExtensionError.Unauthorized>()
                    pingWithSubsonicCode(70, "Song not found")
                        .shouldBeInstanceOf<ExtensionError.NotFound>()
                    pingWithSubsonicCode(0, "Generic failure")
                        .shouldBeInstanceOf<ExtensionError.Unknown>()
                }
            }

            test("maps HTTP 401, 403, 404, 429, and 500 statuses to ExtensionError") {
                runTest {
                    suspend fun pingWithHttpStatus(
                        status: HttpStatusCode,
                        headers: Map<String, String> = emptyMap(),
                    ): ExtensionError {
                        val handler: MockRequestHandler = {
                            respond(
                                content = "error",
                                status = status,
                                headers =
                                    Headers.build {
                                        headers.forEach { (key, value) -> append(key, value) }
                                    },
                            )
                        }
                        return createTimbreHttpClient(MockEngine) { addHandler(handler) }
                            .use { httpClient ->
                                OpenSubsonicApiClient(
                                        httpClient = httpClient,
                                        config = testConfig(),
                                        saltGenerator = { "c19b2d" },
                                    )
                                    .ping()
                                    .shouldBeLeft()
                            }
                    }

                    pingWithHttpStatus(HttpStatusCode.Unauthorized)
                        .shouldBeInstanceOf<ExtensionError.Unauthorized>()
                    pingWithHttpStatus(HttpStatusCode.Forbidden)
                        .shouldBeInstanceOf<ExtensionError.Unauthorized>()
                    pingWithHttpStatus(HttpStatusCode.NotFound)
                        .shouldBeInstanceOf<ExtensionError.NotFound>()
                    val rateLimited =
                        pingWithHttpStatus(
                                HttpStatusCode.TooManyRequests,
                                mapOf(HttpHeaders.RetryAfter to "45"),
                            )
                            .shouldBeInstanceOf<ExtensionError.RateLimited>()
                    rateLimited.retryAfterSeconds shouldBe 45L
                    pingWithHttpStatus(HttpStatusCode.InternalServerError)
                        .shouldBeInstanceOf<ExtensionError.Network>()
                }
            }

            test("fails cleanly when credentials are missing or baseUrl is invalid") {
                runTest {
                    val handler: MockRequestHandler = {
                        respond(content = "", status = HttpStatusCode.OK)
                    }
                    createTimbreHttpClient(MockEngine) { addHandler(handler) }
                        .use { httpClient ->
                            val missingCredsClient =
                                OpenSubsonicApiClient(
                                    httpClient = httpClient,
                                    config = testConfig(passwordProvider = { null }),
                                )
                            missingCredsClient
                                .ping()
                                .shouldBeLeft()
                                .shouldBeInstanceOf<ExtensionError.Unauthorized>()

                            val invalidUrlClient =
                                OpenSubsonicApiClient(
                                    httpClient = httpClient,
                                    config = testConfig(baseUrl = "ftp://invalid"),
                                )
                            invalidUrlClient
                                .ping()
                                .shouldBeLeft()
                                .shouldBeInstanceOf<ExtensionError.ConfigurationRequired>()
                        }
                }
            }

            test("redacts auth query parameters from thrown network exceptions and handles HTML") {
                runTest {
                    val leakingHandler: MockRequestHandler = {
                        error(
                            "Request timeout [url=https://music.example.com" +
                                OpenSubsonicEndpoints.PING_PATH +
                                "?u=alice&p=enc:deadbeef&t=secret&s=salt123, timeout=30000ms]",
                        )
                    }
                    createTimbreHttpClient(MockEngine) { addHandler(leakingHandler) }
                        .use { httpClient ->
                            val error =
                                OpenSubsonicApiClient(
                                        httpClient = httpClient,
                                        config = testConfig(),
                                        saltGenerator = { "c19b2d" },
                                    )
                                    .ping()
                                    .shouldBeLeft()
                                    .shouldBeInstanceOf<ExtensionError.Network>()
                            error.message shouldNotContain "p=enc:"
                            error.message shouldNotContain "deadbeef"
                            error.message shouldNotContain "t=secret"
                            error.message shouldNotContain "s=salt123"
                        }

                    val htmlHandler: MockRequestHandler = {
                        respond(
                            content = "<html><body>502 Bad Gateway</body></html>",
                            status = HttpStatusCode.OK,
                            headers =
                                headersOf(
                                    HttpHeaders.ContentType,
                                    ContentType.Text.Html.toString(),
                                ),
                        )
                    }
                    createTimbreHttpClient(MockEngine) { addHandler(htmlHandler) }
                        .use { httpClient ->
                            OpenSubsonicApiClient(
                                    httpClient = httpClient,
                                    config = testConfig(),
                                    saltGenerator = { "c19b2d" },
                                )
                                .ping()
                                .shouldBeLeft()
                                .shouldBeInstanceOf<ExtensionError.Network>()
                        }
                }
            }

            test("ignores negative Retry-After headers on HTTP 429") {
                runTest {
                    val handler: MockRequestHandler = {
                        respond(
                            content = "rate limited",
                            status = HttpStatusCode.TooManyRequests,
                            headers = headersOf(HttpHeaders.RetryAfter, "-10"),
                        )
                    }
                    createTimbreHttpClient(MockEngine) { addHandler(handler) }
                        .use { httpClient ->
                            val error =
                                OpenSubsonicApiClient(
                                        httpClient = httpClient,
                                        config = testConfig(),
                                        saltGenerator = { "c19b2d" },
                                    )
                                    .ping()
                                    .shouldBeLeft()
                                    .shouldBeInstanceOf<ExtensionError.RateLimited>()
                            error.retryAfterSeconds shouldBe null
                        }
                }
            }
        }

        context("URL building and encoding") {
            test("builds percent-encoded stream and coverArt URLs preserving subpath") {
                runTest {
                    val handler: MockRequestHandler = {
                        respond(content = "", status = HttpStatusCode.OK)
                    }
                    createTimbreHttpClient(MockEngine) { addHandler(handler) }
                        .use { httpClient ->
                            val client =
                                OpenSubsonicApiClient(
                                    httpClient = httpClient,
                                    config =
                                        testConfig(
                                            baseUrl = "https://music.example.com/sub/rest/",
                                            username = "alice+bob@example.com",
                                        ),
                                    saltGenerator = { "c19b2d" },
                                )

                            val streamUrl =
                                client
                                    .buildStreamUrl(
                                        songId = "song/123?x=1&y=2",
                                        maxBitRate = 320,
                                        format = "mp3",
                                    )
                                    .shouldBeRight()
                            val parsedStream = Url(streamUrl)
                            parsedStream.encodedPath shouldBe
                                "/sub${OpenSubsonicEndpoints.STREAM_PATH}"
                            parsedStream.parameters["u"] shouldBe "alice+bob@example.com"
                            parsedStream.parameters["s"] shouldBe "c19b2d"
                            parsedStream.parameters["t"] shouldBe "26719a1196d2a940705a59634eb18eab"
                            parsedStream.parameters["id"] shouldBe "song/123?x=1&y=2"
                            parsedStream.parameters["maxBitRate"] shouldBe "320"
                            parsedStream.parameters["format"] shouldBe "mp3"
                            streamUrl shouldContain "u=alice%2Bbob%40example.com"
                            streamUrl shouldContain "id=song%2F123%3Fx%3D1%26y%3D2"

                            val rawStreamUrl =
                                client
                                    .buildStreamUrl(songId = "song-1", format = "raw")
                                    .shouldBeRight()
                            rawStreamUrl shouldNotContain "maxBitRate="
                            Url(rawStreamUrl).parameters["format"] shouldBe "raw"

                            val coverUrl =
                                client
                                    .buildCoverArtUrl(coverArtId = "al-123/45", sizePx = 512)
                                    .shouldBeRight()
                            val parsedCover = Url(coverUrl)
                            parsedCover.encodedPath shouldBe
                                "/sub${OpenSubsonicEndpoints.GET_COVER_ART_PATH}"
                            parsedCover.parameters["id"] shouldBe "al-123/45"
                            parsedCover.parameters["size"] shouldBe "512"
                            coverUrl shouldContain "id=al-123%2F45"

                            val unsizedCoverUrl =
                                client.buildCoverArtUrl(coverArtId = "al-1").shouldBeRight()
                            unsizedCoverUrl shouldNotContain "size="
                        }
                }
            }
        }
    })

private fun testConfig(
    baseUrl: String = "https://music.example.com/",
    username: String = "alice",
    isLegacyAuthEnabled: Boolean = false,
    passwordProvider: suspend () -> String? = { "sesame" },
): OpenSubsonicServerConfig =
    OpenSubsonicServerConfig(
        accountId = "acct-1",
        displayName = "Home Navidrome",
        baseUrl = baseUrl,
        username = username,
        isLegacyAuthEnabled = isLegacyAuthEnabled,
        passwordProvider = passwordProvider,
    )

private fun MockRequestHandleScope.jsonResponse(body: String) =
    respond(
        content = body,
        status = HttpStatusCode.OK,
        headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
    )
