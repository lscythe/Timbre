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
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas as UiCanvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt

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
    isCached: Boolean = true,
) {
    Canvas(modifier = modifier) {
        drawCachedGlyphPattern(
            pattern = pattern,
            dotColor = dotColor,
            accentColor = accentColor,
            containerColor = containerColor,
            isCached = isCached,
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
        drawCachedGlyphPattern(
            pattern = pattern,
            dotColor = dotColor,
            accentColor = accentColor,
            containerColor = Color.Transparent,
            alpha = currentAlpha,
        )
    }
}

private fun DrawScope.drawCachedGlyphPattern(
    pattern: GlyphPattern,
    dotColor: Color,
    accentColor: Color,
    containerColor: Color,
    alpha: Float = 1f,
    isCached: Boolean = true,
) {
    val widthPx = size.width.roundToInt()
    val heightPx = size.height.roundToInt()
    if (widthPx <= 0 || heightPx <= 0) return
    if (!isCached || maxOf(widthPx, heightPx) > MAX_CACHED_GLYPH_SIDE_PX) {
        if (containerColor.alpha > 0f) {
            drawRect(color = containerColor, alpha = alpha)
        }
        drawGlyphPattern(
            pattern = pattern,
            dotColor = dotColor,
            accentColor = accentColor,
            alpha = alpha,
        )
        return
    }
    val key =
        GlyphBitmapKey(
            pattern = pattern,
            dotColorValue = dotColor.value,
            accentColorValue = accentColor.value,
            containerColorValue = containerColor.value,
            widthPx = widthPx,
            heightPx = heightPx,
        )
    val bitmap =
        DefaultGlyphBitmapCache.get(key)
            ?: renderGlyphBitmap(
                    pattern = pattern,
                    dotColor = dotColor,
                    accentColor = accentColor,
                    containerColor = containerColor,
                    size = IntSize(width = widthPx, height = heightPx),
                )
                .also { rendered -> DefaultGlyphBitmapCache.put(key, rendered) }
    drawImage(
        image = bitmap,
        dstSize = IntSize(width = widthPx, height = heightPx),
        alpha = alpha,
    )
}

private fun DrawScope.renderGlyphBitmap(
    pattern: GlyphPattern,
    dotColor: Color,
    accentColor: Color,
    containerColor: Color,
    size: IntSize,
): ImageBitmap {
    val bitmap = ImageBitmap(width = size.width, height = size.height)
    val canvas = UiCanvas(bitmap)
    CanvasDrawScope().draw(
        density = this,
        layoutDirection = layoutDirection,
        canvas = canvas,
        size = Size(width = size.width.toFloat(), height = size.height.toFloat()),
    ) {
        if (containerColor.alpha > 0f) {
            drawRect(color = containerColor)
        }
        drawGlyphPattern(
            pattern = pattern,
            dotColor = dotColor,
            accentColor = accentColor,
        )
    }
    return bitmap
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
