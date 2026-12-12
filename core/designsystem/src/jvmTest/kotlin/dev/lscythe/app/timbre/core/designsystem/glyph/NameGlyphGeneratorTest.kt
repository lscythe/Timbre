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
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.collections.shouldNotBeEmpty
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe

class NameGlyphGeneratorTest :
    FunSpec({
        test("produces identical patterns for normalized equivalent seeds") {
            val first = NameGlyphGenerator.generate("Low Tide Radio")
            val second = NameGlyphGenerator.generate("  low tide radio  ")
            first shouldBe second
            first.dominantColorArgb shouldBe null
        }

        test("produces distinct patterns for different names") {
            val a = NameGlyphGenerator.generate("Harbour Lights")
            val b = NameGlyphGenerator.generate("Night Ferry")
            a shouldNotBe b
        }

        test("handles blank and unicode seeds deterministically") {
            val blankA = NameGlyphGenerator.generate("")
            val blankB = NameGlyphGenerator.generate("   ")
            blankA shouldBe blankB
            blankA.dots.shouldNotBeEmpty()

            val unicode = NameGlyphGenerator.generate("東京ミッドナイト 🎵")
            unicode.dots.shouldNotBeEmpty()
        }

        test("every family produces bounded dots with exactly one accent dot") {
            GlyphFamily.entries.forEach { family ->
                val pattern = NameGlyphGenerator.generate("Marlowe Fen", family = family)
                pattern.dots.shouldNotBeEmpty()
                pattern.dots.count { it.isAccent } shouldBe 1
                pattern.dots.forEach { (val x, val y, val radius) ->
                    radius shouldBeGreaterThan 0f
                    (x - radius >= 0f && x + radius <= 1f).shouldBeTrue()
                    (y - radius >= 0f && y + radius <= 1f).shouldBeTrue()
                }
            }
        }

        test("reaches all eight glyph families across varied seeds") {
            val familiesSeen =
                (0 until 128)
                    .map { index -> NameGlyphGenerator.selectFamily("entity-seed-$index") }
                    .toSet()
            familiesSeen shouldBe GlyphFamily.entries.toSet()
        }
    })
