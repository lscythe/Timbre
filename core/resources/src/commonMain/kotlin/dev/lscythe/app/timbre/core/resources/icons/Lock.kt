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

val TimbreIcons.Lock: ImageVector
    get() {
        if (_Lock != null) {
            return _Lock!!
        }
        _Lock =
            ImageVector.Builder(
                    name = "Lock",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f,
                )
                .apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(5f, 8f)
                        horizontalLineToRelative(14f)
                        verticalLineToRelative(2f)
                        lineTo(5f, 10f)
                        close()
                        moveTo(5f, 20f)
                        horizontalLineToRelative(14f)
                        verticalLineToRelative(2f)
                        lineTo(5f, 22f)
                        close()
                        moveTo(3f, 10f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(10f)
                        lineTo(3f, 20f)
                        close()
                        moveTo(19f, 10f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(10f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(7f, 4f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(4f)
                        lineTo(7f, 8f)
                        close()
                        moveTo(9f, 2f)
                        horizontalLineToRelative(6f)
                        verticalLineToRelative(2f)
                        lineTo(9f, 4f)
                        close()
                        moveTo(15f, 4f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(4f)
                        horizontalLineToRelative(-2f)
                        close()
                    }
                }
                .build()

        return _Lock!!
    }

@Suppress("ObjectPropertyName") private var _Lock: ImageVector? = null
