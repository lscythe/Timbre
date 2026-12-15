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

val TimbreIcons.Undo: ImageVector
    get() {
        if (_Undo != null) {
            return _Undo!!
        }
        _Undo =
            ImageVector.Builder(
                    name = "Undo",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f,
                )
                .apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(18f, 20f)
                        horizontalLineToRelative(-6f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(6f)
                        close()
                        moveTo(20f, 18f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(-8f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(10f, 14f)
                        lineTo(8f, 14f)
                        verticalLineToRelative(-2f)
                        lineTo(6f, 12f)
                        verticalLineToRelative(-2f)
                        lineTo(4f, 10f)
                        lineTo(4f, 8f)
                        horizontalLineToRelative(2f)
                        lineTo(6f, 6f)
                        horizontalLineToRelative(2f)
                        lineTo(8f, 4f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(4f)
                        horizontalLineToRelative(8f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-8f)
                        close()
                    }
                }
                .build()

        return _Undo!!
    }

@Suppress("ObjectPropertyName") private var _Undo: ImageVector? = null
