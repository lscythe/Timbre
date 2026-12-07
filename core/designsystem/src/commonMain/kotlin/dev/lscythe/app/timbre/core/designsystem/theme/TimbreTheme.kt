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

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.materialkolor.DynamicMaterialTheme
import com.materialkolor.PaletteStyle
import com.materialkolor.dynamiccolor.ColorSpec

val TimbreSeedColor: Color = Color(0xFFD98A3C)

@Composable
fun TimbreTheme(
    isDarkTheme: Boolean = isSystemInDarkTheme(),
    seedColor: Color = TimbreSeedColor,
    isAmoled: Boolean = false,
    style: PaletteStyle = PaletteStyle.TonalSpot,
    isAnimated: Boolean = true,
    content: @Composable () -> Unit,
) {
    val typography = rememberTimbreTypography()
    DynamicMaterialTheme(
        seedColor = seedColor,
        isDark = isDarkTheme,
        isAmoled = isAmoled,
        style = style,
        specVersion = ColorSpec.SpecVersion.SPEC_2025,
        animate = isAnimated,
        shapes = TimbreShapes,
        typography = typography,
        content = content,
    )
}
