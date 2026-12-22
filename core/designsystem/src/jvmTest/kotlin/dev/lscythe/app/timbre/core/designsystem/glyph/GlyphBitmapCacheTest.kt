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

package dev.lscythe.app.timbre.core.designsystem.glyph

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import kotlinx.collections.immutable.persistentListOf

class GlyphBitmapCacheTest :
    FunSpec({
        fun sampleKey(id: Int): GlyphBitmapKey =
            GlyphBitmapKey(
                pattern = GlyphPattern(persistentListOf(), dominantColorArgb = id),
                dotColorValue = 1UL,
                accentColorValue = 2UL,
                containerColorValue = 3UL,
                widthPx = 10,
                heightPx = 10,
            )

        test("returns null on miss and tracks byte usage on hit") {
            val cache = GlyphBitmapCache<Int>(maxBytes = 100, sizeOf = { it })
            val k1 = sampleKey(1)

            cache.get(k1).shouldBeNull()
            cache.put(k1, 40)

            cache.get(k1) shouldBe 40
            cache.currentBytes shouldBe 40
        }

        test("evicts least recently used entries when maxBytes is exceeded") {
            val cache = GlyphBitmapCache<Int>(maxBytes = 100, sizeOf = { it })
            val k1 = sampleKey(1)
            val k2 = sampleKey(2)
            val k3 = sampleKey(3)

            cache.put(k1, 40)
            cache.put(k2, 40)
            cache.get(k1) shouldBe 40
            cache.put(k3, 40)

            cache.get(k2).shouldBeNull()
            cache.get(k1) shouldBe 40
            cache.get(k3) shouldBe 40
            cache.currentBytes shouldBe 80
        }

        test("rejects entries larger than maxBytes") {
            val cache = GlyphBitmapCache<Int>(maxBytes = 100, sizeOf = { it })
            val k1 = sampleKey(1)

            cache.put(k1, 150)

            cache.get(k1).shouldBeNull()
            cache.currentBytes shouldBe 0
        }

        test("clear resets entries and currentBytes") {
            val cache = GlyphBitmapCache<Int>(maxBytes = 100, sizeOf = { it })
            val k1 = sampleKey(1)
            cache.put(k1, 60)

            cache.clear()

            cache.get(k1).shouldBeNull()
            cache.currentBytes shouldBe 0
        }
    })
