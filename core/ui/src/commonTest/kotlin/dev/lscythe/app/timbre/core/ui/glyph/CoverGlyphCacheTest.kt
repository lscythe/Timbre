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

import dev.lscythe.app.timbre.core.designsystem.glyph.GlyphPattern
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import kotlinx.collections.immutable.persistentListOf

class CoverGlyphCacheTest :
    FunSpec({
        test("stores, retrieves, and evicts least-recently-used entries beyond capacity") {
            val cache = CoverGlyphCache(maxEntries = 2)
            val p1 = GlyphPattern(persistentListOf(), dominantColorArgb = 0xFF112233.toInt())
            val p2 = GlyphPattern(persistentListOf(), dominantColorArgb = 0xFF445566.toInt())
            val p3 = GlyphPattern(persistentListOf(), dominantColorArgb = 0xFF778899.toInt())

            val k1 = CoverGlyphKey("uri://1", 22)
            val k2 = CoverGlyphKey("uri://2", 22)
            val k3 = CoverGlyphKey("uri://3", 22)

            cache.put(k1, p1)
            cache.put(k2, p2)
            cache.get(k1) shouldBe p1
            cache.put(k3, p3)

            cache.get(k2).shouldBeNull()
            cache.get(k1) shouldBe p1
            cache.get(k3) shouldBe p3
        }
    })
