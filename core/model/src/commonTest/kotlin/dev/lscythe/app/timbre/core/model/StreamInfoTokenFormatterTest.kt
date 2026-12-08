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

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class StreamInfoTokenFormatterTest :
    FunSpec({
        val hiResStream =
            AudioStreamInfo(
                codec = "FLAC",
                sampleRateHz = 96_000,
                bitrateKbps = 2_845,
                bitDepth = 24,
                fileSizeBytes = 44_669_337L,
                quality = AudioQuality.HI_RES_LOSSLESS,
                decoderKind = DecoderKind.BUILTIN_FFMPEG,
                sourceId = SourceId("builtin.local"),
            )

        test("formats all six player layout tokens") {
            val template = "{codec} · {bits} · {khz} · {kbps} · {size} · {quality}"
            StreamInfoTokenFormatter.format(template, hiResStream) shouldBe
                "FLAC · 24-bit · 96 kHz · 2,845 kbps · 42.6 MB · Hi-Res Lossless"
        }

        test("omits bit depth token for lossy codecs even when raw bitDepth is set") {
            val lossy =
                hiResStream.copy(
                    codec = "MP3",
                    sampleRateHz = 44_100,
                    bitDepth = 16,
                    bitrateKbps = 320,
                    quality = AudioQuality.HIGH,
                )
            StreamInfoTokenFormatter.format("{codec} · {bits} · {khz} · {kbps}", lossy) shouldBe
                "MP3 · 44.1 kHz · 320 kbps"
        }

        test("formats fractional sample rates cleanly") {
            val cdStream = hiResStream.copy(sampleRateHz = 44_100)
            StreamInfoTokenFormatter.format("{codec} · {khz}", cdStream) shouldBe "FLAC · 44.1 kHz"
        }

        test("omits null optional tokens cleanly without dangling separators") {
            val minimal =
                AudioStreamInfo(
                    codec = "OPUS",
                    sampleRateHz = 48_000,
                    bitrateKbps = null,
                    bitDepth = null,
                    fileSizeBytes = null,
                    quality = AudioQuality.HIGH,
                    decoderKind = DecoderKind.PLATFORM_NATIVE,
                    sourceId = SourceId("builtin.radio"),
                )
            StreamInfoTokenFormatter.format("{codec} · {bits} · {khz} · {size}", minimal) shouldBe
                "OPUS · 48 kHz"
        }
    })
