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

package dev.lscythe.app.timbre.core.resources.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

val TimbreIcons.Volume2: ImageVector
    get() {
        if (_Volume2 != null) {
            return _Volume2!!
        }
        _Volume2 =
            ImageVector.Builder(
                    name = "Volume2",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f,
                )
                .apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(13f, 22f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(-2f)
                        lineTo(9f, 20f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(2f)
                        lineTo(11f, 6f)
                        lineTo(9f, 6f)
                        lineTo(9f, 4f)
                        horizontalLineToRelative(2f)
                        lineTo(11f, 2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(9f, 18f)
                        lineTo(7f, 18f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(19f, 18f)
                        horizontalLineToRelative(-4f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(4f)
                        close()
                        moveTo(7f, 10f)
                        lineTo(5f, 10f)
                        verticalLineToRelative(4f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        lineTo(3f, 16f)
                        lineTo(3f, 8f)
                        horizontalLineToRelative(4f)
                        close()
                        moveTo(21f, 16f)
                        horizontalLineToRelative(-2f)
                        lineTo(19f, 8f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(17f, 14f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(-4f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(9f, 8f)
                        lineTo(7f, 8f)
                        lineTo(7f, 6f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(19f, 8f)
                        horizontalLineToRelative(-4f)
                        lineTo(15f, 6f)
                        horizontalLineToRelative(4f)
                        close()
                    }
                }
                .build()

        return _Volume2!!
    }

@Suppress("ObjectPropertyName") private var _Volume2: ImageVector? = null
