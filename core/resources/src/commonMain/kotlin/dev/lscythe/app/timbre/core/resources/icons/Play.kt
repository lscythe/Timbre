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

val TimbreIcons.Play: ImageVector
    get() {
        if (_Play != null) {
            return _Play!!
        }
        _Play =
            ImageVector.Builder(
                    name = "Play",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f,
                )
                .apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(15f, 11f)
                        horizontalLineToRelative(-2f)
                        lineTo(13f, 9f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(15f, 15f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(13f, 17f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(13f, 9f)
                        horizontalLineToRelative(-2f)
                        lineTo(11f, 7f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(11f, 7f)
                        lineTo(9f, 7f)
                        lineTo(9f, 5f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(9f, 21f)
                        lineTo(7f, 21f)
                        lineTo(7f, 3f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(15f, 13f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(9f, 17f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        lineTo(9f, 19f)
                        close()
                    }
                }
                .build()

        return _Play!!
    }

@Suppress("ObjectPropertyName") private var _Play: ImageVector? = null
