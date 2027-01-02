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

package dev.lscythe.app.timbre.data.lyrics.online

import dev.lscythe.app.timbre.core.model.LyricsCredit
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.network.createTimbreHttpClient
import dev.lscythe.app.timbre.data.lyrics.LyricsFormat
import io.kotest.assertions.arrow.core.shouldBeLeft
import io.kotest.assertions.arrow.core.shouldBeRight
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.longs.shouldBeLessThanOrEqual
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import java.io.IOException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json

private val Query = LyricsQuery("Paper Boats", "The Tides", "Harbour", 200L)

private fun client(
    handler: MockRequestHandleScope.(HttpRequestData) -> HttpResponseData,
): HttpClient =
    createTimbreHttpClient(engineFactory = MockEngine, engineConfig = { addHandler(handler) })

private suspend fun <T> withClient(
    handler: MockRequestHandleScope.(HttpRequestData) -> HttpResponseData,
    block: suspend (HttpClient) -> T,
): T = client(handler).use { httpClient -> block(httpClient) }

private fun MockRequestHandleScope.json(
    body: String,
    status: HttpStatusCode = HttpStatusCode.OK,
): HttpResponseData = respond(body, status, headersOf(HttpHeaders.ContentType, "application/json"))

private fun entry(
    duration: Int,
    synced: String? = null,
    plain: String? = null,
    lyricsfile: String? = null,
    instrumental: Boolean = false,
): String {
    fun quoted(value: String?) = Json.encodeToString(value)
    return """{"duration":$duration.0,"instrumental":$instrumental,""" +
        """"hasWordSync":${lyricsfile != null},"plainLyrics":${quoted(plain)},""" +
        """"syncedLyrics":${quoted(synced)},"lyricsfile":${quoted(lyricsfile)}}"""
}

private val WordFile =
    """
    lines:
    - text: Tide
      start_ms: 1
      words:
      - text: Tide
        start_ms: 1
    """
        .trimIndent()

