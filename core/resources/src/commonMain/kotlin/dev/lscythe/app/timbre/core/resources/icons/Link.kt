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

val TimbreIcons.Link: ImageVector
    get() {
        if (_Link != null) {
            return _Link!!
        }
        _Link =
            ImageVector.Builder(
                    name = "Link",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f,
                )
                .apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(4f, 6f)
                        horizontalLineToRelative(7f)
                        verticalLineToRelative(2f)
                        lineTo(4f, 8f)
                        close()
                        moveTo(4f, 16f)
                        horizontalLineToRelative(7f)
                        verticalLineToRelative(2f)
                        lineTo(4f, 18f)
                        close()
                        moveTo(2f, 8f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(8f)
                        lineTo(2f, 16f)
                        close()
                        moveTo(20f, 6f)
                        horizontalLineToRelative(-7f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(7f)
                        close()
                        moveTo(20f, 16f)
                        horizontalLineToRelative(-7f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(7f)
                        close()
                        moveTo(22f, 8f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(8f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(7f, 11f)
                        horizontalLineToRelative(10f)
                        verticalLineToRelative(2f)
                        lineTo(7f, 13f)
                        close()
                    }
                }
                .build()

        return _Link!!
    }

@Suppress("ObjectPropertyName") private var _Link: ImageVector? = null
