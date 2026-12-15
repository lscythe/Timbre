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

val TimbreIcons.Key: ImageVector
    get() {
        if (_Key != null) {
            return _Key!!
        }
        _Key =
            ImageVector.Builder(
                    name = "Key",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f,
                )
                .apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(11f, 18f)
                        lineTo(3f, 18f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(8f)
                        close()
                        moveTo(23f, 15f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(3f)
                        horizontalLineToRelative(-4f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(-3f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(-2f)
                        lineTo(11f, 11f)
                        lineTo(11f, 8f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(1f)
                        horizontalLineToRelative(10f)
                        close()
                        moveTo(3f, 16f)
                        lineTo(1f, 16f)
                        lineTo(1f, 8f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(17f, 16f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(-1f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(1f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(-3f)
                        horizontalLineToRelative(6f)
                        close()
                        moveTo(9f, 14f)
                        lineTo(5f, 14f)
                        verticalLineToRelative(-4f)
                        horizontalLineToRelative(4f)
                        close()
                        moveTo(11f, 8f)
                        lineTo(3f, 8f)
                        lineTo(3f, 6f)
                        horizontalLineToRelative(8f)
                        close()
                    }
                }
                .build()

        return _Key!!
    }

@Suppress("ObjectPropertyName") private var _Key: ImageVector? = null
