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

val TimbreIcons.RepeatOne: ImageVector
    get() {
        if (_RepeatOne != null) {
            return _RepeatOne!!
        }
        _RepeatOne =
            ImageVector.Builder(
                    name = "RepeatOne",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f,
                )
                .apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(19f, 19f)
                        horizontalLineToRelative(-4f)
                        verticalLineToRelative(4f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(-2f)
                        lineTo(9f, 19f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(10f)
                        close()
                        moveTo(7f, 19f)
                        lineTo(5f, 19f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(5f, 17f)
                        lineTo(3f, 17f)
                        lineTo(3f, 7f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(21f, 17f)
                        horizontalLineToRelative(-2f)
                        lineTo(19f, 7f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(13f, 9f)
                        verticalLineToRelative(4f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        lineTo(9f, 15f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(-2f)
                        lineTo(9f, 11f)
                        lineTo(9f, 9f)
                        close()
                        moveTo(11f, 3f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        lineTo(5f, 7f)
                        lineTo(5f, 5f)
                        horizontalLineToRelative(4f)
                        lineTo(9f, 1f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(19f, 7f)
                        horizontalLineToRelative(-2f)
                        lineTo(17f, 5f)
                        horizontalLineToRelative(2f)
                        close()
                    }
                }
                .build()

        return _RepeatOne!!
    }

@Suppress("ObjectPropertyName") private var _RepeatOne: ImageVector? = null
