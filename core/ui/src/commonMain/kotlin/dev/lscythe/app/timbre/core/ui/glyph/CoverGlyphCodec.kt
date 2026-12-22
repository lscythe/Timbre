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

package dev.lscythe.app.timbre.core.ui.glyph

import dev.lscythe.app.timbre.core.designsystem.glyph.GlyphDot
import dev.lscythe.app.timbre.core.designsystem.glyph.GlyphPattern
import kotlinx.collections.immutable.toImmutableList

private const val MAGIC = 0x54474C50
private const val VERSION: Byte = 1
private const val HEADER_SIZE_BYTES = 14
private const val DOT_SIZE_BYTES = 13
private const val FLAG_FALSE: Byte = 0
private const val FLAG_TRUE: Byte = 1
private const val BYTE_MASK = 0xFF
private const val SHIFT_24 = 24
private const val SHIFT_16 = 16
private const val SHIFT_8 = 8
private const val OFFSET_VERSION = 4
private const val OFFSET_DOMINANT_FLAG = 5
private const val OFFSET_DOMINANT_COLOR = 6
private const val OFFSET_DOT_COUNT = 10
private const val DOT_OFFSET_Y = 4
private const val DOT_OFFSET_RADIUS = 8
private const val DOT_OFFSET_ACCENT = 12
private const val INT_BYTE_1 = 1
private const val INT_BYTE_2 = 2
private const val INT_BYTE_3 = 3

internal object CoverGlyphCodec {
    fun encode(pattern: GlyphPattern): ByteArray {
        val dotCount = pattern.dots.size
        val result = ByteArray(HEADER_SIZE_BYTES + dotCount * DOT_SIZE_BYTES)
        writeIntTo(result, 0, MAGIC)
        result[OFFSET_VERSION] = VERSION
        val dominant = pattern.dominantColorArgb
        result[OFFSET_DOMINANT_FLAG] = if (dominant != null) FLAG_TRUE else FLAG_FALSE
        writeIntTo(result, OFFSET_DOMINANT_COLOR, dominant ?: 0)
        writeIntTo(result, OFFSET_DOT_COUNT, dotCount)
        var offset = HEADER_SIZE_BYTES
        for (dot in pattern.dots) {
            writeIntTo(result, offset, dot.x.toBits())
            writeIntTo(result, offset + DOT_OFFSET_Y, dot.y.toBits())
            writeIntTo(result, offset + DOT_OFFSET_RADIUS, dot.radius.toBits())
            result[offset + DOT_OFFSET_ACCENT] = if (dot.isAccent) FLAG_TRUE else FLAG_FALSE
            offset += DOT_SIZE_BYTES
        }
        return result
    }

    fun decode(bytes: ByteArray): GlyphPattern? {
        if (!hasValidHeader(bytes)) return null
        val hasDominantByte = bytes[OFFSET_DOMINANT_FLAG]
        val dominantRaw = readIntFrom(bytes, OFFSET_DOMINANT_COLOR)
        val dotCount = readIntFrom(bytes, OFFSET_DOT_COUNT)
        val dots = decodeDots(bytes, dotCount) ?: return null
        return GlyphPattern(
            dots = dots.toImmutableList(),
            dominantColorArgb = if (hasDominantByte == FLAG_TRUE) dominantRaw else null,
        )
    }

    private fun hasValidHeader(bytes: ByteArray): Boolean {
        if (bytes.size < HEADER_SIZE_BYTES) return false
        val hasValidMagicAndVersion =
            readIntFrom(bytes, 0) == MAGIC && bytes[OFFSET_VERSION] == VERSION
        val hasDominantByte = bytes[OFFSET_DOMINANT_FLAG]
        return hasValidMagicAndVersion &&
            (hasDominantByte == FLAG_FALSE || hasDominantByte == FLAG_TRUE)
    }

    private fun decodeDots(bytes: ByteArray, dotCount: Int): List<GlyphDot>? {
        if (dotCount < 0) return null
        val expectedSize = HEADER_SIZE_BYTES.toLong() + dotCount.toLong() * DOT_SIZE_BYTES.toLong()
        if (bytes.size.toLong() != expectedSize) return null
        val dots = ArrayList<GlyphDot>(dotCount)
        var offset = HEADER_SIZE_BYTES
        repeat(dotCount) {
            val accentByte = bytes[offset + DOT_OFFSET_ACCENT]
            if (accentByte != FLAG_FALSE && accentByte != FLAG_TRUE) return null
            dots.add(
                GlyphDot(
                    x = Float.fromBits(readIntFrom(bytes, offset)),
                    y = Float.fromBits(readIntFrom(bytes, offset + DOT_OFFSET_Y)),
                    radius = Float.fromBits(readIntFrom(bytes, offset + DOT_OFFSET_RADIUS)),
                    isAccent = accentByte == FLAG_TRUE,
                ),
            )
            offset += DOT_SIZE_BYTES
        }
        return dots
    }
}

private fun writeIntTo(target: ByteArray, offset: Int, value: Int) {
    target[offset] = (value ushr SHIFT_24).toByte()
    target[offset + INT_BYTE_1] = (value ushr SHIFT_16).toByte()
    target[offset + INT_BYTE_2] = (value ushr SHIFT_8).toByte()
    target[offset + INT_BYTE_3] = value.toByte()
}

private fun readIntFrom(source: ByteArray, offset: Int): Int {
    val b0 = source[offset].toInt() and BYTE_MASK
    val b1 = source[offset + INT_BYTE_1].toInt() and BYTE_MASK
    val b2 = source[offset + INT_BYTE_2].toInt() and BYTE_MASK
    val b3 = source[offset + INT_BYTE_3].toInt() and BYTE_MASK
    return b0 shl SHIFT_24 or (b1 shl SHIFT_16) or (b2 shl SHIFT_8) or b3
}
