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

val TimbreIcons.Download: ImageVector
    get() {
        if (_Download != null) {
            return _Download!!
        }
        _Download =
            ImageVector.Builder(
                    name = "Download",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f,
                )
                .apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(21f, 15f)
                        verticalLineToRelative(4f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(-4f)
                        close()
                        moveTo(19f, 19f)
                        verticalLineToRelative(2f)
                        lineTo(5f, 21f)
                        verticalLineToRelative(-2f)
                        close()
                        moveTo(5f, 15f)
                        verticalLineToRelative(4f)
                        lineTo(3f, 19f)
                        verticalLineToRelative(-4f)
                        close()
                        moveTo(13f, 3f)
                        verticalLineToRelative(14f)
                        horizontalLineToRelative(-2f)
                        lineTo(11f, 3f)
                        close()
                    }
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(7f, 11f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(10f)
                        verticalLineToRelative(-2f)
                        close()
                        moveTo(9f, 13f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(-2f)
                        close()
                        moveTo(13f, 13f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(-2f)
                        close()
                    }
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(15f, 11f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(-2f)
                        close()
                    }
                }
                .build()

        return _Download!!
    }

@Suppress("ObjectPropertyName") private var _Download: ImageVector? = null
