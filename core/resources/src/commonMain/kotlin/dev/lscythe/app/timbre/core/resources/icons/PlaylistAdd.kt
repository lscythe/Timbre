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

val TimbreIcons.PlaylistAdd: ImageVector
    get() {
        if (_PlaylistAdd != null) {
            return _PlaylistAdd!!
        }
        _PlaylistAdd =
            ImageVector.Builder(
                    name = "PlaylistAdd",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f,
                )
                .apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(2f, 4f)
                        horizontalLineToRelative(12f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-12f)
                        close()
                        moveTo(2f, 9f)
                        horizontalLineToRelative(10f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-10f)
                        close()
                        moveTo(2f, 14f)
                        horizontalLineToRelative(8f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-8f)
                        close()
                        moveTo(17f, 10f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(8f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(14f, 13f)
                        horizontalLineToRelative(3f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-3f)
                        close()
                        moveTo(19f, 13f)
                        horizontalLineToRelative(3f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-3f)
                        close()
                    }
                }
                .build()

        return _PlaylistAdd!!
    }

@Suppress("ObjectPropertyName") private var _PlaylistAdd: ImageVector? = null
