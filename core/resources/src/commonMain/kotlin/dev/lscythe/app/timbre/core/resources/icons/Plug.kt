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

val TimbreIcons.Plug: ImageVector
    get() {
        if (_Plug != null) {
            return _Plug!!
        }
        _Plug =
            ImageVector.Builder(
                    name = "Plug",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f,
                )
                .apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(16f, 18f)
                        horizontalLineToRelative(-3f)
                        verticalLineToRelative(4f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(-4f)
                        lineTo(8f, 18f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(8f)
                        close()
                        moveTo(8f, 16f)
                        lineTo(6f, 16f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(18f, 16f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(10f, 7f)
                        horizontalLineToRelative(4f)
                        lineTo(14f, 2f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(5f)
                        horizontalLineToRelative(5f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-1f)
                        verticalLineToRelative(5f)
                        horizontalLineToRelative(-2f)
                        lineTo(18f, 9f)
                        lineTo(6f, 9f)
                        verticalLineToRelative(5f)
                        lineTo(4f, 14f)
                        lineTo(4f, 9f)
                        lineTo(3f, 9f)
                        lineTo(3f, 7f)
                        horizontalLineToRelative(5f)
                        lineTo(8f, 2f)
                        horizontalLineToRelative(2f)
                        close()
                    }
                }
                .build()

        return _Plug!!
    }

@Suppress("ObjectPropertyName") private var _Plug: ImageVector? = null
