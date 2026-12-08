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

val TimbreIcons.MoreVertical: ImageVector
    get() {
        if (_MoreVertical != null) {
            return _MoreVertical!!
        }
        _MoreVertical =
            ImageVector.Builder(
                    name = "MoreVertical",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f,
                )
                .apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(15f, 3f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        lineTo(13f, 3f)
                        close()
                        moveTo(15f, 11f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(-2f)
                        close()
                        moveTo(15f, 19f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(-2f)
                        close()
                        moveTo(13f, 1f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        lineTo(11f, 1f)
                        close()
                        moveTo(13f, 9f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        lineTo(11f, 9f)
                        close()
                        moveTo(13f, 17f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(-2f)
                        close()
                        moveTo(11f, 3f)
                        verticalLineToRelative(2f)
                        lineTo(9f, 5f)
                        lineTo(9f, 3f)
                        close()
                        moveTo(11f, 11f)
                        verticalLineToRelative(2f)
                        lineTo(9f, 13f)
                        verticalLineToRelative(-2f)
                        close()
                        moveTo(11f, 19f)
                        verticalLineToRelative(2f)
                        lineTo(9f, 21f)
                        verticalLineToRelative(-2f)
                        close()
                        moveTo(13f, 5f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        lineTo(11f, 5f)
                        close()
                        moveTo(13f, 13f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(-2f)
                        close()
                        moveTo(13f, 21f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(-2f)
                        close()
                    }
                }
                .build()

        return _MoreVertical!!
    }

@Suppress("ObjectPropertyName") private var _MoreVertical: ImageVector? = null
