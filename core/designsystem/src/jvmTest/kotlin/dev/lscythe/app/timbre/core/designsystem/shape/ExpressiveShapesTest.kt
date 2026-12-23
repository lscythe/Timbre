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

package dev.lscythe.app.timbre.core.designsystem.shape

import androidx.compose.ui.graphics.Color
import dev.lscythe.app.timbre.core.designsystem.theme.TimbreBrandAccent
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.shouldBe

class ExpressiveShapesTest :
    FunSpec({
        test("expressivePolygonFor is deterministic for the same seed and role") {
            val first = expressivePolygonFor("Marlowe Fen", ExpressiveShapeRole.ARTIST)
            val second = expressivePolygonFor("  marlowe fen  ", ExpressiveShapeRole.ARTIST)
            first shouldBe second
        }

        test("expressivePolygonFor spreads varied artist and album names across shapes") {
            val names =
                listOf(
                    "Marlowe Fen",
                    "Velvet Static",
                    "Ivy Calder",
                    "Moth Choir",
                    "Sola Weiss",
                    "Os Faróis",
                    "Low Tide Radio",
                    "Bedroom Tapes",
                    "Lanterns",
                    "Moth Light",
                    "Nocturne Project",
                    "Verdant Quartet",
                )
            val artistShapes =
                names.map { expressivePolygonFor(it, ExpressiveShapeRole.ARTIST) }.toSet()
            val albumShapes =
                names.map { expressivePolygonFor(it, ExpressiveShapeRole.ALBUM) }.toSet()

            artistShapes.size shouldBeGreaterThan 4
            albumShapes.size shouldBeGreaterThan 4
            artistShapes.all { it in CuratedExpressivePolygons } shouldBe true
            albumShapes.all { it in CuratedExpressivePolygons } shouldBe true
            CuratedExpressivePolygons.shouldHaveSize(8)
        }

        test("expressiveGlyphTileColorsFor returns distinct palettes across names in both themes") {
            val names =
                listOf("Marlowe Fen", "Velvet Static", "Ivy Calder", "Moth Choir", "Sola Weiss")
            val lightColors =
                names
                    .map {
                        expressiveGlyphTileColorsFor(it, false, TimbreBrandAccent.RED)
                    }
                    .toSet()
            val darkColors =
                names
                    .map {
                        expressiveGlyphTileColorsFor(it, true, TimbreBrandAccent.RED)
                    }
                    .toSet()

            lightColors.size shouldBeGreaterThan 2
            darkColors.size shouldBeGreaterThan 2
        }

        test("PURPLE keeps the tone RED picks for a seed, with every red recoloured") {
            val violetForRed =
                mapOf(
                    Color(0xFFC63530) to Color(0xFF8B3CE0),
                    Color(0xFFE03E38) to Color(0xFFA855F7),
                    Color(0xFFF7DDD6) to Color(0xFFEADFF8),
                    Color(0xFF362220) to Color(0xFF2A2036),
                )
            fun violet(color: Color) = violetForRed[color] ?: color

            listOf(false, true).forEach { isDark ->
                val seeds = (0..200).map { "Playlist $it" }
                val red = seeds.map {
                    expressiveGlyphTileColorsFor(it, isDark, TimbreBrandAccent.RED)
                }
                val purple = seeds.map {
                    expressiveGlyphTileColorsFor(it, isDark, TimbreBrandAccent.PURPLE)
                }

                red.any { it.containerColor in violetForRed } shouldBe true
                purple shouldBe
                    red.map { tone ->
                        ExpressiveGlyphTileColors(
                            containerColor = violet(tone.containerColor),
                            dotColor = violet(tone.dotColor),
                            accentColor = violet(tone.accentColor),
                        )
                    }
            }
        }
    })
