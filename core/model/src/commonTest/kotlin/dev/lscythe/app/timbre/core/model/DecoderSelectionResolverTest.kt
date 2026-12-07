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

package dev.lscythe.app.timbre.core.model

import io.kotest.assertions.arrow.core.shouldBeLeft
import io.kotest.assertions.arrow.core.shouldBeRight
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class DecoderSelectionResolverTest :
    FunSpec({
        val standardPhone =
            AudioDeviceCapabilities(
                nativeCodecs = setOf("audio/flac", "audio/mp4a-latm", "audio/opus"),
                maxNativeSampleRateHz = 48_000,
                isDolbyAtmosSupported = false,
                isBuiltinFfmpegAvailable = true,
            )

        test("uses platform native decoder first when codec and sample rate are supported") {
            val flac44 =
                StreamFormat(codec = "FLAC", mimeType = "audio/flac", sampleRateHz = 44_100)
            DecoderSelectionResolver.selectDecoder(flac44, standardPhone) shouldBeRight
                DecoderKind.PLATFORM_NATIVE
        }

        test("matches MIME type aliases reported by MediaStore to the native codec names") {
            val nativeOnly = standardPhone.copy(isBuiltinFfmpegAvailable = false)
            listOf("audio/x-flac", "AUDIO/FLAC", "audio/x-opus").forEach { alias ->
                val format = StreamFormat(codec = "FLAC", mimeType = alias, sampleRateHz = 44_100)
                DecoderSelectionResolver.selectDecoder(format, nativeOnly) shouldBeRight
                    DecoderKind.PLATFORM_NATIVE
            }
            val mp3Phone = nativeOnly.copy(nativeCodecs = setOf("audio/mpeg", "audio/wav"))
            listOf("audio/mp3", "audio/x-mp3", "audio/vnd.wave", "audio/x-wav").forEach { alias ->
                val format = StreamFormat(codec = "MP3", mimeType = alias, sampleRateHz = 44_100)
                DecoderSelectionResolver.selectDecoder(format, mp3Phone) shouldBeRight
                    DecoderKind.PLATFORM_NATIVE
            }
        }

        test("falls back to built-in FFmpeg for ALAC on devices without native ALAC") {
            val alac = StreamFormat(codec = "ALAC", mimeType = "audio/alac", sampleRateHz = 44_100)
            DecoderSelectionResolver.selectDecoder(alac, standardPhone) shouldBeRight
                DecoderKind.BUILTIN_FFMPEG
        }

        test("falls back to built-in FFmpeg for FLAC on older devices lacking native FLAC") {
            val oldPhone = standardPhone.copy(nativeCodecs = setOf("audio/mp4a-latm"))
            val flac = StreamFormat(codec = "FLAC", mimeType = "audio/flac", sampleRateHz = 44_100)
            DecoderSelectionResolver.selectDecoder(flac, oldPhone) shouldBeRight
                DecoderKind.BUILTIN_FFMPEG
        }

        test("falls back to built-in FFmpeg for masters above the device max native sample rate") {
            val hiRes =
                StreamFormat(codec = "FLAC", mimeType = "audio/flac", sampleRateHz = 192_000)
            DecoderSelectionResolver.selectDecoder(hiRes, standardPhone) shouldBeRight
                DecoderKind.BUILTIN_FFMPEG
        }

        test("selects third-party decoder module when native and FFmpeg cannot decode format") {
            val atmosPhone = standardPhone.copy(thirdPartyDecoderCodecs = setOf("audio/eac3-joc"))
            val atmos =
                StreamFormat(
                    codec = "E-AC-3 JOC",
                    mimeType = "audio/eac3-joc",
                    sampleRateHz = 48_000,
                    isDolbyAtmos = true,
                )
            DecoderSelectionResolver.selectDecoder(atmos, atmosPhone) shouldBeRight
                DecoderKind.THIRD_PARTY_MODULE
        }

        test("returns Left UnsupportedStreamFormat when no decoder can play the stream") {
            val unsupported =
                StreamFormat(
                    codec = "MQA",
                    mimeType = "audio/x-mqa",
                    sampleRateHz = 96_000,
                )
            val error =
                DecoderSelectionResolver.selectDecoder(unsupported, standardPhone).shouldBeLeft()
            error.codec shouldBe "MQA"
            error.sampleRateHz shouldBe 96_000
        }
    })
