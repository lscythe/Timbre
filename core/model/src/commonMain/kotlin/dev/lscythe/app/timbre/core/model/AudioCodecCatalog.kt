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

import kotlin.math.roundToLong

/**
 * Pure domain rules classifying audio codecs, lossless vs. lossy bit-depth semantics, hi-res
 * thresholds (anything above CD quality 16-bit / 44.1 kHz), and canonical stream labels.
 */
object AudioCodecCatalog {
    private val LosslessCodecs: Set<String> = setOf("FLAC", "ALAC", "WAV", "AIFF", "PCM", "DSD")
    private val VariableBitrateCodecs: Set<String> = setOf("FLAC", "OPUS", "VORBIS")
    private val MaybeVariableBitrateCodecs: Set<String> = setOf("MP3", "AAC")
    private const val CD_BIT_DEPTH = 16
    private const val CD_SAMPLE_RATE_HZ = 44_100
    private const val HIGH_BITRATE_KBPS = 256
    private const val MEDIUM_BITRATE_KBPS = 128
    private const val HZ_PER_KHZ = 1_000.0
    private const val TENTHS_FACTOR = 10L
    private const val THOUSANDS_GROUP_SIZE = 3

    fun isLosslessCodec(codec: String): Boolean = codec.trim().uppercase() in LosslessCodecs

    fun isVariableBitrateCodec(codec: String): Boolean =
        codec.trim().uppercase() in VariableBitrateCodecs

    /** MP3 and AAC may be encoded either way, so only a live measurement can tell. */
    fun shouldSampleLiveBitrate(codec: String): Boolean =
        codec.trim().uppercase().let { normalized ->
            normalized in VariableBitrateCodecs || normalized in MaybeVariableBitrateCodecs
        }

    /**
     * Lossy codecs have no real sample bit depth; only lossless formats carry a meaningful bit
     * depth.
     */
    fun effectiveBitDepth(codec: String, rawBitDepth: Int?): Int? {
        if (!isLosslessCodec(codec)) return null
        return rawBitDepth?.takeIf { depth -> depth > 0 }
    }

    /** Returns `true` when [codec] is lossless and exceeds CD quality (`16-bit / 44.1 kHz`). */
    fun isHiRes(codec: String, sampleRateHz: Int?, bitDepth: Int?): Boolean {
        if (!isLosslessCodec(codec)) return false
        val isAboveCdRate = sampleRateHz != null && sampleRateHz > CD_SAMPLE_RATE_HZ
        val isAboveCdDepth = bitDepth != null && bitDepth > CD_BIT_DEPTH
        return isAboveCdRate || isAboveCdDepth
    }

    fun classifyQuality(
        codec: String,
        sampleRateHz: Int?,
        bitDepth: Int?,
        bitrateKbps: Int?,
    ): AudioQuality =
        if (isLosslessCodec(codec)) {
            if (isHiRes(codec, sampleRateHz, bitDepth)) {
                AudioQuality.HI_RES_LOSSLESS
            } else {
                AudioQuality.LOSSLESS
            }
        } else {
            when {
                bitrateKbps == null || bitrateKbps >= HIGH_BITRATE_KBPS -> AudioQuality.HIGH
                bitrateKbps >= MEDIUM_BITRATE_KBPS -> AudioQuality.MEDIUM
                else -> AudioQuality.LOW
            }
        }

    /**
     * Formats the Now Playing pill chip label.
     * - Lossless: `FLAC · 24/96 · 2,534 KBPS` (omits missing segments cleanly)
     * - Lossy: `MP3 · 44.1 KHZ · 320 KBPS` (omits bit depth)
     */
    fun formatChipLabel(info: AudioStreamInfo): String {
        val codec = info.codec.trim().uppercase()
        if (codec.isEmpty()) return ""
        val parts = mutableListOf(codec)
        val depth = info.effectiveBitDepth
        val rateHz = info.sampleRateHz?.takeIf { it > 0 }
        when {
            depth != null && rateHz != null -> parts += "$depth/${formatKhzNumber(rateHz)}"
            rateHz != null -> parts += "${formatKhzNumber(rateHz)} KHZ"
            depth != null -> parts += "$depth-BIT"
        }
        val bitrate = info.activeBitrateKbps?.takeIf { it > 0 }
        if (bitrate != null) {
            parts += "${formatWithThousands(bitrate)} KBPS"
        }
        return parts.joinToString(separator = " · ")
    }

    /**
     * Formats a compact stream summary for Options rows and signal-path headers.
     * - Lossless: `FLAC 24/96`
     * - Lossy: `MP3 44.1 KHZ` or `MP3 320K`
     */
    fun formatCompactSummary(info: AudioStreamInfo): String {
        val codec = info.codec.trim().uppercase()
        if (codec.isEmpty()) return ""
        val depth = info.effectiveBitDepth
        val rateHz = info.sampleRateHz?.takeIf { it > 0 }
        val bitrate = info.activeBitrateKbps?.takeIf { it > 0 }
        return when {
            depth != null && rateHz != null -> "$codec $depth/${formatKhzNumber(rateHz)}"
            rateHz != null -> "$codec ${formatKhzNumber(rateHz)} KHZ"
            bitrate != null -> "$codec ${bitrate}K"
            else -> codec
        }
    }

    fun formatKhzNumber(sampleRateHz: Int): String {
        val tenths = (sampleRateHz / HZ_PER_KHZ * TENTHS_FACTOR).roundToLong()
        val whole = tenths / TENTHS_FACTOR
        val remainder = tenths % TENTHS_FACTOR
        return if (remainder == 0L) "$whole" else "$whole.$remainder"
    }

    fun formatWithThousands(value: Int): String {
        val digits = value.toString()
        if (digits.length <= THOUSANDS_GROUP_SIZE) return digits
        val builder = StringBuilder(digits.length + digits.length / THOUSANDS_GROUP_SIZE)
        digits.forEachIndexed { index, ch ->
            if (index > 0 && (digits.length - index) % THOUSANDS_GROUP_SIZE == 0) {
                builder.append(',')
            }
            builder.append(ch)
        }
        return builder.toString()
    }
}
