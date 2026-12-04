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

object StreamInfoTokenFormatter {
    private const val HZ_PER_KHZ = 1_000.0
    private const val BYTES_PER_KB = 1_024.0
    private const val BYTES_PER_MB = 1_048_576.0
    private const val BYTES_PER_GB = 1_073_741_824.0
    private const val TENTHS_FACTOR = 10L

    private val EMPTY_SEPARATOR_REGEX = Regex("""(?:\s*[·|/•-]\s*){2,}""")
    private val EDGE_SEPARATOR_REGEX = Regex("""^\s*[·|/•-]\s*|\s*[·|/•-]\s*$""")

    fun format(template: String, info: AudioStreamInfo): String {
        val replacements =
            mapOf(
                "{codec}" to info.codec,
                "{khz}" to info.sampleRateHz?.let(::formatSampleRateKhz).orEmpty(),
                "{kbps}" to info.bitrateKbps?.let { "$it kbps" }.orEmpty(),
                "{bits}" to info.bitDepth?.let { "$it-bit" }.orEmpty(),
                "{size}" to info.fileSizeBytes?.let(::formatFileSize).orEmpty(),
                "{quality}" to info.quality.displayLabel,
            )

        var rendered = template
        for ([token, value] in replacements) {
            rendered = rendered.replace(token, value)
        }
        return rendered
            .replace(EMPTY_SEPARATOR_REGEX, " · ")
            .replace(EDGE_SEPARATOR_REGEX, "")
            .trim()
    }

    internal fun formatSampleRateKhz(sampleRateHz: Int): String {
        val tenths = (sampleRateHz / HZ_PER_KHZ * TENTHS_FACTOR).roundToLong()
        val whole = tenths / TENTHS_FACTOR
        val remainder = tenths % TENTHS_FACTOR
        return if (remainder == 0L) "$whole kHz" else "$whole.$remainder kHz"
    }

    internal fun formatFileSize(bytes: Long): String =
        when {
            bytes >= BYTES_PER_GB -> "${formatOneDecimal(bytes / BYTES_PER_GB)} GB"
            bytes >= BYTES_PER_MB -> "${formatOneDecimal(bytes / BYTES_PER_MB)} MB"
            bytes >= BYTES_PER_KB -> "${formatOneDecimal(bytes / BYTES_PER_KB)} KB"
            else -> "$bytes B"
        }

    private fun formatOneDecimal(value: Double): String {
        val tenths = (value * TENTHS_FACTOR).roundToLong()
        val whole = tenths / TENTHS_FACTOR
        val remainder = tenths % TENTHS_FACTOR
        return if (remainder == 0L) "$whole" else "$whole.$remainder"
    }
}
