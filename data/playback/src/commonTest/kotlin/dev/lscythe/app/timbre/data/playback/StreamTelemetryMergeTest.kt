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

package dev.lscythe.app.timbre.data.playback

import dev.lscythe.app.timbre.core.audio.AudioEngineEvent
import dev.lscythe.app.timbre.core.model.AudioQuality
import dev.lscythe.app.timbre.core.model.AudioStreamInfo
import dev.lscythe.app.timbre.core.model.DecoderKind
import dev.lscythe.app.timbre.core.model.SourceId
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class StreamTelemetryMergeTest :
    FunSpec({
        val opusAt130 =
            AudioStreamInfo(
                codec = "OPUS",
                bitrateKbps = 130,
                quality = AudioQuality.MEDIUM,
                decoderKind = DecoderKind.PLATFORM_NATIVE,
                sourceId = SourceId("local"),
            )

        test("keeps quality steady while live VBR samples cross a bitrate threshold") {
            listOf(124, 135, 121).forEach { liveKbps ->
                val merged =
                    opusAt130.mergeTelemetry(
                        AudioEngineEvent.StreamTelemetryUpdated(liveBitrateKbps = liveKbps),
                    )

                merged.liveBitrateKbps shouldBe liveKbps
                merged.quality shouldBe AudioQuality.MEDIUM
            }
        }

        test("reclassifies quality when the average bitrate itself changes") {
            opusAt130
                .mergeTelemetry(AudioEngineEvent.StreamTelemetryUpdated(bitrateKbps = 96))
                .quality shouldBe AudioQuality.LOW
        }
    })
