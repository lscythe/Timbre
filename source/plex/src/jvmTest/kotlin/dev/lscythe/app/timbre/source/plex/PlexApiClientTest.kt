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

import dev.lscythe.app.timbre.extension.api.ExtensionError
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.types.shouldBeInstanceOf
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.MockRequestHandler
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import java.io.IOException

class PlexApiClientTest :
    FunSpec({
        test("url normalizer validates scheme and strips trailing slashes") {
            PlexUrlNormalizer.normalize("https://plex.tv///").getOrNull() shouldBe "https://plex.tv"
            PlexUrlNormalizer.normalize("http://192.168.1.10:32400/").getOrNull() shouldBe
                "http://192.168.1.10:32400"
            PlexUrlNormalizer.normalize("ftp://plex.example.com").isLeft() shouldBe true
            PlexUrlNormalizer.normalize("not-a-url").isLeft() shouldBe true
        }

        test("discovers server via plex.tv and pings server identity") {
            val config = plexTvConfig()
            val handler: MockRequestHandler = { request ->
                when (request.url.encodedPath) {
                    PlexEndpoints.PLEX_TV_SIGNIN_PATH -> respondSignedIn()
                    PlexEndpoints.PLEX_TV_RESOURCES_PATH ->
                        respondServerWith(connectionJson("https://pms.example.com:32400"))
                    PlexEndpoints.IDENTITY_PATH -> respondIdentity(request)
                    else -> respond("", HttpStatusCode.NotFound)
                }
            }
            val info =
                withMockClient(handler) { httpClient ->
                    PlexApiClient(httpClient, config).ping().getOrNull()
                }
            info shouldBe
                PlexPingInfo(
                    serverName = "Home PMS",
                    serverVersion = "1.41.0",
                    username = "alice",
                )
        }

        test("uses the next connection when the preferred one does not answer") {
            val handler: MockRequestHandler = { request ->
                when {
                    request.url.encodedPath == PlexEndpoints.PLEX_TV_SIGNIN_PATH ->
                        respondSignedIn()
                    request.url.encodedPath == PlexEndpoints.PLEX_TV_RESOURCES_PATH ->
                        respondServerWith(
                            connectionJson("http://192.168.1.10:32400", isLocal = true),
                            connectionJson("https://dead.example.com:32400"),
                        )
                    request.url.host == "dead.example.com" -> throw IOException("unreachable")
                    else -> respondIdentity(request)
                }
            }
            val url =
                withMockClient(handler) { httpClient ->
                    PlexApiClient(httpClient, plexTvConfig())
                        .buildDirectStreamUrl("/library/parts/1/file.flac")
                        .getOrNull()
                }

            url shouldBe "http://192.168.1.10:32400/library/parts/1/file.flac?X-Plex-Token=srv-tok"
        }

        test("reports a network error when no connection answers") {
            val handler: MockRequestHandler = { request ->
                when (request.url.encodedPath) {
                    PlexEndpoints.PLEX_TV_SIGNIN_PATH -> respondSignedIn()
                    PlexEndpoints.PLEX_TV_RESOURCES_PATH ->
                        respondServerWith(connectionJson("https://dead.example.com:32400"))
                    else -> throw IOException("unreachable")
                }
            }

            withMockClient(handler) { httpClient ->
                PlexApiClient(httpClient, plexTvConfig())
                    .ping()
                    .leftOrNull()
                    .shouldBeInstanceOf<ExtensionError.Network>()
            }
        }

        test("returns ConfigurationRequired when plex.tv account has no servers") {
            val config =
                PlexServerConfig(
                    accountId = "acc-empty",
                    displayName = "Plex",
                    baseUrl = "https://plex.tv",
                    username = "dummy@example.com",
                    passwordProvider = { "secret" },
                )
            val handler: MockRequestHandler = { request ->
                when (request.url.encodedPath) {
                    PlexEndpoints.PLEX_TV_SIGNIN_PATH ->
                        respond(
                            content = """{"username":"dummy","authToken":"tok"}""",
                            status = HttpStatusCode.Created,
                            headers = jsonHeaders(),
                        )
                    PlexEndpoints.PLEX_TV_RESOURCES_PATH ->
                        respond(content = "[]", status = HttpStatusCode.OK, headers = jsonHeaders())
                    else -> respond("", HttpStatusCode.NotFound)
                }
            }
            val result =
                withMockClient(handler) { httpClient -> PlexApiClient(httpClient, config).ping() }
            result.leftOrNull().shouldBeInstanceOf<ExtensionError.ConfigurationRequired>()
        }

        test("supports direct token auth and builds transcoded cover art url") {
            val config =
                PlexServerConfig(
                    accountId = "acc-local",
                    displayName = "Local PMS",
                    baseUrl = "http://127.0.0.1:32400",
                    username = "token",
                    passwordProvider = { "direct-tok" },
                )
            val handler: MockRequestHandler = { respond("", HttpStatusCode.NotFound) }
            val url =
                withMockClient(handler) { httpClient ->
                    PlexApiClient(httpClient, config)
                        .buildCoverArtUrl("/library/metadata/42/thumb/123", sizePx = 512)
                        .getOrNull()
                        .orEmpty()
                }
            url shouldContain "/photo/:/transcode"
            url shouldContain "width=512"
            url shouldContain "X-Plex-Token=direct-tok"
        }

        test("artwork uri encodes and parses thumb path") {
            val encoded = PlexArtworkUri.encode("acc-1", "/library/metadata/9/thumb/1700")
            val parsed = PlexArtworkUri.parse(encoded)
            parsed shouldBe ParsedPlexArtworkUri("acc-1", "/library/metadata/9/thumb/1700")
        }
    })

internal inline fun <T> withMockClient(
    noinline handler: MockRequestHandler,
    block: (HttpClient) -> T,
): T = HttpClient(MockEngine) { engine { addHandler(handler) } }.use(block)

private fun plexTvConfig() =
    PlexServerConfig(
        accountId = "acc-1",
        displayName = "My Plex",
        baseUrl = "https://plex.tv",
        username = "alice@example.com",
        passwordProvider = { "secret" },
    )

private fun connectionJson(uri: String, isLocal: Boolean = false): String =
    """{"protocol":"${uri.substringBefore(':')}","uri":"$uri","local":$isLocal,"relay":false}"""

private fun MockRequestHandleScope.respondSignedIn() =
    respond(
        content = """{"username":"alice","authToken":"user-tok"}""",
        status = HttpStatusCode.Created,
        headers = jsonHeaders(),
    )

private fun MockRequestHandleScope.respondServerWith(vararg connections: String) =
    respond(
        content =
            """[{"name":"Home PMS","provides":"server","accessToken":"srv-tok",""" +
                """"connections":[${connections.joinToString(",")}]}]""",
        status = HttpStatusCode.OK,
        headers = jsonHeaders(),
    )

private fun MockRequestHandleScope.respondIdentity(request: HttpRequestData): HttpResponseData {
    request.headers[PlexEndpoints.TOKEN_HEADER] shouldBe "srv-tok"
    return respond(
        content = """{"MediaContainer":{"friendlyName":"Home PMS","version":"1.41.0"}}""",
        status = HttpStatusCode.OK,
        headers = jsonHeaders(),
    )
}

private fun jsonHeaders() =
    headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())
