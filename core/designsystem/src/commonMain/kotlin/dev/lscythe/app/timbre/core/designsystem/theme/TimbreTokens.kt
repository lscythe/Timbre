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

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp

/** Spacing scale tokens mapped from `space-1` (4dp) through `space-12` (48dp). */
object TimbreSpacing {
    /** `space-1` (4dp) — hairline and micro-element gaps. */
    val ExtraSmall: Dp = 4.dp

    /** `space-2` (8dp) — tight intra-component spacing and vertical row padding. */
    val Small: Dp = 8.dp

    /** `space-3` (12dp) — compact card padding and grid gaps. */
    val Compact: Dp = 12.dp

    /** `space-4` (16dp) — default screen horizontal margins and content spacing. */
    val Medium: Dp = 16.dp

    /** `space-5` (20dp) — comfortable section and sheet header spacing. */
    val MediumLarge: Dp = 20.dp

    /** `space-6` (24dp) — major section separation and player padding. */
    val Large: Dp = 24.dp

    /** `space-8` (32dp) — generous empty-state and grouping separation. */
    val ExtraLarge: Dp = 32.dp

    /** `space-12` (48dp) — hero and display-scale breathing room. */
    val Huge: Dp = 48.dp
}

/** Corner radius tokens (`radius-s` through `radius-full`). */
object TimbreRadius {
    val ExtraSmall: Dp = 8.dp
    val Small: Dp = 12.dp
    val Selected: Dp = 16.dp
    val Medium: Dp = 18.dp
    val Large: Dp = 24.dp
    val ExtraLarge: Dp = 28.dp
    val Full: Dp = 999.dp
}

/** Named shape tokens aligned with [TimbreRadius] and mapped onto Material 3 [Shapes]. */
object TimbreShapeTokens {
    val ExtraSmall: RoundedCornerShape = RoundedCornerShape(TimbreRadius.ExtraSmall)
    val Small: RoundedCornerShape = RoundedCornerShape(TimbreRadius.Small)
    val Selected: RoundedCornerShape = RoundedCornerShape(TimbreRadius.Selected)
    val Medium: RoundedCornerShape = RoundedCornerShape(TimbreRadius.Medium)
    val Large: RoundedCornerShape = RoundedCornerShape(TimbreRadius.Large)
    val ExtraLarge: RoundedCornerShape = RoundedCornerShape(TimbreRadius.ExtraLarge)
    val Full: RoundedCornerShape = CircleShape
}

/** Material 3 [Shapes] configured from [TimbreShapeTokens]. */
val TimbreShapes: Shapes =
    Shapes(
        extraSmall = TimbreShapeTokens.ExtraSmall,
        small = TimbreShapeTokens.Small,
        medium = TimbreShapeTokens.Medium,
        large = TimbreShapeTokens.Large,
        extraLarge = TimbreShapeTokens.ExtraLarge,
    )

/**
 * Shadow specification token for floating surfaces (`shadow-float`: `0, 8 · 24dp`, `18%` black in
 * light theme and `60%` black in dark theme).
 */
@Immutable
data class TimbreShadowSpec(
    val offsetX: Dp,
    val offsetY: Dp,
    val blurRadius: Dp,
    val alpha: Float,
    val color: Color = Color.Black,
) {
    fun toComposeShadow(): Shadow =
        Shadow(
            radius = blurRadius,
            color = color.copy(alpha = alpha),
            offset = DpOffset(x = offsetX, y = offsetY),
        )
}

/** Named shadow tokens for light and dark surfaces. */
object TimbreShadows {
    private const val FLOAT_LIGHT_ALPHA = 0.18f
    private const val FLOAT_DARK_ALPHA = 0.60f

    val FloatLight: TimbreShadowSpec =
        TimbreShadowSpec(
            offsetX = 0.dp,
            offsetY = 8.dp,
            blurRadius = 24.dp,
            alpha = FLOAT_LIGHT_ALPHA,
        )

    val FloatDark: TimbreShadowSpec =
        TimbreShadowSpec(
            offsetX = 0.dp,
            offsetY = 8.dp,
            blurRadius = 24.dp,
            alpha = FLOAT_DARK_ALPHA,
        )

    fun float(isDarkTheme: Boolean): TimbreShadowSpec = if (isDarkTheme) FloatDark else FloatLight
}

/** Applies the `shadow-float` drop shadow for floating cards, bars, and overlays. */
fun Modifier.timbreFloatShadow(
    shape: Shape,
    isDarkTheme: Boolean,
): Modifier = dropShadow(shape = shape, shadow = TimbreShadows.float(isDarkTheme).toComposeShadow())
