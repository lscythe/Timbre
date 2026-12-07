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

import dev.lscythe.app.timbre.core.common.AppDispatchers
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.model.AudioQuality
import dev.lscythe.app.timbre.core.model.AudioStreamInfo
import dev.lscythe.app.timbre.core.model.DecoderKind
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.model.TrackId
import io.kotest.assertions.arrow.core.shouldBeLeft
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.collections.shouldContainAll
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest

class JvmAudioEngineTest :
    FunSpec({
        val tempFiles = mutableListOf<File>()

        afterTest {
            tempFiles.forEach { file -> file.delete() }
            tempFiles.clear()
        }

        fun testDispatchers(dispatcher: CoroutineDispatcher): AppDispatchers =
            object : AppDispatchers {
                override val main: CoroutineDispatcher = dispatcher
                override val io: CoroutineDispatcher = dispatcher
                override val default: CoroutineDispatcher = dispatcher
            }

        fun resolvedStream(
            url: String,
            codec: String = "WAV",
            sampleRateHz: Int? = 44_100,
        ): ResolvedAudioStream =
            ResolvedAudioStream(
                track =
                    Track(
                        id = TrackId("jvm-test-track"),
                        title = "Test Track",
                        artistDisplayName = "Test Artist",
                        durationMs = 10_000L,
                    ),
                url = url,
                streamInfo =
                    AudioStreamInfo(
                        codec = codec,
                        sampleRateHz = sampleRateHz,
                        quality = AudioQuality.LOSSLESS,
                        decoderKind = DecoderKind.PLATFORM_NATIVE,
                        sourceId = SourceId("builtin.local"),
                    ),
            )

        test("capabilities advertises WAV and AIFF native codecs without built-in FFmpeg") {
            runTest {
                val dispatcher = StandardTestDispatcher(testScheduler)
                val engine = JvmAudioEngine(testDispatchers(dispatcher), backgroundScope)

                engine.capabilities.nativeCodecs.shouldContainAll(
                    "audio/wav",
                    "audio/x-wav",
                    "audio/aiff",
                    "audio/x-aiff",
                )
                engine.capabilities.maxNativeSampleRateHz shouldBe 192_000
                engine.capabilities.isDolbyAtmosSupported.shouldBeFalse()
                engine.capabilities.isBuiltinFfmpegAvailable.shouldBeFalse()
            }
        }

        test("loadAndPlay on a non-existent file returns UnsupportedCodec error") {
            runTest {
                val dispatcher = StandardTestDispatcher(testScheduler)
                val engine = JvmAudioEngine(testDispatchers(dispatcher), backgroundScope)
                val missingFile =
                    File(
                        System.getProperty("java.io.tmpdir"),
                        "timbre-missing-audio-${System.nanoTime()}.wav",
                    )

                val result =
                    engine.loadAndPlay(
                        resolvedStream(
                            url = missingFile.toURI().toString(),
                            codec = "WAV",
                            sampleRateHz = 48_000,
                        ),
                    )

                val error =
                    result.shouldBeLeft().shouldBeInstanceOf<AppError.Playback.UnsupportedCodec>()
                error.codec shouldBe "WAV"
                error.sampleRateHz shouldBe 48_000
            }
        }

        test("loadAndPlay on an unsupported or corrupt file returns UnsupportedCodec error") {
            runTest {
                val dispatcher = StandardTestDispatcher(testScheduler)
                val engine = JvmAudioEngine(testDispatchers(dispatcher), backgroundScope)
                val corruptFile = Files.createTempFile("timbre-corrupt-audio-", ".mp3").toFile()
                tempFiles += corruptFile
                corruptFile.writeBytes(byteArrayOf(0x00, 0x01, 0x02, 0x03, 0x04, 0x05))

                val result =
                    engine.loadAndPlay(
                        resolvedStream(
                            url = corruptFile.absolutePath,
                            codec = "MP3",
                            sampleRateHz = 44_100,
                        ),
                    )

                val error =
                    result.shouldBeLeft().shouldBeInstanceOf<AppError.Playback.UnsupportedCodec>()
                error.codec shouldBe "MP3"
                error.sampleRateHz shouldBe 44_100
            }
        }

        test("stop and release are safe and idempotent when idle") {
            runTest {
                val dispatcher = StandardTestDispatcher(testScheduler)
                val engine = JvmAudioEngine(testDispatchers(dispatcher), backgroundScope)

                engine.play()
                engine.pause()
                engine.seekTo(1_000L)
                engine.stop()
                engine.stop()
                engine.release()
                engine.release()
            }
        }

        test("loadAndPlay rejects non-file URI schemes cleanly") {
            runTest {
                val dispatcher = StandardTestDispatcher(testScheduler)
                val engine = JvmAudioEngine(testDispatchers(dispatcher), backgroundScope)

                val result =
                    engine.loadAndPlay(
                        resolvedStream(
                            url = "https://example.invalid/stream.wav",
                            codec = "WAV",
                            sampleRateHz = 44_100,
                        ),
                    )

                val error =
                    result.shouldBeLeft().shouldBeInstanceOf<AppError.Playback.UnsupportedCodec>()
                error.codec shouldBe "WAV"
            }
        }

        test("loadAndPlay after release returns UnsupportedCodec error") {
            runTest {
                val dispatcher = StandardTestDispatcher(testScheduler)
                val engine = JvmAudioEngine(testDispatchers(dispatcher), backgroundScope)
                engine.release()

                val result =
                    engine.loadAndPlay(
                        resolvedStream(
                            url = "/tmp/nonexistent.wav",
                            codec = "WAV",
                            sampleRateHz = 44_100,
                        ),
                    )

                result.shouldBeLeft().shouldBeInstanceOf<AppError.Playback.UnsupportedCodec>()
            }
        }
    })
