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

package dev.lscythe.app.timbre.core.designsystem.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.shouldBe

class TimbreThemeTest :
    FunSpec({
        test("light and dark palettes disable surfaceTint so elevated surfaces never turn pink") {
            TimbreLightColorScheme.surfaceTint shouldBe Color.Transparent
            TimbreDarkColorScheme.surfaceTint shouldBe Color.Transparent
            TimbreAmoledColorScheme.surfaceTint shouldBe Color.Transparent
        }

        test("light palette uses paper white, carbon black nav pill, and crimson red accent") {
            TimbreLightColorScheme.background shouldBe Color(0xFFF2F0EB)
            TimbreLightColorScheme.surfaceContainerLowest shouldBe Color.White
            TimbreLightColorScheme.secondaryContainer shouldBe Color(0xFF1C1B1F)
            TimbreLightColorScheme.onSecondaryContainer shouldBe Color.White
            val lightPrimary = TimbreLightColorScheme.primary
            lightPrimary.red shouldBeGreaterThan lightPrimary.green * 2f
            lightPrimary.red shouldBeGreaterThan lightPrimary.blue * 2f
        }

        test("dark and amoled palettes use pure neutral black/white with crimson red accent") {
            TimbreDarkColorScheme.background shouldBe Color(0xFF0A0A0A)
            TimbreDarkColorScheme.surfaceContainerLow shouldBe Color(0xFF141414)
            TimbreDarkColorScheme.surfaceContainerHigh shouldBe Color(0xFF1F1F1F)
            TimbreDarkColorScheme.secondaryContainer shouldBe Color(0xFFF5F5F5)
            TimbreDarkColorScheme.onSecondaryContainer shouldBe Color(0xFF121212)
            val darkPrimary = TimbreDarkColorScheme.primary
            darkPrimary.red shouldBeGreaterThan darkPrimary.green * 2f
            TimbreAmoledColorScheme.background shouldBe Color.Black
            TimbreAmoledColorScheme.surface shouldBe Color.Black
        }

        test("accent fill follows the brand and keeps white text readable in every theme") {
            val fossFills =
                listOf(
                    TimbreFossLightColorScheme.accentFill(isDarkTheme = false),
                    TimbreFossDarkColorScheme.accentFill(isDarkTheme = true),
                    TimbreFossAmoledColorScheme.accentFill(isDarkTheme = true),
                )
            val playFills =
                listOf(
                    TimbreLightColorScheme.accentFill(isDarkTheme = false),
                    TimbreDarkColorScheme.accentFill(isDarkTheme = true),
                    TimbreAmoledColorScheme.accentFill(isDarkTheme = true),
                )

            fossFills.forEach { fill -> fill.blue shouldBeGreaterThan fill.red }
            playFills.forEach { fill -> fill.red shouldBeGreaterThan fill.blue * 2f }
            (fossFills + playFills).forEach { fill ->
                contrastWithWhite(fill) shouldBeGreaterThan 4.5f
            }
        }
    })

private fun contrastWithWhite(color: Color): Float = 1.05f / (color.luminance() + 0.05f)
