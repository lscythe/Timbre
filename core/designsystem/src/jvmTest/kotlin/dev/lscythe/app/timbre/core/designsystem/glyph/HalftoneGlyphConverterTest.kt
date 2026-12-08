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
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldNotBeEmpty
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import kotlin.math.hypot

class HalftoneGlyphConverterTest :
    FunSpec({
        test("extracts dominant red seed color and tags center cluster as accent") {
            val size = 48
            val pixels = IntArray(size * size)
            val center = size / 2f
            for (y in 0 until size) {
                for (x in 0 until size) {
                    val dist = hypot((x - center).toDouble(), (y - center).toDouble())
                    pixels[y * size + x] =
                        when {
                            dist < 10.0 -> 0xFFE52329.toInt()
                            dist < 20.0 -> 0xFFD8D8D8.toInt()
                            else -> 0xFF141414.toInt()
                        }
                }
            }

            (val dots, val dominantColorArgb) =
                HalftoneGlyphConverter.convert(pixels, size, size, gridSize = 20)
            val dominant = dominantColorArgb.shouldNotBeNull()
            val red = dominant shr 16 and 0xFF
            val green = dominant shr 8 and 0xFF
            val blue = dominant and 0xFF
            (red > green + 60 && red > blue + 60).shouldBeTrue()

            dots.shouldNotBeEmpty()
            val accentDots = dots.filter { it.isAccent }
            accentDots.size shouldBeGreaterThan 0
            (accentDots.size <= (dots.size * 0.35f).toInt().coerceAtLeast(1)).shouldBeTrue()
            dots.forEach { (val x, val y, val radius) ->
                (x in 0f..1f && y in 0f..1f && radius > 0f).shouldBeTrue()
            }
        }

        test("produces monochrome dots and null seed color for grayscale cover") {
            val size = 32
            val pixels =
                IntArray(size * size) { idx ->
                    val shade = idx % size * 8
                    0xFF shl 24 or (shade shl 16) or (shade shl 8) or shade
                }

            (val dots, val dominantColorArgb) =
                HalftoneGlyphConverter.convert(pixels, size, size, gridSize = 10)
            dominantColorArgb.shouldBeNull()
            dots.shouldNotBeEmpty()
            dots.count { it.isAccent } shouldBe 0
        }

        test("preserves full-frame coverage for colored borders around a bright center") {
            val size = 48
            val pixels = IntArray(size * size)
            for (y in 0 until size) {
                for (x in 0 until size) {
                    pixels[y * size + x] =
                        when {
                            x in 16..31 && y in 16..31 -> 0xFF1A1A1A.toInt()
                            x in 9..38 && y in 9..38 -> 0xFFF4B942.toInt()
                            else -> 0xFFC83E2B.toInt()
                        }
                }
            }

            val pattern = HalftoneGlyphConverter.convert(pixels, size, size, gridSize = 20)
            pattern.dots.size shouldBe 20 * 20
            val minX = pattern.dots.minOf { it.x }
            val maxX = pattern.dots.maxOf { it.x }
            val minY = pattern.dots.minOf { it.y }
            val maxY = pattern.dots.maxOf { it.y }
            (minX < 0.1f && maxX > 0.9f && minY < 0.1f && maxY > 0.9f).shouldBeTrue()
        }

        test("returns empty pattern safely for invalid dimensions or uniform black") {
            HalftoneGlyphConverter.convert(IntArray(0), 0, 0).dots.shouldBeEmpty()
            val black = IntArray(16 * 16) { 0xFF000000.toInt() }
            (val dots, val dominantColorArgb) =
                HalftoneGlyphConverter.convert(black, 16, 16, gridSize = 8)
            dominantColorArgb.shouldBeNull()
            dots.shouldBeEmpty()
        }
    })
