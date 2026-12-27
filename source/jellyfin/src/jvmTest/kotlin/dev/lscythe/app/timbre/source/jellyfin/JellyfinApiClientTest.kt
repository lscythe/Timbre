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

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandler
import io.ktor.client.engine.mock.respond
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf

class JellyfinApiClientTest :
    FunSpec({
        test("url normalizer validates scheme and strips trailing slashes") {
            JellyfinUrlNormalizer.normalize("https://jf.example.com///").getOrNull() shouldBe
                "https://jf.example.com"
            JellyfinUrlNormalizer.normalize("ftp://jf.example.com").isLeft() shouldBe true
            JellyfinUrlNormalizer.normalize("not-a-url").isLeft() shouldBe true
        }

        test("ping authenticates and fetches public server info") {
            val config =
                JellyfinServerConfig(
                    accountId = "acc-1",
                    displayName = "Home JF",
                    baseUrl = "https://jf.example.com",
                    username = "alice",
                    passwordProvider = { "secret" },
                )
            val handler: MockRequestHandler = { request ->
                when (request.url.encodedPath) {
                    JellyfinEndpoints.AUTH_BY_NAME_PATH ->
                        respond(
                            content =
                                """{"AccessToken":"tok-1","User":{"Id":"u-1","Name":"alice"}}""",
                            status = HttpStatusCode.OK,
                            headers =
                                headersOf(
                                    HttpHeaders.ContentType,
                                    ContentType.Application.Json.toString(),
                                ),
                        )
                    JellyfinEndpoints.SYSTEM_INFO_PUBLIC_PATH ->
                        respond(
                            content =
                                """{"ServerName":"Home","Version":"10.10.3",""" +
                                    """"ProductName":"Jellyfin Server"}""",
                            status = HttpStatusCode.OK,
                            headers =
                                headersOf(
                                    HttpHeaders.ContentType,
                                    ContentType.Application.Json.toString(),
                                ),
                        )
                    else -> respond("", HttpStatusCode.NotFound)
                }
            }
            val info =
                withMockClient(handler) { httpClient ->
                    JellyfinApiClient(httpClient, config).ping().getOrNull()
                }
            info shouldBe
                JellyfinPingInfo(
                    serverName = "Home",
                    serverVersion = "10.10.3",
                    productName = "Jellyfin Server",
                )
        }

        test("re-authenticates once when an authenticated request returns 401") {
            var authCalls = 0
            var itemsCalls = 0
            val config =
                JellyfinServerConfig(
                    accountId = "acc-1",
                    displayName = "Home JF",
                    baseUrl = "https://jf.example.com",
                    username = "alice",
                    passwordProvider = { "secret" },
                )
            val handler: MockRequestHandler = { request ->
                when (request.url.encodedPath) {
                    JellyfinEndpoints.AUTH_BY_NAME_PATH -> {
                        authCalls += 1
                        respond(
                            content = """{"AccessToken":"tok-$authCalls","User":{"Id":"u-1"}}""",
                            status = HttpStatusCode.OK,
                            headers =
                                headersOf(
                                    HttpHeaders.ContentType,
                                    ContentType.Application.Json.toString(),
                                ),
                        )
                    }
                    "/Users/u-1/Items" -> {
                        itemsCalls += 1
                        if (itemsCalls == 1) {
                            respond("Unauthorized", HttpStatusCode.Unauthorized)
                        } else {
                            respond(
                                content = """{"Items":[],"TotalRecordCount":0}""",
                                status = HttpStatusCode.OK,
                                headers =
                                    headersOf(
                                        HttpHeaders.ContentType,
                                        ContentType.Application.Json.toString(),
                                    ),
                            )
                        }
                    }
                    else -> {
                        respond("", HttpStatusCode.NotFound)
                    }
                }
            }
            val result =
                withMockClient(handler) { httpClient ->
                    JellyfinApiClient(httpClient, config).getAudioItems(startIndex = 0, limit = 50)
                }
            result.isRight() shouldBe true
            authCalls shouldBe 2
            itemsCalls shouldBe 2
        }

        test("builds cover art url with api key, size, and tag") {
            val config =
                JellyfinServerConfig(
                    accountId = "acc-1",
                    displayName = "Home JF",
                    baseUrl = "https://jf.example.com",
                    username = "alice",
                    passwordProvider = { "secret" },
                )
            val handler: MockRequestHandler = {
                respond(
                    content = """{"AccessToken":"tok-99","User":{"Id":"u-1"}}""",
                    status = HttpStatusCode.OK,
                    headers =
                        headersOf(
                            HttpHeaders.ContentType,
                            ContentType.Application.Json.toString(),
                        ),
                )
            }
            val url =
                withMockClient(handler) { httpClient ->
                    JellyfinApiClient(httpClient, config)
                        .buildCoverArtUrl(itemId = "item-42", sizePx = 512, tag = "abc")
                        .getOrNull()
                        .orEmpty()
                }
            url shouldContain "/Items/item-42/Images/Primary"
            url shouldContain "api_key=tok-99"
            url shouldContain "maxWidth=512"
            url shouldContain "tag=abc"
        }

        test("artwork uri encodes and parses optional tag") {
            val encoded = JellyfinArtworkUri.encode("acc-1", "item-7", "t-123")
            val parsed = JellyfinArtworkUri.parse(encoded)
            parsed shouldBe ParsedJellyfinArtworkUri("acc-1", "item-7", "t-123")
            parsed?.toCoverArtToken() shouldBe "item-7|t-123"
        }

        test("authenticates with Authorization header and empty password") {
            var authHeaderValue: String? = null
            val config =
                JellyfinServerConfig(
                    accountId = "acc-demo",
                    displayName = "Jellyfin Demo",
                    baseUrl = "https://demo.jellyfin.org/stable",
                    username = "demo",
                    passwordProvider = { "" },
                )
            val handler: MockRequestHandler = { request ->
                when (request.url.encodedPath) {
                    "/stable${JellyfinEndpoints.AUTH_BY_NAME_PATH}" -> {
                        authHeaderValue = request.headers[HttpHeaders.Authorization]
                        respond(
                            content = """{"AccessToken":"tok-demo","User":{"Id":"u-demo"}}""",
                            status = HttpStatusCode.OK,
                            headers =
                                headersOf(
                                    HttpHeaders.ContentType,
                                    ContentType.Application.Json.toString(),
                                ),
                        )
                    }
                    "/stable${JellyfinEndpoints.SYSTEM_INFO_PUBLIC_PATH}" -> {
                        respond(
                            content =
                                """{"ServerName":"Stable Demo","Version":"12.4.0",""" +
                                    """"ProductName":"Jellyfin Server"}""",
                            status = HttpStatusCode.OK,
                            headers =
                                headersOf(
                                    HttpHeaders.ContentType,
                                    ContentType.Application.Json.toString(),
                                ),
                        )
                    }
                    else -> {
                        respond("", HttpStatusCode.NotFound)
                    }
                }
            }
            val info =
                withMockClient(handler) { httpClient ->
                    JellyfinApiClient(httpClient, config).ping().getOrNull()
                }
            authHeaderValue shouldContain "MediaBrowser Client=\"Timbre\""
            info shouldBe
                JellyfinPingInfo(
                    serverName = "Stable Demo",
                    serverVersion = "12.4.0",
                    productName = "Jellyfin Server",
                )
        }
    })

internal inline fun <T> withMockClient(
    noinline handler: MockRequestHandler,
    block: (HttpClient) -> T,
): T = HttpClient(MockEngine) { engine { addHandler(handler) } }.use(block)