@OptIn(ExperimentalCoroutinesApi::class)
class LyricsProvidersTest :
    FunSpec({
        fun track(title: String, artist: String) =
            Track(
                id = TrackId("t"),
                title = title,
                artistDisplayName = artist,
                albumTitle = "Harbour",
                durationMs = 200_400L,
            )

        test("noise is cleaned from titles and meaningful brackets stay") {
            mapOf(
                    "Paper Boats (Official Video)" to "Paper Boats",
                    "Paper Boats [Lyrics] (feat. Ana)" to "Paper Boats",
                    "Paper Boats (ft. Ana) - Remastered 2011" to "Paper Boats",
                    "Paper Boats - 2011 Remaster" to "Paper Boats",
                    "Paper Boats (Live)" to "Paper Boats (Live)",
                    "Paper Boats (Acoustic)" to "Paper Boats (Acoustic)",
                    "(Video Games)" to "(Video Games)",
                )
                .forEach { (title, cleaned) ->
                    lyricsQueryOf(track(title, "The Tides")) shouldBe
                        LyricsQuery(cleaned, "The Tides", "Harbour", 200L)
                }
        }

        test("a track without a known artist and title is not looked up") {
            listOf("", "Unknown Artist", "<unknown>").forEach { artist ->
                lyricsQueryOf(track("Paper Boats", artist)).shouldBeNull()
            }
            lyricsQueryOf(track(" ", "The Tides")).shouldBeNull()
        }

        test("a service that never answers fails after a few seconds") {
            runTest {
                val silentClient =
                    createTimbreHttpClient(
                        engineFactory = MockEngine,
                        engineConfig = {
                            dispatcher = StandardTestDispatcher(testScheduler)
                            addHandler { awaitCancellation() }
                        },
                    )
                silentClient.use { httpClient ->
                    createLyricsProviders(httpClient).forEach { provider ->
                        val startedAt = testScheduler.currentTime
                        val _ = provider.fetch(Query).shouldBeLeft()
                        testScheduler.currentTime - startedAt shouldBeLessThanOrEqual 8_000L
                    }
                }
            }
        }

        test("LRCLIB picks word sync among entries close to the duration") {
            runTest {
                val requests = mutableListOf<HttpRequestData>()
                withClient({ request ->
                    requests += request
                    val entries =
                        listOf(
                            entry(200, synced = "[00:01.00]close"),
                            entry(202, lyricsfile = WordFile),
                            entry(230, lyricsfile = WordFile),
                        )
                    json(entries.joinToString(prefix = "[", postfix = "]"))
                }) { httpClient ->
                    LrclibProvider(httpClient).fetch(Query).shouldBeRight() shouldBe
                        ProviderLyrics.Found(LyricsFormat.LYRICSFILE, WordFile)
                }
                val url = requests.single().url
                url.host shouldBe "lrclib.net"
                url.encodedPath shouldBe "/api/search"
                url.parameters.names().toList().shouldContainExactly("artist_name", "track_name")
                requests.single().headers[HttpHeaders.UserAgent] shouldBe
                    "Timbre/1.0 (https://github.com/lscythe/Timbre)"
            }
        }

        test("LRCLIB falls back to synced lyrics and reports instrumentals") {
            runTest {
                suspend fun fetch(vararg entries: String) =
                    withClient({ json(entries.joinToString(prefix = "[", postfix = "]")) }) {
                        LrclibProvider(it).fetch(Query).shouldBeRight()
                    }

                fetch(entry(200, synced = "[00:01.00]a", lyricsfile = "odd")) shouldBe
                    ProviderLyrics.Found(LyricsFormat.LRC, "[00:01.00]a")
                fetch(entry(199, plain = "far"), entry(200, plain = "near")) shouldBe
                    ProviderLyrics.Found(LyricsFormat.PLAIN, "near")
                fetch(entry(200, instrumental = true)) shouldBe ProviderLyrics.Instrumental
                fetch(entry(400, plain = "too long")) shouldBe ProviderLyrics.NotFound
                fetch() shouldBe ProviderLyrics.NotFound
            }
        }

        test("Unison credits the submitter with encoded links and keeps the entity tag") {
            runTest {
                val answer =
                    withClient({ request ->
                        request.url.parameters
                            .names()
                            .toList()
                            .shouldContainExactly("song", "artist", "album", "duration")
                        request.headers[HttpHeaders.IfNoneMatch].shouldBeNull()
                        respond(
                            """{"success":true,"data":{"videoId":"a b/c",""" +
                                """"lyrics":"[00:01.00]a","format":"lrc",""" +
                                """"submitter":{"keyId":"k?1","displayName":"Ana"}}}""",
                            HttpStatusCode.OK,
                            headersOf(HttpHeaders.ETag, "\"v1\""),
                        )
                    }) {
                        UnisonProvider(it).fetch(Query)
                    }

                answer.shouldBeRight() shouldBe
                    ProviderLyrics.Found(
                        LyricsFormat.LRC,
                        "[00:01.00]a",
                        LyricsCredit(
                            pageUrl = "https://unison.betterlyrics.org/song/a%20b%2Fc",
                            submitterName = "Ana",
                            submitterUrl = "https://unison.betterlyrics.org/curator/k%3F1",
                        ),
                        etag = "\"v1\"",
                    )
            }
        }

        test("Unison is asked only for changes when a copy is held") {
            runTest {
                val answer =
                    withClient({ request ->
                        request.headers[HttpHeaders.IfNoneMatch] shouldBe "\"v1\""
                        respond("", HttpStatusCode.NotModified)
                    }) {
                        UnisonProvider(it).fetch(Query, etag = "\"v1\"")
                    }

                answer.shouldBeRight() shouldBe ProviderLyrics.NotModified
            }
        }

        test("Unison waits once when a song is being looked up") {
            runTest {
                var requests = 0
                suspend fun fetch(retryAfter: String) =
                    withClient({
                        requests++
                        respond(
                            "",
                            HttpStatusCode.ServiceUnavailable,
                            headersOf(HttpHeaders.RetryAfter, retryAfter),
                        )
                    }) {
                        UnisonProvider(it).fetch(Query)
                    }

                fetch("5").shouldBeLeft()
                requests shouldBe 2
                fetch("60").shouldBeLeft()
                requests shouldBe 3
            }
        }

        test("Better Lyrics treats songs it has not cached as not found") {
            runTest {
                listOf(401, 403, 404).forEach { status ->
                    withClient({ json("{}", HttpStatusCode.fromValue(status)) }) {
                            BetterLyricsProvider(it).fetch(Query)
                        }
                        .shouldBeRight() shouldBe ProviderLyrics.NotFound
                }
                val answer =
                    withClient({ request ->
                        request.url.parameters
                            .names()
                            .toList()
                            .shouldContainExactly("s", "a", "al", "d")
                        json("""{"ttml":"<tt/>"}""")
                    }) {
                        BetterLyricsProvider(it).fetch(Query)
                    }

                answer.shouldBeRight() shouldBe
                    ProviderLyrics.Found(
                        LyricsFormat.TTML,
                        "<tt/>",
                        LyricsCredit(pageUrl = "https://better-lyrics.boidu.dev"),
                    )
            }
        }

        test("rate limits, server errors and network faults are failures") {
            runTest {
                listOf(429, 500, 502).forEach { status ->
                    withClient({ json("[]", HttpStatusCode.fromValue(status)) }) {
                            LrclibProvider(it).fetch(Query)
                        }
                        .shouldBeLeft()
                }
                withClient({ throw IOException("offline") }) { LrclibProvider(it).fetch(Query) }
                    .shouldBeLeft()
            }
        }
    })
