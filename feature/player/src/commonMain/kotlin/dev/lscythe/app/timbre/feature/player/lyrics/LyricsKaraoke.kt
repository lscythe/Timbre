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

package dev.lscythe.app.timbre.feature.player.lyrics

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.style.ResolvedTextDirection
import androidx.compose.ui.unit.dp
import dev.lscythe.app.timbre.core.model.LyricsLine

private const val DOT_RADIUS = 0.42f
private const val LARGE_TEXT_SP = 34f
private const val DOTS_FADE_IN = 0.3f
private val SungEdge = 10.dp
private val DotCell = 3.dp
private val LargeDotCell = 4.dp

@Composable
internal fun KaraokeText(
    line: LyricsLine,
    isLit: Boolean,
    time: () -> Long,
    color: Color,
    ink: LyricsInk,
    style: TextStyle,
    modifier: Modifier = Modifier,
) {
    val cell = if (style.fontSize.value >= LARGE_TEXT_SP) LargeDotCell else DotCell
    val cellPx = with(LocalDensity.current) { cell.roundToPx().coerceAtLeast(2) }
    val sungInk =
        remember(cellPx, ink) { SungInk(ink.current, ink.dim, dotGridBrush(cellPx, ink.current)) }
    val text = remember(line) { line.displayText() }
    val ranges = remember(line) { wordRanges(text, line.words) }
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val sungAlpha by
        animateFloatAsState(
            targetValue = if (isLit) 1f else 0f,
            animationSpec = if (isLit) snap() else tween(LINE_FADE_MS),
            label = "lyrics_sung_alpha",
        )
    Text(
        text = text,
        style = style,
        color = color,
        onTextLayout = { layout = it },
        modifier =
            modifier.drawWithContent {
                drawContent()
                val measured = layout
                if (measured != null && sungAlpha > 0f) {
                    drawSungText(
                        layout = measured,
                        ranges = ranges,
                        sung = sungWords(line.words, time()),
                        ink = sungInk,
                        alpha = sungAlpha,
                    )
                }
            },
    )
}

private class SungInk(val solid: Color, val dim: Color, val dots: Brush)

private fun dotGridBrush(cellPx: Int, color: Color): Brush {
    val tile = ImageBitmap(cellPx, cellPx)
    val center = cellPx / 2f
    Canvas(tile)
        .drawCircle(
            center = Offset(center, center),
            radius = cellPx * DOT_RADIUS,
            paint = Paint().apply { this.color = color },
        )
    return ShaderBrush(ImageShader(tile, TileMode.Repeated, TileMode.Repeated))
}

private fun DrawScope.drawSungText(
    layout: TextLayoutResult,
    ranges: List<IntRange>,
    sung: Float,
    ink: SungInk,
    alpha: Float,
) {
    val color = ink.solid.copy(alpha = alpha)
    val characters = sungCharacters(ranges, sung)
    val whole = characters.toInt()
    val progress = sung - sung.toInt()
    val word = ranges.getOrNull(sung.toInt()) ?: IntRange.EMPTY
    if (progress == 0f || whole !in word) {
        drawSolidText(layout, whole, color)
        return
    }
    val row = layout.getLineForOffset(whole)
    val start = maxOf(word.first, layout.getLineStart(row))
    val end = minOf(word.last + 1, layout.getLineEnd(row))
    drawSolidText(layout, start, color)
    val dotsAlpha = alpha * (progress / DOTS_FADE_IN).coerceAtMost(1f)
    clipPath(layout.getPathForRange(start, end)) {
        drawText(layout, color = ink.dim.copy(alpha = dotsAlpha))
        drawText(layout, brush = ink.dots, alpha = dotsAlpha)
        drawText(layout, brush = softEdge(layout, whole, characters - whole, progress, color))
    }
}

private fun DrawScope.drawSolidText(layout: TextLayoutResult, end: Int, color: Color) {
    if (end <= 0) return
    clipPath(layout.getPathForRange(0, end)) { drawText(layout, color = color) }
}

private fun DrawScope.softEdge(
    layout: TextLayoutResult,
    character: Int,
    characterProgress: Float,
    wordProgress: Float,
    color: Color,
): Brush {
    val box = layout.getBoundingBox(character)
    val isRightToLeft = layout.getBidiRunDirection(character) == ResolvedTextDirection.Rtl
    val direction = if (isRightToLeft) -1f else 1f
    val leading = if (isRightToLeft) box.right else box.left
    val edge = leading + direction * box.width * characterProgress
    val feather = SungEdge.toPx() * direction
    val solidUntil = edge - feather * (1f - wordProgress)
    return Brush.linearGradient(
        colors = listOf(color, color.copy(alpha = 0f)),
        start = Offset(solidUntil, 0f),
        end = Offset(solidUntil + feather, 0f),
    )
}
