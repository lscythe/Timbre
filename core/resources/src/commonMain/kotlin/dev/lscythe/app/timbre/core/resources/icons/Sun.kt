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

val TimbreIcons.Sun: ImageVector
    get() {
        if (_Sun != null) {
            return _Sun!!
        }
        _Sun =
            ImageVector.Builder(
                    name = "Sun",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f,
                )
                .apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(13f, 22f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(-3f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(7f, 19f)
                        lineTo(5f, 19f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(19f, 19f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(15f, 17f)
                        lineTo(9f, 17f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(6f)
                        close()
                        moveTo(9f, 15f)
                        lineTo(7f, 15f)
                        lineTo(7f, 9f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(17f, 15f)
                        horizontalLineToRelative(-2f)
                        lineTo(15f, 9f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(5f, 13f)
                        lineTo(2f, 13f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(3f)
                        close()
                        moveTo(22f, 13f)
                        horizontalLineToRelative(-3f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(3f)
                        close()
                        moveTo(15f, 9f)
                        lineTo(9f, 9f)
                        lineTo(9f, 7f)
                        horizontalLineToRelative(6f)
                        close()
                        moveTo(7f, 7f)
                        lineTo(5f, 7f)
                        lineTo(5f, 5f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(19f, 7f)
                        horizontalLineToRelative(-2f)
                        lineTo(17f, 5f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(13f, 5f)
                        horizontalLineToRelative(-2f)
                        lineTo(11f, 2f)
                        horizontalLineToRelative(2f)
                        close()
                    }
                }
                .build()

        return _Sun!!
    }

@Suppress("ObjectPropertyName") private var _Sun: ImageVector? = null
