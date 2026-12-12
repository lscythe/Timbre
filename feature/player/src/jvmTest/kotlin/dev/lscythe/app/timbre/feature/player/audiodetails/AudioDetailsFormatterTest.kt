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

package dev.lscythe.app.timbre.feature.player.audiodetails

import dev.lscythe.app.timbre.core.model.AudioQuality
import dev.lscythe.app.timbre.core.model.AudioStreamInfo
import dev.lscythe.app.timbre.core.model.DecoderKind
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.model.TrackSource
import dev.lscythe.app.timbre.core.ui.model.toUi
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain

class AudioDetailsFormatterTest :
    FunSpec({
        val sampleTrackUi =
            Track(
                    id = TrackId("track-1"),
                    title = "Harbour Lights",
                    artistDisplayName = "Marlowe Fen",
                    albumTitle = "Low Tide Radio",
                    durationMs = 271_000L,
                    sources =
                        listOf(
                            TrackSource(
                                sourceId = SourceId("builtin.local"),
                                providerTrackId = "1",
                                uri = "/music/Marlowe Fen/Low Tide Radio/01 Harbour Lights.flac",
                                mimeType = "audio/flac",
                            ),
                        ),
                )
                .toUi()

        val hiResFlacUi =
            AudioStreamInfo(
                    codec = "FLAC",
                    sampleRateHz = 96_000,
                    bitrateKbps = 2_534,
                    liveBitrateKbps = 2_669,
                    isVariableBitrate = true,
                    bitDepth = 24,
                    fileSizeBytes = 85_878_374L,
                    quality = AudioQuality.HI_RES_LOSSLESS,
                    decoderKind = DecoderKind.PLATFORM_NATIVE,
                    sourceId = SourceId("builtin.local"),
                    containerFormat = "FLAC",
                    channelCount = 2,
                )
                .toUi()

        test(
            "builds signal path, live VBR bitrate, guide, and copyable summary for hi-res FLAC",
        ) {
            val processed =
                AudioDetailsFormatter.buildUiModel(
                    track = sampleTrackUi,
                    stream = hiResFlacUi,
                    isBitPerfectEnabled = false,
                )
            processed.heroHeadline shouldBe "HI-RES LOSSLESS"
            processed.heroStatus shouldBe "PROCESSED · NOT BIT-PERFECT"
            processed.bitrateTitle shouldBe "BITRATE · LIVE"
            processed.bitrateValue shouldBe "2,669"
            processed.bitrateCaption shouldBe "KBPS · VARIABLE"
            processed.deliveryValue shouldBe "LOCAL"
            processed.signalPath.size shouldBe 5
            processed.signalPath[0].trailingValue shouldBe "FLAC 24/96"
            processed.signalPath[3].subtitle shouldBe "96 → 48 kHz"
            processed.guideItems.size shouldBe 3
            processed.guideItems[0].token shouldBe "FLAC"
            processed.guideItems[1].token shouldBe "24/96"
            processed.guideItems[2].token shouldBe "2,669 KBPS"
            processed.copyableSummary shouldContain "Harbour Lights · Marlowe Fen"
            processed.copyableSummary shouldContain "Sample rate: 96 kHz"
            processed.copyableSummary shouldContain "Bit depth: 24-bit"

            val bitPerfect =
                AudioDetailsFormatter.buildUiModel(
                    track = sampleTrackUi,
                    stream = hiResFlacUi,
                    isBitPerfectEnabled = true,
                )
            bitPerfect.heroStatus shouldBe "BIT-PERFECT · BYPASS"
            bitPerfect.signalPath[2].trailingValue shouldBe "BYPASS"
            bitPerfect.signalPath[3].subtitle shouldBe "Native sample rate"
            bitPerfect.signalPath[4].trailingValue shouldBe "24-bit / 96 kHz"
        }

        test("omits bit depth for lossy streams and shows rate-only token in guide") {
            val lossyUi =
                AudioStreamInfo(
                        codec = "MP3",
                        sampleRateHz = 44_100,
                        bitDepth = 16,
                        bitrateKbps = 320,
                        quality = AudioQuality.HIGH,
                        decoderKind = DecoderKind.PLATFORM_NATIVE,
                        sourceId = SourceId("builtin.local"),
                        channelCount = 2,
                    )
                    .toUi()
            val details =
                AudioDetailsFormatter.buildUiModel(
                    track = sampleTrackUi,
                    stream = lossyUi,
                    isBitPerfectEnabled = false,
                )
            details.fileSpecs.first { it.label == "Bit depth" }.value shouldBe "N/A (lossy)"
            details.guideItems[1].token shouldBe "44.1 kHz"
        }
    })
