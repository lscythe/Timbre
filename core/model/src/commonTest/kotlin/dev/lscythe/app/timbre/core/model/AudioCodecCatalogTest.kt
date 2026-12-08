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

class AudioCodecCatalogTest :
    FunSpec({
        test("classifies anything strictly above CD quality 16/44.1 as hi-res lossless") {
            AudioCodecCatalog.classifyQuality("FLAC", 44_100, 16, 950) shouldBe
                AudioQuality.LOSSLESS
            AudioCodecCatalog.classifyQuality("ALAC", 48_000, 16, 1_100) shouldBe
                AudioQuality.HI_RES_LOSSLESS
            AudioCodecCatalog.classifyQuality("FLAC", 44_100, 24, 1_600) shouldBe
                AudioQuality.HI_RES_LOSSLESS
            AudioCodecCatalog.classifyQuality("FLAC", 96_000, 24, 2_534) shouldBe
                AudioQuality.HI_RES_LOSSLESS
        }

        test("samples live bitrate for codecs that can vary, including VBR MP3 and AAC") {
            listOf("FLAC", "OPUS", "VORBIS", "MP3", "AAC", "mp3").forEach { codec ->
                AudioCodecCatalog.shouldSampleLiveBitrate(codec) shouldBe true
            }
            listOf("WAV", "AIFF", "PCM").forEach { codec ->
                AudioCodecCatalog.shouldSampleLiveBitrate(codec) shouldBe false
            }
            AudioCodecCatalog.isVariableBitrateCodec("MP3") shouldBe false
        }

        test("treats lossy codecs as having no real bit depth") {
            AudioCodecCatalog.effectiveBitDepth("FLAC", 24) shouldBe 24
            AudioCodecCatalog.effectiveBitDepth("ALAC", 16) shouldBe 16
            AudioCodecCatalog.effectiveBitDepth("MP3", 16) shouldBe null
            AudioCodecCatalog.effectiveBitDepth("AAC", 24) shouldBe null
            AudioCodecCatalog.effectiveBitDepth("OPUS", 16) shouldBe null
        }

        test("formats lossless chip label with codec, bit depth/sample rate, and formatted kbps") {
            val stream =
                AudioStreamInfo(
                    codec = "FLAC",
                    sampleRateHz = 96_000,
                    bitDepth = 24,
                    bitrateKbps = 2_534,
                    quality = AudioQuality.HI_RES_LOSSLESS,
                    decoderKind = DecoderKind.PLATFORM_NATIVE,
                    sourceId = SourceId("builtin.local"),
                )
            AudioCodecCatalog.formatChipLabel(stream) shouldBe "FLAC · 24/96 · 2,534 KBPS"
            AudioCodecCatalog.formatCompactSummary(stream) shouldBe "FLAC 24/96"
        }

        test("formats lossy chip label with rate only and prefers live bitrate when present") {
            val stream =
                AudioStreamInfo(
                    codec = "MP3",
                    sampleRateHz = 44_100,
                    bitDepth = 16,
                    bitrateKbps = 256,
                    liveBitrateKbps = 320,
                    quality = AudioQuality.HIGH,
                    decoderKind = DecoderKind.PLATFORM_NATIVE,
                    sourceId = SourceId("builtin.local"),
                )
            AudioCodecCatalog.formatChipLabel(stream) shouldBe "MP3 · 44.1 KHZ · 320 KBPS"
            AudioCodecCatalog.formatCompactSummary(stream) shouldBe "MP3 44.1 KHZ"
        }
    })
