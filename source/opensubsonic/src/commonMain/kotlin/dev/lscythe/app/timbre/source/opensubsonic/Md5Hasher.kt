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

package dev.lscythe.app.timbre.source.opensubsonic

/** Pure-Kotlin RFC 1321 MD5 implementation for Subsonic token authentication. */
object Md5Hasher {
    private const val BLOCK_SIZE_BYTES = 64
    private const val LENGTH_FIELD_BYTES = 8
    private const val PADDED_MODULO_TARGET = 56
    private const val WORD_COUNT = 16
    private const val ROUND_COUNT = 64
    private const val STEPS_PER_ROUND = 16
    private const val BYTES_PER_INT = 4
    private const val BITS_PER_BYTE = 8
    private const val BYTE_MASK = 0xFF
    private const val HIGH_NIBBLE_SHIFT = 4
    private const val NIBBLE_MASK = 0x0F
    private const val PAD_SENTINEL: Byte = 0x80.toByte()
    private const val ROUND_1_MULTIPLIER = 5
    private const val ROUND_2_MULTIPLIER = 3
    private const val ROUND_2_OFFSET = 5
    private const val ROUND_3_MULTIPLIER = 7
    private const val STATE_WORDS = 4
    private const val HEX_DIGEST_LENGTH = 32
    private const val HEX_DIGITS = "0123456789abcdef"

    private const val INIT_A = 0x67452301
    private const val INIT_B = 0xefcdab89.toInt()
    private const val INIT_C = 0x98badcfe.toInt()
    private const val INIT_D = 0x10325476

    private val ShiftAmounts =
        intArrayOf(
            7,
            12,
            17,
            22,
            7,
            12,
            17,
            22,
            7,
            12,
            17,
            22,
            7,
            12,
            17,
            22,
            5,
            9,
            14,
            20,
            5,
            9,
            14,
            20,
            5,
            9,
            14,
            20,
            5,
            9,
            14,
            20,
            4,
            11,
            16,
            23,
            4,
            11,
            16,
            23,
            4,
            11,
            16,
            23,
            4,
            11,
            16,
            23,
            6,
            10,
            15,
            21,
            6,
            10,
            15,
            21,
            6,
            10,
            15,
            21,
            6,
            10,
            15,
            21,
        )

    private val RoundConstants =
        intArrayOf(
            0xd76aa478.toInt(),
            0xe8c7b756.toInt(),
            0x242070db,
            0xc1bdceee.toInt(),
            0xf57c0faf.toInt(),
            0x4787c62a,
            0xa8304613.toInt(),
            0xfd469501.toInt(),
            0x698098d8,
            0x8b44f7af.toInt(),
            0xffff5bb1.toInt(),
            0x895cd7be.toInt(),
            0x6b901122,
            0xfd987193.toInt(),
            0xa679438e.toInt(),
            0x49b40821,
            0xf61e2562.toInt(),
            0xc040b340.toInt(),
            0x265e5a51,
            0xe9b6c7aa.toInt(),
            0xd62f105d.toInt(),
            0x02441453,
            0xd8a1e681.toInt(),
            0xe7d3fbc8.toInt(),
            0x21e1cde6,
            0xc33707d6.toInt(),
            0xf4d50d87.toInt(),
            0x455a14ed,
            0xa9e3e905.toInt(),
            0xfcefa3f8.toInt(),
            0x676f02d9,
            0x8d2a4c8a.toInt(),
            0xfffa3942.toInt(),
            0x8771f681.toInt(),
            0x6d9d6122,
            0xfde5380c.toInt(),
            0xa4beea44.toInt(),
            0x4bdecfa9,
            0xf6bb4b60.toInt(),
            0xbebfbc70.toInt(),
            0x289b7ec6,
            0xeaa127fa.toInt(),
            0xd4ef3085.toInt(),
            0x04881d05,
            0xd9d4d039.toInt(),
            0xe6db99e5.toInt(),
            0x1fa27cf8,
            0xc4ac5665.toInt(),
            0xf4292244.toInt(),
            0x432aff97,
            0xab9423a7.toInt(),
            0xfc93a039.toInt(),
            0x655b59c3,
            0x8f0ccc92.toInt(),
            0xffeff47d.toInt(),
            0x85845dd1.toInt(),
            0x6fa87e4f,
            0xfe2ce6e0.toInt(),
            0xa3014314.toInt(),
            0x4e0811a1,
            0xf7537e82.toInt(),
            0xbd3af235.toInt(),
            0x2ad7d2bb,
            0xeb86d391.toInt(),
        )

