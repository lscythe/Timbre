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

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.painter.Painter

private const val HALF = 2f

/**
 * Renders a [GlyphPattern] as crisp vector circles inside a centered square bounding box. Accent
 * dots use [accentColor] and monochrome dots use [dotColor].
 */
@Composable
fun GlyphCanvas(
    pattern: GlyphPattern,
    modifier: Modifier = Modifier,
    dotColor: Color = MaterialTheme.colorScheme.onSurface,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
) {
    Canvas(modifier = modifier.background(containerColor)) {
        drawGlyphPattern(
            pattern = pattern,
            dotColor = dotColor,
            accentColor = accentColor,
        )
    }
}

/**
 * Lightweight [Painter] drawing a [GlyphPattern] without allocating additional Compose layout nodes
 * inside scrolling lists.
 */
class GlyphPainter(
    private val pattern: GlyphPattern,
    private val dotColor: Color,
    private val accentColor: Color,
) : Painter() {
    private var currentAlpha: Float = 1f

    override val intrinsicSize: Size = Size.Unspecified

    override fun applyAlpha(alpha: Float): Boolean {
        currentAlpha = alpha
        return true
    }

    override fun DrawScope.onDraw() {
        drawGlyphPattern(
            pattern = pattern,
            dotColor = dotColor,
            accentColor = accentColor,
            alpha = currentAlpha,
        )
    }
}

private fun DrawScope.drawGlyphPattern(
    pattern: GlyphPattern,
    dotColor: Color,
    accentColor: Color,
    alpha: Float = 1f,
) {
    val side = minOf(size.width, size.height)
    if (side <= 0f) return
    val offsetX = (size.width - side) / HALF
    val offsetY = (size.height - side) / HALF
    val dots = pattern.dots
    for (index in dots.indices) {
        (val x, val y, val radius, val isAccent) = dots[index]
        drawCircle(
            color = if (isAccent) accentColor else dotColor,
            radius = radius * side,
            center = Offset(x = offsetX + x * side, y = offsetY + y * side),
            alpha = alpha,
        )
    }
}
