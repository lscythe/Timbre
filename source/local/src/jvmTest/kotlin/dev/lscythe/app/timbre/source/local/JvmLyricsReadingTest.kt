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
import io.kotest.engine.spec.tempdir
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import java.io.File
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest

class JvmLyricsReadingTest :
    FunSpec({
        test("reads lyrics from a sidecar file before the ones in the audio file") {
            runTest {
                val musicDir = tempdir()
                val song = File(musicDir, "Paper Boats.mp3")
                val frame = byteArrayOf(3) + "eng\u0000embedded".toByteArray()
                song.writeBytes(buildSyntheticId3v23Mp3(emptyList(), listOf("USLT" to frame)))
                val scanner =
                    JvmLocalAudioScanner(
                        artworkCacheDir = tempdir(),
                        ioDispatcher = StandardTestDispatcher(testScheduler),
                        defaultMusicDir = null,
                    )
                suspend fun lyrics() = scanner.readLyrics(song.toURI().toString())

                lyrics() shouldBe "embedded"

                val sidecar = File(musicDir, "Paper Boats.lrc")
                listOf(Charsets.UTF_8, Charsets.UTF_16LE, Charsets.UTF_16BE).forEach { charset ->
                    sidecar.writeBytes("\uFEFFfrom lrc".toByteArray(charset))

                    lyrics() shouldBe "from lrc"
                }

                File(musicDir, "Paper Boats.ttml").writeText("<tt/>")

                lyrics() shouldBe "<tt/>"
                scanner.readLyrics(File(musicDir, "gone.mp3").toURI().toString()).shouldBeNull()
                scanner.readLyrics("not a : uri").shouldBeNull()
            }
        }
    })
