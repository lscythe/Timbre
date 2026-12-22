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

package dev.lscythe.app.timbre.core.ui.artwork

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe

class TimbreArtworkCacheTest :
    FunSpec({
        test("snaps decode sizes into canonical buckets and preserves larger sizes") {
            normalizeArtworkDecodeSizePx(48) shouldBe 160
            normalizeArtworkDecodeSizePx(96) shouldBe 160
            normalizeArtworkDecodeSizePx(128) shouldBe 160
            normalizeArtworkDecodeSizePx(144) shouldBe 160
            normalizeArtworkDecodeSizePx(160) shouldBe 160
            normalizeArtworkDecodeSizePx(192) shouldBe 384
            normalizeArtworkDecodeSizePx(256) shouldBe 384
            normalizeArtworkDecodeSizePx(384) shouldBe 384
            normalizeArtworkDecodeSizePx(420) shouldBe 512
            normalizeArtworkDecodeSizePx(512) shouldBe 512
            normalizeArtworkDecodeSizePx(768) shouldBe 768
        }

        test("orders fallback cache keys largest first excluding the target bucket") {
            fallbackCacheKeysFor("uri://cover", 160) shouldContainExactly
                listOf("uri://cover_512", "uri://cover_384")
            fallbackCacheKeysFor("uri://cover", 384) shouldContainExactly
                listOf("uri://cover_512", "uri://cover_160")
            fallbackCacheKeysFor("uri://cover", 512) shouldContainExactly
                listOf("uri://cover_384", "uri://cover_160")
            fallbackCacheKeysFor("uri://cover", 768) shouldContainExactly
                listOf("uri://cover_512", "uri://cover_384", "uri://cover_160")
        }
    })
