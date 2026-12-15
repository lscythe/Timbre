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

val TimbreIcons.Headphone: ImageVector
    get() {
        if (_Headphone != null) {
            return _Headphone!!
        }
        _Headphone =
            ImageVector.Builder(
                    name = "Headphone",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f,
                )
                .apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(14f, 13f)
                        horizontalLineToRelative(7f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-7f)
                        close()
                        moveTo(16f, 19f)
                        horizontalLineToRelative(3f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-3f)
                        close()
                    }
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(14f, 13f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(8f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(19f, 7f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(12f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(3f, 13f)
                        horizontalLineToRelative(7f)
                        verticalLineToRelative(2f)
                        lineTo(3f, 15f)
                        close()
                        moveTo(5f, 19f)
                        horizontalLineToRelative(3f)
                        verticalLineToRelative(2f)
                        lineTo(5f, 21f)
                        close()
                    }
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(3f, 7f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(12f)
                        lineTo(3f, 19f)
                        close()
                        moveTo(8f, 13f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(8f)
                        lineTo(8f, 21f)
                        close()
                        moveTo(7f, 3f)
                        horizontalLineToRelative(10f)
                        verticalLineToRelative(2f)
                        lineTo(7f, 5f)
                        close()
                        moveTo(5f, 5f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        lineTo(5f, 7f)
                        close()
                        moveTo(17f, 5f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        close()
                    }
                }
                .build()

        return _Headphone!!
    }

@Suppress("ObjectPropertyName") private var _Headphone: ImageVector? = null
