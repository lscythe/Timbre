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

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem

class SourceFormatTelemetryTest :
    FunSpec({
        test("reports uncompressed PCM depth and its exact bitrate") {
            AudioFormat(96_000f, 24, 2, true, false).toSourceTelemetryEvent() shouldBe
                AudioEngineEvent.StreamTelemetryUpdated(
                    sampleRateHz = 96_000,
                    bitDepth = 24,
                    channelCount = 2,
                    bitrateKbps = 4_608,
                )
        }

        test("keeps a compressed source's depth but leaves its bitrate to the scanner") {
            val flac =
                AudioFormat(
                    AudioFormat.Encoding("FLAC"),
                    96_000f,
                    24,
                    2,
                    AudioSystem.NOT_SPECIFIED,
                    AudioSystem.NOT_SPECIFIED.toFloat(),
                    false,
                )

            flac.toSourceTelemetryEvent() shouldBe
                AudioEngineEvent.StreamTelemetryUpdated(
                    sampleRateHz = 96_000,
                    bitDepth = 24,
                    channelCount = 2,
                    bitrateKbps = null,
                )
        }

        test("omits depth and bitrate when a lossy source does not specify them") {
            val mp3 =
                AudioFormat(
                    AudioFormat.Encoding("MPEG1L3"),
                    44_100f,
                    AudioSystem.NOT_SPECIFIED,
                    2,
                    AudioSystem.NOT_SPECIFIED,
                    AudioSystem.NOT_SPECIFIED.toFloat(),
                    false,
                )

            mp3.toSourceTelemetryEvent() shouldBe
                AudioEngineEvent.StreamTelemetryUpdated(
                    sampleRateHz = 44_100,
                    bitDepth = null,
                    channelCount = 2,
                    bitrateKbps = null,
                )
        }
    })
