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

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.resources.Res
import dev.lscythe.app.timbre.core.resources.doto_bold
import dev.lscythe.app.timbre.core.resources.doto_medium
import dev.lscythe.app.timbre.core.resources.doto_regular
import dev.lscythe.app.timbre.core.resources.doto_semibold
import dev.lscythe.app.timbre.core.resources.roboto_flex
import dev.lscythe.app.timbre.core.resources.space_mono_bold
import dev.lscythe.app.timbre.core.resources.space_mono_bold_italic
import dev.lscythe.app.timbre.core.resources.space_mono_italic
import dev.lscythe.app.timbre.core.resources.space_mono_regular
import org.jetbrains.compose.resources.Font

/** Remembers the pixel/dot-matrix display [FontFamily] (Doto). */
@Composable
fun rememberDotoFontFamily(): FontFamily {
    val regular = Font(Res.font.doto_regular, weight = FontWeight.Normal)
    val medium = Font(Res.font.doto_medium, weight = FontWeight.Medium)
    val semiBold = Font(Res.font.doto_semibold, weight = FontWeight.SemiBold)
    val bold = Font(Res.font.doto_bold, weight = FontWeight.Bold)
    return remember(regular, medium, semiBold, bold) {
        FontFamily(regular, medium, semiBold, bold)
    }
}

/** Remembers the primary UI and body [FontFamily] (Roboto Flex). */
@Composable
fun rememberRobotoFlexFontFamily(): FontFamily {
    val regular = Font(Res.font.roboto_flex, weight = FontWeight.Normal)
    val medium = Font(Res.font.roboto_flex, weight = FontWeight.Medium)
    val semiBold = Font(Res.font.roboto_flex, weight = FontWeight.SemiBold)
    val bold = Font(Res.font.roboto_flex, weight = FontWeight.Bold)
    return remember(regular, medium, semiBold, bold) {
        FontFamily(regular, medium, semiBold, bold)
    }
}

/** Remembers the technical label and metadata [FontFamily] (Space Mono). */
@Composable
fun rememberSpaceMonoFontFamily(): FontFamily {
    val regular = Font(Res.font.space_mono_regular, weight = FontWeight.Normal)
    val italic =
        Font(Res.font.space_mono_italic, weight = FontWeight.Normal, style = FontStyle.Italic)
    val bold = Font(Res.font.space_mono_bold, weight = FontWeight.Bold)
    val boldItalic =
        Font(Res.font.space_mono_bold_italic, weight = FontWeight.Bold, style = FontStyle.Italic)
    return remember(regular, italic, bold, boldItalic) {
        FontFamily(regular, italic, bold, boldItalic)
    }
}

/**
 * Builds the Material 3 [Typography] for Timbre from three font voices (Doto, Roboto Flex, and
 * Space Mono).
 * - **Doto**: `displayLarge` (56sp), `displayMedium` (32sp), `displaySmall` (24sp), `titleSmall`
 *   (16sp)
 * - **Roboto Flex**: `headlineLarge` (30sp), `headlineMedium` (26sp), `headlineSmall` (20sp),
 *   `titleLarge` (24sp), `titleMedium` (16sp), `bodyLarge` (16sp), `bodyMedium` (14sp), `bodySmall`
 *   (12sp)
 * - **Space Mono**: `labelLarge` (14sp), `labelMedium` (12sp), `labelSmall` (10sp)
 */
@Composable
fun rememberTimbreTypography(): Typography {
    val doto = rememberDotoFontFamily()
    val robotoFlex = rememberRobotoFlexFontFamily()
    val spaceMono = rememberSpaceMonoFontFamily()
    return remember(doto, robotoFlex, spaceMono) {
        Typography(
            displayLarge = style(doto, FontWeight.Bold, 56.sp, 64.sp, (-0.25).sp),
            displayMedium = style(doto, FontWeight.SemiBold, 32.sp, 40.sp, 0.sp),
            displaySmall = style(doto, FontWeight.SemiBold, 24.sp, 30.sp, 0.sp),
            headlineLarge = style(robotoFlex, FontWeight.SemiBold, 30.sp, 36.sp, (-0.2).sp),
            headlineMedium = style(robotoFlex, FontWeight.Medium, 26.sp, 32.sp, 0.sp),
            headlineSmall = style(robotoFlex, FontWeight.Medium, 20.sp, 26.sp, 0.sp),
            titleLarge = style(robotoFlex, FontWeight.Medium, 24.sp, 30.sp, 0.sp),
            titleMedium = style(robotoFlex, FontWeight.Medium, 16.sp, 22.sp, 0.1.sp),
            titleSmall = style(doto, FontWeight.SemiBold, 16.sp, 22.sp, 0.1.sp),
            bodyLarge = style(robotoFlex, FontWeight.Normal, 16.sp, 24.sp, 0.15.sp),
            bodyMedium = style(robotoFlex, FontWeight.Normal, 14.sp, 20.sp, 0.15.sp),
            bodySmall = style(robotoFlex, FontWeight.Normal, 12.sp, 16.sp, 0.2.sp),
            labelLarge = style(spaceMono, FontWeight.Bold, 14.sp, 18.sp, 0.1.sp),
            labelMedium = style(spaceMono, FontWeight.Normal, 12.sp, 16.sp, 0.4.sp),
            labelSmall = style(spaceMono, FontWeight.Normal, 10.sp, 14.sp, 0.5.sp),
        )
    }
}

private fun style(
    family: FontFamily,
    weight: FontWeight,
    size: TextUnit,
    lineHeight: TextUnit,
    letterSpacing: TextUnit,
): TextStyle =
    TextStyle(
        fontFamily = family,
        fontWeight = weight,
        fontSize = size,
        lineHeight = lineHeight,
        letterSpacing = letterSpacing,
    )
