/*
 * Copyright (C) 2027 Lscythe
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

package dev.lscythe.app.timbre.feature.player.lyrics

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import dev.lscythe.app.timbre.core.designsystem.theme.LocalTimbreDarkTheme

@Immutable
internal data class LyricsInk(
    val current: Color,
    val next: Color,
    val past: Color,
    val browsing: Color,
    val plain: Color,
    val dim: Color,
    val restDot: Color,
)

private val DarkInk =
    LyricsInk(
        current = Color(0xFFFFFFFF),
        next = Color(0xFF8A8A8A),
        past = Color(0xFF6E6E6E),
        browsing = Color(0xFFB8B8B8),
        plain = Color(0xFFE6E6E6),
        dim = Color(0xFF5C5C5C),
        restDot = Color(0xFF4A4A4A),
    )

private val LightInk =
    LyricsInk(
        current = Color(0xFF1C1B1F),
        next = Color(0xFF66635D),
        past = Color(0xFF7F7C75),
        browsing = Color(0xFF4A4843),
        plain = Color(0xFF33312E),
        dim = Color(0xFFA8A59D),
        restDot = Color(0xFFA8A59D),
    )

@Composable
@ReadOnlyComposable
internal fun lyricsInk(): LyricsInk = if (LocalTimbreDarkTheme.current) DarkInk else LightInk
