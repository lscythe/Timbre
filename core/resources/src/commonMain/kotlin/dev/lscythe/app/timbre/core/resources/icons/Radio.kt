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

val TimbreIcons.Radio: ImageVector
    get() {
        if (_Radio != null) {
            return _Radio!!
        }
        _Radio =
            ImageVector.Builder(
                    name = "Radio",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f,
                )
                .apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(11f, 9f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(11f, 13f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(9f, 11f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        lineTo(9f, 13f)
                        close()
                        moveTo(13f, 11f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(19f, 9f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(6f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(5f, 9f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(6f)
                        lineTo(5f, 15f)
                        close()
                        moveTo(23f, 7f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(10f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(1f, 7f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(10f)
                        lineTo(1f, 17f)
                        close()
                        moveTo(17f, 7f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(7f, 7f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        lineTo(7f, 9f)
                        close()
                        moveTo(21f, 5f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(3f, 5f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        lineTo(3f, 7f)
                        close()
                        moveTo(17f, 15f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(7f, 15f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        lineTo(7f, 17f)
                        close()
                        moveTo(21f, 17f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(3f, 17f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        lineTo(3f, 19f)
                        close()
                    }
                }
                .build()

        return _Radio!!
    }

@Suppress("ObjectPropertyName") private var _Radio: ImageVector? = null
