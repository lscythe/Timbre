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

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import java.security.MessageDigest

class Md5HasherTest :
    FunSpec({
        test("matches RFC 1321 test vectors") {
            Md5Hasher.hashUtf8("") shouldBe "d41d8cd98f00b204e9800998ecf8427e"
            Md5Hasher.hashUtf8("a") shouldBe "0cc175b9c0f1b6a831c399e269772661"
            Md5Hasher.hashUtf8("abc") shouldBe "900150983cd24fb0d6963f7d28e17f72"
            Md5Hasher.hashUtf8("message digest") shouldBe "f96b697d7cb7938d525a2f31aaf161d0"
            Md5Hasher.hashUtf8("abcdefghijklmnopqrstuvwxyz") shouldBe
                "c3fcd3d76192e4007dfb496cca67e13b"
            Md5Hasher.hashUtf8(
                "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789",
            ) shouldBe "d174ab98d277d9f5a5611c2c9f419d9f"
            Md5Hasher.hashUtf8(
                "12345678901234567890123456789012345678901234567890123456789012345678901234567890",
            ) shouldBe "57edf4a22be3c955ac49da2e2107b67a"
        }

        test("matches Subsonic authentication spec vector") {
            Md5Hasher.hashUtf8("sesame" + "c19b2d") shouldBe "26719a1196d2a940705a59634eb18eab"
        }

        test("matches JDK MessageDigest across padding boundaries and UTF-8 bytes") {
            val samples =
                listOf(
                    "a".repeat(55),
                    "a".repeat(56),
                    "a".repeat(63),
                    "a".repeat(64),
                    "a".repeat(65),
                    "a".repeat(120),
                    "pässwörd🎵salt",
                )
            samples.forEach { sample ->
                val expected =
                    MessageDigest.getInstance("MD5")
                        .digest(sample.encodeToByteArray())
                        .joinToString(separator = "") { byte -> "%02x".format(byte) }
                Md5Hasher.hashUtf8(sample) shouldBe expected
            }
        }
    })
