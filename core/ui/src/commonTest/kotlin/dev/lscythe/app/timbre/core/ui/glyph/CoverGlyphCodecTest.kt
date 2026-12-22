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
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import kotlinx.collections.immutable.persistentListOf

class CoverGlyphCodecTest :
    FunSpec({
        test("round trips pattern with dominant color") {
            val pattern =
                GlyphPattern(
                    dots =
                        persistentListOf(
                            GlyphDot(x = 0.1f, y = 0.2f, radius = 0.03f, isAccent = true),
                            GlyphDot(x = 0.75f, y = 0.5f, radius = 0.04f, isAccent = false),
                        ),
                    dominantColorArgb = 0xFF336699.toInt(),
                )

            val encoded = CoverGlyphCodec.encode(pattern)
            CoverGlyphCodec.decode(encoded) shouldBe pattern
        }

        test("round trips pattern without dominant color") {
            val pattern =
                GlyphPattern(
                    dots =
                        persistentListOf(
                            GlyphDot(x = 0.25f, y = 0.8f, radius = 0.02f, isAccent = false),
                        ),
                    dominantColorArgb = null,
                )

            val encoded = CoverGlyphCodec.encode(pattern)
            CoverGlyphCodec.decode(encoded) shouldBe pattern
        }

        test("round trips empty pattern") {
            val pattern = GlyphPattern(dots = persistentListOf(), dominantColorArgb = null)

            val encoded = CoverGlyphCodec.encode(pattern)
            CoverGlyphCodec.decode(encoded) shouldBe pattern
        }

        test("returns null for invalid magic bytes") {
            val encoded = CoverGlyphCodec.encode(GlyphPattern(persistentListOf()))
            encoded[0] = (encoded[0].toInt() xor 0xFF).toByte()

            CoverGlyphCodec.decode(encoded).shouldBeNull()
        }

        test("returns null for wrong version byte") {
            val encoded = CoverGlyphCodec.encode(GlyphPattern(persistentListOf()))
            encoded[4] = 99

            CoverGlyphCodec.decode(encoded).shouldBeNull()
        }

        test("returns null for truncated bytes") {
            val pattern =
                GlyphPattern(
                    dots =
                        persistentListOf(
                            GlyphDot(x = 0.1f, y = 0.2f, radius = 0.03f, isAccent = true),
                        ),
                )
            val encoded = CoverGlyphCodec.encode(pattern)
            val truncated = encoded.copyOf(encoded.size - 1)

            CoverGlyphCodec.decode(truncated).shouldBeNull()
        }
    })
