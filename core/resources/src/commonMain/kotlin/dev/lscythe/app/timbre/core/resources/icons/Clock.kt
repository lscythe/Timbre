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

val TimbreIcons.Clock: ImageVector
    get() {
        if (_Clock != null) {
            return _Clock!!
        }
        _Clock =
            ImageVector.Builder(
                    name = "Clock",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f,
                )
                .apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(6f, 2f)
                        horizontalLineToRelative(12f)
                        verticalLineToRelative(2f)
                        lineTo(6f, 4f)
                        close()
                        moveTo(2f, 6f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(12f)
                        lineTo(2f, 18f)
                        close()
                        moveTo(20f, 6f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(12f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(18f, 4f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(4f, 4f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        lineTo(4f, 6f)
                        close()
                        moveTo(6f, 22f)
                        horizontalLineToRelative(12f)
                        verticalLineToRelative(-2f)
                        lineTo(6f, 20f)
                        close()
                        moveTo(18f, 20f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(4f, 20f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(-2f)
                        lineTo(4f, 18f)
                        close()
                        moveTo(11f, 6f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(7f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(13f, 13f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(15f, 15f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        close()
                    }
                }
                .build()

        return _Clock!!
    }

@Suppress("ObjectPropertyName") private var _Clock: ImageVector? = null
