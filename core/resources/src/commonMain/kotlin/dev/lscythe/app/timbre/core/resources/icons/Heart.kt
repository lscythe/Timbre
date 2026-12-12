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

val TimbreIcons.Heart: ImageVector
    get() {
        if (_Heart != null) {
            return _Heart!!
        }
        _Heart =
            ImageVector.Builder(
                    name = "Heart",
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
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(11f, 20f)
                        lineTo(9f, 20f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(15f, 20f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(9f, 18f)
                        lineTo(7f, 18f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(17f, 18f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(7f, 16f)
                        lineTo(5f, 16f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(19f, 16f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(5f, 14f)
                        lineTo(3f, 14f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(21f, 14f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(3f, 12f)
                        lineTo(1f, 12f)
                        lineTo(1f, 6f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(23f, 12f)
                        horizontalLineToRelative(-2f)
                        lineTo(21f, 6f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(13f, 8f)
                        horizontalLineToRelative(-2f)
                        lineTo(11f, 6f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(5f, 6f)
                        lineTo(3f, 6f)
                        lineTo(3f, 4f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(11f, 6f)
                        lineTo(9f, 6f)
                        lineTo(9f, 4f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(15f, 6f)
                        horizontalLineToRelative(-2f)
                        lineTo(13f, 4f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(21f, 6f)
                        horizontalLineToRelative(-2f)
                        lineTo(19f, 4f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(9f, 4f)
                        lineTo(5f, 4f)
                        lineTo(5f, 2f)
                        horizontalLineToRelative(4f)
                        close()
                        moveTo(19f, 4f)
                        horizontalLineToRelative(-4f)
                        lineTo(15f, 2f)
                        horizontalLineToRelative(4f)
                        close()
                    }
                }
                .build()

        return _Heart!!
    }

@Suppress("ObjectPropertyName") private var _Heart: ImageVector? = null
