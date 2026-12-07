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

package dev.lscythe.app.timbre.source.local

import dev.lscythe.app.timbre.extension.api.SourceAudioQuality

object AudioQualityInferrer {
    private val LosslessCodecs = setOf("FLAC", "ALAC", "WAV", "AIFF", "PCM")
    private const val HI_RES_SAMPLE_RATE_HZ = 96_000
    private const val HI_RES_BIT_DEPTH = 24
    private const val HIGH_BITRATE_KBPS = 256
    private const val MEDIUM_BITRATE_KBPS = 128

    fun infer(
        codec: String,
        sampleRateHz: Int?,
        bitDepth: Int?,
        bitrateKbps: Int?,
    ): SourceAudioQuality {
        val normalizedCodec = codec.trim().uppercase()
        return if (normalizedCodec in LosslessCodecs) {
            val isHiResSampleRate = sampleRateHz != null && sampleRateHz >= HI_RES_SAMPLE_RATE_HZ
            val isHiResBitDepth = bitDepth != null && bitDepth >= HI_RES_BIT_DEPTH
            if (isHiResSampleRate || isHiResBitDepth) {
                SourceAudioQuality.HI_RES_LOSSLESS
            } else {
                SourceAudioQuality.LOSSLESS
            }
        } else {
            when {
                bitrateKbps == null -> SourceAudioQuality.HIGH
                bitrateKbps >= HIGH_BITRATE_KBPS -> SourceAudioQuality.HIGH
                bitrateKbps >= MEDIUM_BITRATE_KBPS -> SourceAudioQuality.MEDIUM
                else -> SourceAudioQuality.LOW
            }
        }
    }
}
