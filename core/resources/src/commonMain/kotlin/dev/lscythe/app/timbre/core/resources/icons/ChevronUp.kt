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

val TimbreIcons.ChevronUp: ImageVector
    get() {
        if (_ChevronUp != null) {
            return _ChevronUp!!
        }
        _ChevronUp =
            ImageVector.Builder(
                    name = "ChevronUp",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f,
                )
                .apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(13f, 8f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(11f, 10f)
                        lineTo(9f, 10f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(15f, 10f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(9f, 12f)
                        lineTo(7f, 12f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(17f, 12f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(7f, 14f)
                        lineTo(5f, 14f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(19f, 14f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(2f)
                        close()
                    }
                }
                .build()

        return _ChevronUp!!
    }

@Suppress("ObjectPropertyName") private var _ChevronUp: ImageVector? = null
