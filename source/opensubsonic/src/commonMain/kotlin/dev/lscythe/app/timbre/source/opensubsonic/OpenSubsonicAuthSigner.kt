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

import kotlin.random.Random

object OpenSubsonicAuthSigner {
    const val API_VERSION: String = "1.16.1"
    const val CLIENT_NAME: String = "Timbre"
    const val RESPONSE_FORMAT: String = "json"
    private const val DEFAULT_SALT_LENGTH = 12
    private const val SALT_ALPHABET = "0123456789abcdefghijklmnopqrstuvwxyz"
    private const val HEX_DIGITS = "0123456789abcdef"
    private const val BYTE_MASK = 0xFF
    private const val HIGH_NIBBLE_SHIFT = 4
    private const val NIBBLE_MASK = 0x0F

    fun sign(
        username: String,
        password: String,
        isLegacyAuthEnabled: Boolean = false,
        saltGenerator: () -> String = ::generateSalt,
    ): Map<String, String> =
        if (isLegacyAuthEnabled) {
            linkedMapOf(
                "u" to username,
                "p" to "enc:${hexEncodeUtf8(password)}",
                "v" to API_VERSION,
                "c" to CLIENT_NAME,
                "f" to RESPONSE_FORMAT,
            )
        } else {
            val salt = saltGenerator()
            val token = Md5Hasher.hashUtf8(password + salt)
            linkedMapOf(
                "u" to username,
                "s" to salt,
                "t" to token,
                "v" to API_VERSION,
                "c" to CLIENT_NAME,
                "f" to RESPONSE_FORMAT,
            )
        }

    fun generateSalt(length: Int = DEFAULT_SALT_LENGTH): String =
        buildString(length) {
            repeat(length) {
                append(SALT_ALPHABET[Random.nextInt(SALT_ALPHABET.length)])
            }
        }

    private fun hexEncodeUtf8(value: String): String {
        val bytes = value.encodeToByteArray()
        return buildString(bytes.size * 2) {
            for (byte in bytes) {
                val unsigned = byte.toInt() and BYTE_MASK
                append(HEX_DIGITS[unsigned ushr HIGH_NIBBLE_SHIFT])
                append(HEX_DIGITS[unsigned and NIBBLE_MASK])
            }
        }
    }
}
