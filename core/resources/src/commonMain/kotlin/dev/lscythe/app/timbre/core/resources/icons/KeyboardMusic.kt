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

val TimbreIcons.KeyboardMusic: ImageVector
    get() {
        if (_KeyboardMusic != null) {
            return _KeyboardMusic!!
        }
        _KeyboardMusic =
            ImageVector.Builder(
                    name = "KeyboardMusic",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f,
                )
                .apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(3f, 3f)
                        horizontalLineToRelative(18f)
                        verticalLineToRelative(2f)
                        lineTo(3f, 5f)
                        close()
                        moveTo(3f, 19f)
                        horizontalLineToRelative(18f)
                        verticalLineToRelative(2f)
                        lineTo(3f, 21f)
                        close()
                        moveTo(1f, 5f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(14f)
                        lineTo(1f, 19f)
                        close()
                        moveTo(21f, 5f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(14f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(3f, 11f)
                        horizontalLineToRelative(18f)
                        verticalLineToRelative(2f)
                        lineTo(3f, 13f)
                        close()
                        moveTo(5f, 7f)
                        horizontalLineToRelative(6f)
                        verticalLineToRelative(2f)
                        lineTo(5f, 9f)
                        close()
                        moveTo(13f, 7f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(17f, 7f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(5f, 13f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(4f)
                        lineTo(5f, 17f)
                        close()
                        moveTo(9f, 13f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(4f)
                        lineTo(9f, 17f)
                        close()
                        moveTo(13f, 13f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(4f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(17f, 13f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(4f)
                        horizontalLineToRelative(-2f)
                        close()
                    }
                }
                .build()

        return _KeyboardMusic!!
    }

@Suppress("ObjectPropertyName") private var _KeyboardMusic: ImageVector? = null
