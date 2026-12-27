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

package dev.lscythe.app.timbre.feature.radio

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal object RadioColors {
    val DarkCanvas = Color(0xFF111111)
    val DarkCard = Color(0xFF161616)
    val DarkSurface = Color(0xFF232323)
    val DarkControl = Color(0xFF262626)
    val CardSurface = Color(0xFF1C1B1F)
    val CardControl = Color(0xFF2E2D31)
    val RadioRed = Color(0xFFD71920)
    val RadioRedDim = Color(0xFF5C1013)
    val RadioGreen = Color(0xFF34C759)
    val OnDarkPrimary = Color(0xFFFFFFFF)
    val OnDarkSecondary = Color(0xFFA6A6A6)
    val OnDarkMuted = Color(0xFF8A8984)
    val OnLightPrimary = Color(0xFF1C1B1F)
    val MinorTick = Color(0xFF4A4843)
    val MapLand = Color(0xFF4A4843)
    val EqualizerOff = Color(0xFF3A3A3A)
    val MapDot = Color(0xFFD9D6CF)
}

internal class ScallopedCircleShape(
    private val lobes: Int = 10,
    private val amplitude: Float = 0.085f,
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val baseRadius = minOf(cx, cy) * (1f - amplitude)
        val path = Path()
        val steps = lobes * 12
        for (i in 0..steps) {
            val angle = i.toDouble() / steps * 2.0 * PI
            val wave = cos(angle * lobes).toFloat()
            val r = baseRadius + minOf(cx, cy) * amplitude * wave
            val x = cx + r * cos(angle).toFloat()
            val y = cy + r * sin(angle).toFloat()
            if (i == 0) {
                path.moveTo(x, y)
            } else {
                path.lineTo(x, y)
            }
        }
        path.close()
        return Outline.Generic(path)
    }
}
