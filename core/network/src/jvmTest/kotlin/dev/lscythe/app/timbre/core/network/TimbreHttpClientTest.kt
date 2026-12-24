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

package dev.lscythe.app.timbre.core.network

import dev.lscythe.app.timbre.core.model.PlainHttpPolicy
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.ktor.client.call.body
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandler
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.accept
import io.ktor.client.request.get
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.serialization.Serializable

@Serializable private data class SamplePayload(val id: String, val title: String? = null)

class TimbreHttpClientTest :
    FunSpec({
        test("blocks a plain HTTP request the policy does not allow") {
            val requestedUrls = mutableListOf<String>()
            createTimbreHttpClient(
                    MockEngine,
                    plainHttpPolicy = { PlainHttpPolicy.HOME_NETWORK },
                ) {
                    addHandler { request ->
                        requestedUrls += request.url.toString()
                        respond("ok")
                    }
                }
                .use { client ->
                    shouldThrow<PlainHttpBlockedException> {
                        client.get("http://images.example.com/a.jpg")
                    }
                }

            requestedUrls.shouldBeEmpty()
        }

        test("blocks a redirect to a plain HTTP address the policy does not allow") {
            val requestedUrls = mutableListOf<String>()
            createTimbreHttpClient(
                    MockEngine,
                    plainHttpPolicy = { PlainHttpPolicy.HOME_NETWORK },
                ) {
                    addHandler { request ->
                        requestedUrls += request.url.toString()
                        respond(
                            content = "",
                            status = HttpStatusCode.Found,
                            headers =
                                headersOf(HttpHeaders.Location, "http://images.example.com/a.jpg"),
                        )
                    }
                }
                .use { client ->
                    shouldThrow<PlainHttpBlockedException> {
                        client.get("http://192.168.1.10/a.jpg")
                    }
                }

            requestedUrls.shouldContainExactly("http://192.168.1.10/a.jpg")
        }

        test("reads the policy for every request") {
            var policy = PlainHttpPolicy.ANY_SERVER
            createTimbreHttpClient(MockEngine, plainHttpPolicy = { policy }) {
                    addHandler { respond("ok") }
                }
                .use { client ->
                    client.get("http://images.example.com/a.jpg").status shouldBe HttpStatusCode.OK
                    policy = PlainHttpPolicy.NEVER
                    shouldThrow<PlainHttpBlockedException> {
                        client.get("http://images.example.com/a.jpg")
                    }
                    client.get("https://images.example.com/a.jpg").status shouldBe HttpStatusCode.OK
                }
        }

        test("decodes JSON responses with unknown keys safely") {
            val handler: MockRequestHandler = {
                respond(
                    content = """{"id":"track-1","unknownField":42,"extra":{"nested":true}}""",
                    status = HttpStatusCode.OK,
                    headers =
                        headersOf(
                            HttpHeaders.ContentType,
                            ContentType.Application.Json.toString(),
                        ),
                )
            }

            createTimbreHttpClient(MockEngine) { addHandler(handler) }
                .use { client ->
                    val payload: SamplePayload = client.get("https://example.test/api/item").body()
                    payload shouldBe SamplePayload(id = "track-1", title = null)
                }
        }

        test("does not throw on HTTP 404 or 500 responses") {
            val handler: MockRequestHandler = { request ->
                val status =
                    if (request.url.encodedPath == "/missing") {
                        HttpStatusCode.NotFound
                    } else {
                        HttpStatusCode.InternalServerError
                    }
                respond(content = """{"error":"failed"}""", status = status)
            }

            createTimbreHttpClient(MockEngine) { addHandler(handler) }
                .use { client ->
                    client.get("https://example.test/missing").status shouldBe
                        HttpStatusCode.NotFound
                    client.get("https://example.test/boom").status shouldBe
                        HttpStatusCode.InternalServerError
                }
        }

        test("sends Accept application/json header when requested") {
            var capturedAcceptHeader: String? = null
            val handler: MockRequestHandler = { request ->
                capturedAcceptHeader = request.headers[HttpHeaders.Accept]
                respond(
                    content = """{"id":"track-2","title":"Ping"}""",
                    status = HttpStatusCode.OK,
                    headers =
                        headersOf(
                            HttpHeaders.ContentType,
                            ContentType.Application.Json.toString(),
                        ),
                )
            }

            createTimbreHttpClient(MockEngine) { addHandler(handler) }
                .use { client ->
                    val payload: SamplePayload =
                        client
                            .get("https://example.test/api/ping") {
                                accept(ContentType.Application.Json)
                            }
                            .body()
                    payload shouldBe SamplePayload(id = "track-2", title = "Ping")
                }

            capturedAcceptHeader shouldBe ContentType.Application.Json.toString()
        }

        test("TimbreNetworkJson omits null properties and accepts lenient JSON") {
            val encoded =
                TimbreNetworkJson.encodeToString(
                    SamplePayload.serializer(),
                    SamplePayload(id = "track-3", title = null),
                )
            encoded shouldBe """{"id":"track-3"}"""

            val decoded =
                TimbreNetworkJson.decodeFromString(
                    SamplePayload.serializer(),
                    "{id: track-4, ignored: 123}",
                )
            decoded shouldBe SamplePayload(id = "track-4", title = null)
        }
    })
