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

package dev.lscythe.app.timbre.core.audio

import dev.lscythe.app.timbre.core.model.PlainHttpPolicy
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import java.io.IOException
import java.net.ConnectException
import java.net.InetAddress
import java.net.ServerSocket
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.concurrent.thread
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Request

private const val LINE_END = "\r\n"
private val okResponse = emptyResponse("HTTP/1.1 200 OK")
private val redirectResponse = emptyResponse("HTTP/1.1 302 Found", "Location: /moved")
private val upgradeResponse =
    emptyResponse("HTTP/1.1 301 Moved Permanently", "Location: https://127.0.0.1:1/song")

private fun emptyResponse(vararg lines: String): String =
    listOf(*lines, "Content-Length: 0", "Connection: close", "")
        .joinToString(separator = LINE_END, postfix = LINE_END)

private class LoopbackServer : AutoCloseable {
    private val socket = ServerSocket(0, 0, InetAddress.getByName("127.0.0.1"))
    val requestedPaths = CopyOnWriteArrayList<String>()

    init {
        thread(isDaemon = true) {
            runCatching {
                while (true) {
                    socket.accept().use { connection ->
                        val reader = connection.getInputStream().bufferedReader()
                        val headers = reader.lineSequence().takeWhile(String::isNotEmpty).toList()
                        val requestLine = headers.firstOrNull() ?: return@use
                        val path = requestLine.split(' ')[1]
                        requestedPaths += path
                        val response =
                            when (path) {
                                "/redirect" -> redirectResponse
                                "/upgrade" -> upgradeResponse
                                else -> okResponse
                            }
                        connection.getOutputStream().write(response.toByteArray())
                    }
                }
            }
        }
    }

    fun request(path: String): Request =
        Request.Builder().url("http://127.0.0.1:${socket.localPort}$path").build()

    override fun close() = socket.close()
}

class PlaybackHttpClientTest :
    FunSpec({
        test("plays over plain HTTP when the policy allows it") {
            LoopbackServer().use { server ->
                val client = createPlaybackHttpClient { PlainHttpPolicy.HOME_NETWORK }

                client.newCall(server.request("/song")).execute().use { it.code shouldBe 200 }

                server.requestedPaths.shouldContainExactly("/song")
            }
        }

        test("sends nothing over plain HTTP when the policy blocks it") {
            LoopbackServer().use { server ->
                val client = createPlaybackHttpClient { PlainHttpPolicy.NEVER }

                shouldThrow<IOException> { client.newCall(server.request("/song")).execute() }

                server.requestedPaths.shouldBeEmpty()
            }
        }

        test("checks the policy again when a server redirects") {
            LoopbackServer().use { server ->
                val policies =
                    ArrayDeque(listOf(PlainHttpPolicy.HOME_NETWORK, PlainHttpPolicy.NEVER))
                val client = createPlaybackHttpClient { policies.removeFirst() }

                shouldThrow<IOException> { client.newCall(server.request("/redirect")).execute() }

                server.requestedPaths.shouldContainExactly("/redirect")
            }
        }

        test("follows a redirect from plain HTTP to HTTPS") {
            LoopbackServer().use { server ->
                val client = createPlaybackHttpClient { PlainHttpPolicy.HOME_NETWORK }

                shouldThrow<ConnectException> {
                    client.newCall(server.request("/upgrade")).execute().close()
                }
            }
        }

        test("recognizes a redirect from HTTPS to plain HTTP") {
            val url = "https://music.example/song".toHttpUrl()

            url.downgradesToPlainHttp("http://music.example/song") shouldBe true
        }

        test("accepts redirects that stay on HTTPS or start on plain HTTP") {
            val secure = "https://music.example/song".toHttpUrl()
            val plain = "http://music.example/song".toHttpUrl()

            secure.downgradesToPlainHttp("/moved") shouldBe false
            secure.downgradesToPlainHttp("https://cdn.example/song") shouldBe false
            plain.downgradesToPlainHttp("http://music.example/moved") shouldBe false
        }
    })
