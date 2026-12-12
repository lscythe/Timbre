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

val TimbreIcons.Trash: ImageVector
    get() {
        if (_Trash != null) {
            return _Trash!!
        }
        _Trash =
            ImageVector.Builder(
                    name = "Trash",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f,
                )
                .apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(18f, 22f)
                        lineTo(6f, 22f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(12f)
                        close()
                        moveTo(9f, 6f)
                        horizontalLineToRelative(6f)
                        lineTo(15f, 4f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(5f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(12f)
                        horizontalLineToRelative(-2f)
                        lineTo(18f, 8f)
                        lineTo(6f, 8f)
                        verticalLineToRelative(12f)
                        lineTo(4f, 20f)
                        lineTo(4f, 8f)
                        lineTo(2f, 8f)
                        lineTo(2f, 6f)
                        horizontalLineToRelative(5f)
                        lineTo(7f, 4f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(15f, 4f)
                        lineTo(9f, 4f)
                        lineTo(9f, 2f)
                        horizontalLineToRelative(6f)
                        close()
                    }
                }
                .build()

        return _Trash!!
    }

@Suppress("ObjectPropertyName") private var _Trash: ImageVector? = null
