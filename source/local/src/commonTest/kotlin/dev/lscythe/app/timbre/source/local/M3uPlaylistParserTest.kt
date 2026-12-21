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

package dev.lscythe.app.timbre.source.local

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe

class M3uPlaylistParserTest :
    FunSpec({
        test("parses EXTM3U, PLAYLIST title override, EXTINF, blank lines, and relative paths") {
            val content =
                """
                #EXTM3U
                #PLAYLIST:Late Night Drive
                #EXTINF:215,Artist - Track One
                album/01 Track%20One.flac

                # comment line
                subfolder\02 Track Two.mp3
                /abs/03.wav
                file:///uri/04%20Song.ogg
                """
                    .trimIndent()

            val parsed =
                M3uPlaylistParser.parse(
                    content = content,
                    fallbackName = "fallback",
                    parentDir = "/music/playlists",
                )

            parsed.name shouldBe "Late Night Drive"
            parsed.entries.shouldContainExactly(
                "/music/playlists/album/01 Track One.flac",
                "/music/playlists/subfolder/02 Track Two.mp3",
                "/abs/03.wav",
                "/uri/04 Song.ogg",
            )
        }

        context("percent decoding") {
            fun entryOf(line: String): String =
                M3uPlaylistParser.parse(line, fallbackName = "x", parentDir = null).entries.single()

            test("keeps multi byte text that is longer in bytes than in chars") {
                entryOf("100% 日本語.mp3") shouldBe "100% 日本語.mp3"
            }

            test("keeps surrogate pairs whole next to an escape") {
                entryOf("😀 a%20b.mp3") shouldBe "😀 a b.mp3"
            }

            test("decodes an escape at the very end") {
                entryOf("a%20") shouldBe "a "
            }

            test("decodes escaped multi byte sequences") {
                entryOf("%E6%97%A5.mp3") shouldBe "日.mp3"
            }

            test("leaves a lone percent sign alone") {
                entryOf("100%") shouldBe "100%"
            }

            test("rejects signs and short escapes as hex") {
                entryOf("a%+1.mp3") shouldBe "a%+1.mp3"
                entryOf("a%2") shouldBe "a%2"
            }
        }

        test("uses fallbackName when PLAYLIST directive is absent") {
            val parsed =
                M3uPlaylistParser.parse(
                    content = "song.mp3\n",
                    fallbackName = "Gym Mix",
                    parentDir = null,
                )

            parsed.name shouldBe "Gym Mix"
            parsed.entries.shouldContainExactly("song.mp3")
        }
    })
