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

val TimbreIcons.Code: ImageVector
    get() {
        if (_Code != null) {
            return _Code!!
        }
        _Code =
            ImageVector.Builder(
                    name = "Code",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f,
                )
                .apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(11f, 18f)
                        lineTo(9f, 18f)
                        verticalLineToRelative(-4f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(7f, 17f)
                        lineTo(5f, 17f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(19f, 15f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(-2f)
                        close()
                        moveTo(5f, 15f)
                        lineTo(3f, 15f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(21f, 15f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(13f, 14f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(-4f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(3f, 13f)
                        lineTo(1f, 13f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(23f, 13f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(5f, 11f)
                        lineTo(3f, 11f)
                        lineTo(3f, 9f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(21f, 11f)
                        horizontalLineToRelative(-2f)
                        lineTo(19f, 9f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(15f, 10f)
                        horizontalLineToRelative(-2f)
                        lineTo(13f, 6f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(7f, 9f)
                        lineTo(5f, 9f)
                        lineTo(5f, 7f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(19f, 9f)
                        horizontalLineToRelative(-2f)
                        lineTo(17f, 7f)
                        horizontalLineToRelative(2f)
                        close()
                    }
                }
                .build()

        return _Code!!
    }

@Suppress("ObjectPropertyName") private var _Code: ImageVector? = null
