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

val TimbreIcons.ChevronLeft: ImageVector
    get() {
        if (_ChevronLeft != null) {
            return _ChevronLeft!!
        }
        _ChevronLeft =
            ImageVector.Builder(
                    name = "ChevronLeft",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f,
                )
                .apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(8f, 13f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        close()
                        moveTo(10f, 11f)
                        lineTo(10f, 9f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        close()
                        moveTo(10f, 15f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        close()
                        moveTo(12f, 9f)
                        lineTo(12f, 7f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        close()
                        moveTo(12f, 17f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        close()
                        moveTo(14f, 7f)
                        lineTo(14f, 5f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        close()
                        moveTo(14f, 19f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        close()
                    }
                }
                .build()

        return _ChevronLeft!!
    }

@Suppress("ObjectPropertyName") private var _ChevronLeft: ImageVector? = null