    fun hashUtf8(input: String): String = hash(input.encodeToByteArray())

    fun hash(input: ByteArray): String {
        val padded = padMessage(input)
        val state = intArrayOf(INIT_A, INIT_B, INIT_C, INIT_D)
        var offset = 0
        while (offset < padded.size) {
            processBlock(padded, offset, state)
            offset += BLOCK_SIZE_BYTES
        }
        return formatDigest(state)
    }

    private fun padMessage(input: ByteArray): ByteArray {
        val remainder = input.size % BLOCK_SIZE_BYTES
        val paddingLength =
            if (remainder < PADDED_MODULO_TARGET) {
                PADDED_MODULO_TARGET - remainder
            } else {
                BLOCK_SIZE_BYTES + PADDED_MODULO_TARGET - remainder
            }
        val padded = ByteArray(input.size + paddingLength + LENGTH_FIELD_BYTES)
        input.copyInto(padded)
        padded[input.size] = PAD_SENTINEL

        val bitLength = input.size.toLong() * BITS_PER_BYTE
        val lengthOffset = padded.size - LENGTH_FIELD_BYTES
        for (index in 0..<LENGTH_FIELD_BYTES) {
            val shift = index * BITS_PER_BYTE
            padded[lengthOffset + index] = (bitLength ushr shift and BYTE_MASK.toLong()).toByte()
        }
        return padded
    }

    private fun processBlock(block: ByteArray, offset: Int, state: IntArray) {
        val words =
            IntArray(WORD_COUNT) { wordIndex ->
                readIntLe(block, offset + wordIndex * BYTES_PER_INT)
            }
        var a = state[0]
        var b = state[1]
        var c = state[2]
        var d = state[STATE_WORDS - 1]

        for (step in 0..<ROUND_COUNT) {
            val round = step / STEPS_PER_ROUND
            val f = roundFunction(round, b, c, d)
            val wordIndex = messageIndex(round, step)
            val sum = a + f + RoundConstants[step] + words[wordIndex]
            val rotated = sum.rotateLeft(ShiftAmounts[step])
            val nextA = d
            d = c
            c = b
            b += rotated
            a = nextA
        }

        state[0] += a
        state[1] += b
        state[2] += c
        state[STATE_WORDS - 1] += d
    }

    private fun roundFunction(round: Int, b: Int, c: Int, d: Int): Int =
        when (round) {
            0 -> b and c or (b.inv() and d)
            1 -> d and b or (d.inv() and c)
            2 -> b xor c xor d
            else -> c xor (b or d.inv())
        }

    private fun messageIndex(round: Int, step: Int): Int =
        when (round) {
            0 -> step
            1 -> (ROUND_1_MULTIPLIER * step + 1) % WORD_COUNT
            2 -> (ROUND_2_MULTIPLIER * step + ROUND_2_OFFSET) % WORD_COUNT
            else -> ROUND_3_MULTIPLIER * step % WORD_COUNT
        }

    private fun readIntLe(bytes: ByteArray, offset: Int): Int {
        var result = 0
        for (byteIndex in 0..<BYTES_PER_INT) {
            val unsigned = bytes[offset + byteIndex].toInt() and BYTE_MASK
            result = result or (unsigned shl byteIndex * BITS_PER_BYTE)
        }
        return result
    }

    private fun formatDigest(state: IntArray): String =
        buildString(HEX_DIGEST_LENGTH) {
            for (word in state) {
                for (byteIndex in 0..<BYTES_PER_INT) {
                    val value = word ushr byteIndex * BITS_PER_BYTE and BYTE_MASK
                    append(HEX_DIGITS[value ushr HIGH_NIBBLE_SHIFT])
                    append(HEX_DIGITS[value and NIBBLE_MASK])
                }
            }
        }
}
