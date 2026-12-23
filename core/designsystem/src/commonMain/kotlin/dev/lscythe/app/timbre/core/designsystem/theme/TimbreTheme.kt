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

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.materialkolor.DynamicMaterialTheme
import com.materialkolor.PaletteStyle
import com.materialkolor.dynamiccolor.ColorSpec

private const val THEME_COLOR_ANIMATION_DURATION_MS = 450

private val LightCanvas = Color(0xFFF2F0EB)
private val LightSurfaceLowest = Color(0xFFFFFFFF)
private val LightSurfaceLow = Color(0xFFF7F5F0)
private val LightSurfaceContainer = Color(0xFFE8E6E1)
private val LightSurfaceHigh = Color(0xFFE3E1DB)
private val LightSurfaceHighest = Color(0xFFD8D5CE)
private val LightInk = Color(0xFF1C1B1F)
private val LightInkVariant = Color(0xFF5C5A55)
private val LightOutline = Color(0xFF8A8780)
private val LightOutlineVariant = Color(0xFFDCD9D2)
private val LightAccentRed = Color(0xFFC63530)
private val LightAccentRedContainer = Color(0xFFFCE8E7)
private val LightOnAccentRedContainer = Color(0xFF7D1B18)
private val LightTertiaryInk = Color(0xFF3A3936)

private val DarkCanvas = Color(0xFF0A0A0A)
private val DarkSurfaceLowest = Color(0xFF000000)
private val DarkSurfaceLow = Color(0xFF141414)
private val DarkSurfaceContainer = Color(0xFF191919)
private val DarkSurfaceHigh = Color(0xFF1F1F1F)
private val DarkSurfaceHighest = Color(0xFF2B2B2B)
private val DarkSurfaceBright = Color(0xFF2A2A2A)
private val DarkInk = Color(0xFFF5F5F5)
private val DarkInkVariant = Color(0xFF9E9E9E)
private val DarkOnInvertedInk = Color(0xFF121212)
private val DarkOutline = Color(0xFF525252)
private val DarkOutlineVariant = Color(0xFF2B2B2B)
private val DarkAccentRed = Color(0xFFE03E38)
private val DarkAccentRedContainer = Color(0xFF4A1412)
private val DarkOnAccentRedContainer = Color(0xFFFFDAD8)
private val DarkTertiaryInk = Color(0xFFD4D4D4)

private val LightAccentPurple = Color(0xFF8B3CE0)
private val LightAccentPurpleContainer = Color(0xFFF3E8FF)
private val LightOnAccentPurpleContainer = Color(0xFF4C1D95)
private val DarkAccentPurple = Color(0xFFA855F7)
private val DarkAccentPurpleContainer = Color(0xFF3B1566)
private val DarkOnAccentPurpleContainer = Color(0xFFF3E8FF)

enum class TimbreBrandAccent {
    RED,
    PURPLE,
}

val TimbreSeedColor: Color = LightAccentRed

val TimbreLightColorScheme: ColorScheme =
    lightColorScheme(
        primary = LightAccentRed,
        onPrimary = Color.White,
        primaryContainer = LightAccentRedContainer,
        onPrimaryContainer = LightOnAccentRedContainer,
        secondary = LightInk,
        onSecondary = Color.White,
        secondaryContainer = LightInk,
        onSecondaryContainer = Color.White,
        tertiary = LightTertiaryInk,
        onTertiary = Color.White,
        tertiaryContainer = LightSurfaceHigh,
        onTertiaryContainer = LightInk,
        background = LightCanvas,
        onBackground = LightInk,
        surface = LightCanvas,
        onSurface = LightInk,
        surfaceVariant = LightSurfaceHigh,
        onSurfaceVariant = LightInkVariant,
        surfaceTint = Color.Transparent,
        inverseSurface = LightInk,
        inverseOnSurface = LightCanvas,
        inversePrimary = DarkAccentRed,
        error = LightAccentRed,
        onError = Color.White,
        errorContainer = LightAccentRedContainer,
        onErrorContainer = LightOnAccentRedContainer,
        outline = LightOutline,
        outlineVariant = LightOutlineVariant,
        scrim = Color.Black,
        surfaceBright = LightSurfaceLowest,
        surfaceDim = LightSurfaceHigh,
        surfaceContainerLowest = LightSurfaceLowest,
        surfaceContainerLow = LightSurfaceLow,
        surfaceContainer = LightSurfaceContainer,
        surfaceContainerHigh = LightSurfaceHigh,
        surfaceContainerHighest = LightSurfaceHighest,
    )

