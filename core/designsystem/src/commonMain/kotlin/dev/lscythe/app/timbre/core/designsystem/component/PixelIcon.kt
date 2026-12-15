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

package dev.lscythe.app.timbre.core.designsystem.component

import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import kotlin.math.roundToInt

private const val MAX_PIXEL_ART_CELLS = 64

@Composable
fun PixelIcon(
    imageVector: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
) {
    Icon(
        imageVector = imageVector,
        contentDescription = contentDescription,
        modifier = modifier.snapToPixelGrid(imageVector),
        tint = tint,
    )
}

internal fun snapToPixelGrid(sizePx: Int, cells: Int): Int =
    if (cells > MAX_PIXEL_ART_CELLS) {
        sizePx
    } else {
        (sizePx.toFloat() / cells).roundToInt().coerceAtLeast(1) * cells
    }

internal fun Modifier.snapToPixelGrid(vector: ImageVector): Modifier =
    layout { measurable, constraints ->
        val width =
            if (constraints.hasFixedWidth) {
                constraints.maxWidth
            } else {
                constraints.constrainWidth(vector.defaultWidth.roundToPx())
            }
        val height =
            if (constraints.hasFixedHeight) {
                constraints.maxHeight
            } else {
                constraints.constrainHeight(vector.defaultHeight.roundToPx())
            }
        val artWidth = snapToPixelGrid(width, vector.viewportWidth.roundToInt())
        val artHeight = snapToPixelGrid(height, vector.viewportHeight.roundToInt())
        val placeable = measurable.measure(Constraints.fixed(artWidth, artHeight))
        layout(width, height) { placeable.place((width - artWidth) / 2, (height - artHeight) / 2) }
    }
