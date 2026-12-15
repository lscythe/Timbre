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

import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.common_quality_hi_res_lossless
import dev.lscythe.app.timbre.core.i18n.player_audio_details_bit_depth_lossy
import dev.lscythe.app.timbre.core.i18n.player_audio_details_bit_depth_value
import dev.lscythe.app.timbre.core.i18n.player_audio_details_bitrate_caption_variable
import dev.lscythe.app.timbre.core.i18n.player_audio_details_bitrate_live
import dev.lscythe.app.timbre.core.i18n.player_audio_details_delivery_local
import dev.lscythe.app.timbre.core.i18n.player_audio_details_native_sample_rate
import dev.lscythe.app.timbre.core.i18n.player_audio_details_spec_bit_depth
import dev.lscythe.app.timbre.core.i18n.player_audio_details_spec_line
import dev.lscythe.app.timbre.core.i18n.player_audio_details_spec_sample_rate
import dev.lscythe.app.timbre.core.i18n.player_audio_details_state_bypass
import dev.lscythe.app.timbre.core.i18n.player_audio_details_status_bit_perfect
import dev.lscythe.app.timbre.core.i18n.player_audio_details_status_resampled
import dev.lscythe.app.timbre.core.model.AudioQuality
import dev.lscythe.app.timbre.core.model.AudioStreamInfo
import dev.lscythe.app.timbre.core.model.DecoderKind
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.model.TrackSource
import dev.lscythe.app.timbre.core.ui.model.toUi
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf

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
            processed.heroHeadline shouldBe
                UiText.Resource(I18nRes.string.common_quality_hi_res_lossless)
            processed.heroStatus shouldBe
                UiText.Resource(I18nRes.string.player_audio_details_status_resampled)
            processed.bitrateTitle shouldBe
                UiText.Resource(I18nRes.string.player_audio_details_bitrate_live)
            processed.bitrateValue shouldBe "2,669"
            processed.bitrateCaption shouldBe
                UiText.Resource(I18nRes.string.player_audio_details_bitrate_caption_variable)
            processed.deliveryValue shouldBe
                UiText.Resource(I18nRes.string.player_audio_details_delivery_local)
            processed.signalPath.size shouldBe 5
            processed.signalPath[0].trailingValue shouldBe UiText.Dynamic("FLAC 24/96")
            processed.signalPath[3].subtitle shouldBe UiText.Dynamic("96 → 48 kHz")
            processed.guideItems.size shouldBe 3
            processed.guideItems[0].token shouldBe "FLAC"
            processed.guideItems[1].token shouldBe "24/96"
            processed.guideItems[2].token shouldBe "2,669 KBPS"

            val summary = processed.copyableSummary.shouldBeInstanceOf<UiText.Joined>()
            summary.separator shouldBe "\n"
            summary.parts shouldContain UiText.Dynamic("Harbour Lights · Marlowe Fen")
            summary.parts shouldContain
                UiText.Resource(
                    I18nRes.string.player_audio_details_spec_line,
                    UiText.Resource(I18nRes.string.player_audio_details_spec_sample_rate),
                    UiText.Dynamic("96 kHz"),
                )
            summary.parts shouldContain
                UiText.Resource(
                    I18nRes.string.player_audio_details_spec_line,
                    UiText.Resource(I18nRes.string.player_audio_details_spec_bit_depth),
                    UiText.Resource(I18nRes.string.player_audio_details_bit_depth_value, 24),
                )

            val bitPerfect =
                AudioDetailsFormatter.buildUiModel(
                    track = sampleTrackUi,
                    stream = hiResFlacUi,
                    isBitPerfectEnabled = true,
                )
            bitPerfect.heroStatus shouldBe
                UiText.Resource(I18nRes.string.player_audio_details_status_bit_perfect)
            bitPerfect.signalPath[2].trailingValue shouldBe
                UiText.Resource(I18nRes.string.player_audio_details_state_bypass)
            bitPerfect.signalPath[3].subtitle shouldBe
                UiText.Resource(I18nRes.string.player_audio_details_native_sample_rate)
            bitPerfect.signalPath[4].trailingValue shouldBe UiText.Dynamic("24-bit / 96 kHz")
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
            details.fileSpecs
                .first {
                    it.label == UiText.Resource(I18nRes.string.player_audio_details_spec_bit_depth)
                }
                .value shouldBe UiText.Resource(I18nRes.string.player_audio_details_bit_depth_lossy)
            details.guideItems[1].token shouldBe "44.1 kHz"
        }
    })
