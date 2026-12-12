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

val TimbreIcons.Library: ImageVector
    get() {
        if (_Library != null) {
            return _Library!!
        }
        _Library =
            ImageVector.Builder(
                    name = "Library",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f,
                )
                .apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(3f, 4f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(17f)
                        lineTo(3f, 21f)
                        close()
                        moveTo(7f, 8f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(13f)
                        lineTo(7f, 21f)
                        close()
                        moveTo(11f, 6f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(15f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(15f, 6f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(5f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(17f, 11f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(5f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(19f, 16f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(5f)
                        horizontalLineToRelative(-2f)
                        close()
                    }
                }
                .build()

        return _Library!!
    }

@Suppress("ObjectPropertyName") private var _Library: ImageVector? = null