val TimbreDarkColorScheme: ColorScheme =
    darkColorScheme(
        primary = DarkAccentRed,
        onPrimary = Color.White,
        primaryContainer = DarkAccentRedContainer,
        onPrimaryContainer = DarkOnAccentRedContainer,
        secondary = DarkInk,
        onSecondary = DarkOnInvertedInk,
        secondaryContainer = DarkInk,
        onSecondaryContainer = DarkOnInvertedInk,
        tertiary = DarkTertiaryInk,
        onTertiary = DarkOnInvertedInk,
        tertiaryContainer = DarkSurfaceHighest,
        onTertiaryContainer = DarkInk,
        background = DarkCanvas,
        onBackground = DarkInk,
        surface = DarkCanvas,
        onSurface = DarkInk,
        surfaceVariant = DarkSurfaceHigh,
        onSurfaceVariant = DarkInkVariant,
        surfaceTint = Color.Transparent,
        inverseSurface = DarkInk,
        inverseOnSurface = DarkOnInvertedInk,
        inversePrimary = LightAccentRed,
        error = DarkAccentRed,
        onError = Color.White,
        errorContainer = DarkAccentRedContainer,
        onErrorContainer = DarkOnAccentRedContainer,
        outline = DarkOutline,
        outlineVariant = DarkOutlineVariant,
        scrim = Color.Black,
        surfaceBright = DarkSurfaceBright,
        surfaceDim = DarkCanvas,
        surfaceContainerLowest = DarkSurfaceLowest,
        surfaceContainerLow = DarkSurfaceLow,
        surfaceContainer = DarkSurfaceContainer,
        surfaceContainerHigh = DarkSurfaceHigh,
        surfaceContainerHighest = DarkSurfaceHighest,
    )

val TimbreAmoledColorScheme: ColorScheme =
    TimbreDarkColorScheme.copy(
        background = Color.Black,
        surface = Color.Black,
        surfaceDim = Color.Black,
    )

val TimbreFossLightColorScheme: ColorScheme =
    TimbreLightColorScheme.copy(
        primary = LightAccentPurple,
        onPrimary = Color.White,
        primaryContainer = LightAccentPurpleContainer,
        onPrimaryContainer = LightOnAccentPurpleContainer,
        inversePrimary = DarkAccentPurple,
    )

val TimbreFossDarkColorScheme: ColorScheme =
    TimbreDarkColorScheme.copy(
        primary = DarkAccentPurple,
        onPrimary = Color.White,
        primaryContainer = DarkAccentPurpleContainer,
        onPrimaryContainer = DarkOnAccentPurpleContainer,
        inversePrimary = LightAccentPurple,
    )

val TimbreFossAmoledColorScheme: ColorScheme =
    TimbreAmoledColorScheme.copy(
        primary = DarkAccentPurple,
        onPrimary = Color.White,
        primaryContainer = DarkAccentPurpleContainer,
        onPrimaryContainer = DarkOnAccentPurpleContainer,
        inversePrimary = LightAccentPurple,
    )

/** Exposes whether the enclosing [TimbreTheme] is currently rendering in dark mode. */
val LocalTimbreDarkTheme: ProvidableCompositionLocal<Boolean> = staticCompositionLocalOf { false }

val LocalTimbreBrandAccent: ProvidableCompositionLocal<TimbreBrandAccent> =
    staticCompositionLocalOf {
        TimbreBrandAccent.RED
    }

internal fun ColorScheme.accentFill(isDarkTheme: Boolean): Color =
    if (isDarkTheme) inversePrimary else primary

@Composable
@ReadOnlyComposable
fun timbreAccentFill(): Color =
    MaterialTheme.colorScheme.accentFill(isDarkTheme = LocalTimbreDarkTheme.current)

@Composable
fun TimbreTheme(
    isDarkTheme: Boolean = isSystemInDarkTheme(),
    brandAccent: TimbreBrandAccent = LocalTimbreBrandAccent.current,
    seedColor: Color? = null,
    isAmoled: Boolean = false,
    style: PaletteStyle = PaletteStyle.Content,
    isAnimated: Boolean = true,
    animationSpec: FiniteAnimationSpec<Color> =
        tween(durationMillis = THEME_COLOR_ANIMATION_DURATION_MS, easing = FastOutSlowInEasing),
    content: @Composable () -> Unit,
) {
    val typography = rememberTimbreTypography()
    if (seedColor != null) {
        DynamicMaterialTheme(
            seedColor = seedColor,
            isDark = isDarkTheme,
            isAmoled = isAmoled,
            style = style,
            specVersion = ColorSpec.SpecVersion.SPEC_2025,
            animate = isAnimated,
            animationSpec = animationSpec,
            shapes = TimbreShapes,
            typography = typography,
        ) {
            CompositionLocalProvider(
                LocalTimbreDarkTheme provides isDarkTheme,
                LocalTimbreBrandAccent provides brandAccent,
                content = content,
            )
        }
    } else {
        val colorScheme =
            when (brandAccent) {
                TimbreBrandAccent.PURPLE -> {
                    when {
                        !isDarkTheme -> TimbreFossLightColorScheme
                        isAmoled -> TimbreFossAmoledColorScheme
                        else -> TimbreFossDarkColorScheme
                    }
                }
                TimbreBrandAccent.RED -> {
                    when {
                        !isDarkTheme -> TimbreLightColorScheme
                        isAmoled -> TimbreAmoledColorScheme
                        else -> TimbreDarkColorScheme
                    }
                }
            }
        MaterialTheme(
            colorScheme = colorScheme,
            shapes = TimbreShapes,
            typography = typography,
        ) {
            CompositionLocalProvider(
                LocalTimbreDarkTheme provides isDarkTheme,
                LocalTimbreBrandAccent provides brandAccent,
                content = content,
            )
        }
    }
}
