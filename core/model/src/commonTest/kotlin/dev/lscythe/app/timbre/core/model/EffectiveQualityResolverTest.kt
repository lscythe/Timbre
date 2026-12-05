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
import io.kotest.matchers.collections.shouldNotBeIn
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.boolean
import io.kotest.property.arbitrary.enum
import io.kotest.property.checkAll

class EffectiveQualityResolverTest :
    FunSpec({
        val baseCapabilities =
            AudioDeviceCapabilities(
                nativeCodecs = setOf("audio/flac", "audio/mp4a-latm"),
                maxNativeSampleRateHz = 48_000,
                isDolbyAtmosSupported = false,
            )

        test("default streaming quality is LOSSLESS") {
            AudioQualitySettings().streamingQuality shouldBe AudioQuality.LOSSLESS
            EffectiveQualityResolver.resolve(AudioQualitySettings(), baseCapabilities) shouldBe
                AudioQuality.LOSSLESS
        }

        test("data saver caps LOSSLESS, HI_RES_LOSSLESS, and DOLBY_ATMOS to HIGH") {
            val atmosCapabilities = baseCapabilities.copy(isDolbyAtmosSupported = true)

            listOf(AudioQuality.LOSSLESS, AudioQuality.HI_RES_LOSSLESS, AudioQuality.DOLBY_ATMOS)
                .forEach { quality ->
                    val settings =
                        AudioQualitySettings(
                            streamingQuality = quality,
                            isDataSaverEnabled = true,
                        )
                    EffectiveQualityResolver.resolve(settings, atmosCapabilities) shouldBe
                        AudioQuality.HIGH
                }
        }

        test("data saver preserves AUTO, LOW, MEDIUM, and HIGH") {
            listOf(AudioQuality.AUTO, AudioQuality.LOW, AudioQuality.MEDIUM, AudioQuality.HIGH)
                .forEach { quality ->
                    val settings =
                        AudioQualitySettings(
                            streamingQuality = quality,
                            isDataSaverEnabled = true,
                        )
                    EffectiveQualityResolver.resolve(settings, baseCapabilities) shouldBe quality
                }
        }

        test("Dolby Atmos is only requested when the device supports it") {
            val atmosRequested = AudioQualitySettings(streamingQuality = AudioQuality.DOLBY_ATMOS)

            EffectiveQualityResolver.resolve(atmosRequested, baseCapabilities) shouldBe
                AudioQuality.LOSSLESS

            val supported = baseCapabilities.copy(isDolbyAtmosSupported = true)
            EffectiveQualityResolver.resolve(atmosRequested, supported) shouldBe
                AudioQuality.DOLBY_ATMOS
        }

        test("data saver never resolves to lossless, hi-res, or Dolby Atmos") {
            val bannedUnderDataSaver =
                setOf(
                    AudioQuality.LOSSLESS,
                    AudioQuality.HI_RES_LOSSLESS,
                    AudioQuality.DOLBY_ATMOS,
                )

            checkAll(Arb.enum<AudioQuality>(), Arb.boolean(), Arb.boolean()) {
                quality,
                preferAtmos,
                supportsAtmos ->
                val settings =
                    AudioQualitySettings(
                        streamingQuality = quality,
                        isDataSaverEnabled = true,
                        isDolbyAtmosPreferred = preferAtmos,
                    )
                val caps = baseCapabilities.copy(isDolbyAtmosSupported = supportsAtmos)
                val resolved = EffectiveQualityResolver.resolve(settings, caps)
                resolved shouldNotBeIn bannedUnderDataSaver
            }
        }
    })
