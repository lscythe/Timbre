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

import dev.lscythe.app.timbre.core.model.AudioCodecCatalog
import dev.lscythe.app.timbre.extension.api.SourceAudioQuality
import dev.lscythe.app.timbre.extension.api.StreamCandidate

private const val CD_BIT_DEPTH = 16
private const val HI_RES_BIT_DEPTH = 24
private const val CD_SAMPLE_RATE_HZ = 44_100
private const val HIGH_BITRATE_KBPS = 256
private const val MEDIUM_BITRATE_KBPS = 128
private const val LOW_BITRATE_KBPS = 64

internal data class CopyQuality(
    val isLossless: Boolean,
    val bitDepth: Int = 0,
    val sampleRateHz: Int = 0,
    val bitrateKbps: Int = 0,
) : Comparable<CopyQuality> {
    override fun compareTo(other: CopyQuality): Int =
        compareValuesBy(
            this,
            other,
            CopyQuality::isLossless,
            CopyQuality::bitDepth,
            CopyQuality::sampleRateHz,
            CopyQuality::bitrateKbps,
        )
}

internal fun StreamCandidate.toCopyQuality(): CopyQuality =
    if (AudioCodecCatalog.isLosslessCodec(codec)) {
        CopyQuality(
            isLossless = true,
            bitDepth =
                bitDepth
                    ?: if (quality == SourceAudioQuality.HI_RES_LOSSLESS) {
                        HI_RES_BIT_DEPTH
                    } else {
                        CD_BIT_DEPTH
                    },
            sampleRateHz = sampleRateHz ?: CD_SAMPLE_RATE_HZ,
        )
    } else {
        CopyQuality(isLossless = false, bitrateKbps = bitrateKbps ?: quality.nominalBitrateKbps())
    }

private fun SourceAudioQuality.nominalBitrateKbps(): Int =
    when (this) {
        SourceAudioQuality.HIGH -> HIGH_BITRATE_KBPS
        SourceAudioQuality.LOW -> LOW_BITRATE_KBPS
        SourceAudioQuality.AUTO,
        SourceAudioQuality.MEDIUM,
        SourceAudioQuality.LOSSLESS,
        SourceAudioQuality.HI_RES_LOSSLESS,
        SourceAudioQuality.DOLBY_ATMOS -> MEDIUM_BITRATE_KBPS
    }
