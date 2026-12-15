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

val TimbreIcons.Car: ImageVector
    get() {
        if (_Car != null) {
            return _Car!!
        }
        _Car =
            ImageVector.Builder(
                    name = "Car",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f,
                )
                .apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(4f, 13f)
                        horizontalLineToRelative(6f)
                        verticalLineToRelative(2f)
                        lineTo(4f, 15f)
                        close()
                        moveTo(14f, 13f)
                        horizontalLineToRelative(6f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-6f)
                        close()
                        moveTo(4f, 17f)
                        horizontalLineToRelative(6f)
                        verticalLineToRelative(2f)
                        lineTo(4f, 19f)
                        close()
                        moveTo(14f, 17f)
                        horizontalLineToRelative(6f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-6f)
                        close()
                        moveTo(2f, 15f)
                        horizontalLineToRelative(4f)
                        verticalLineToRelative(2f)
                        lineTo(2f, 17f)
                        close()
                        moveTo(8f, 15f)
                        horizontalLineToRelative(8f)
                        verticalLineToRelative(2f)
                        lineTo(8f, 17f)
                        close()
                        moveTo(18f, 15f)
                        horizontalLineToRelative(4f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-4f)
                        close()
                        moveTo(22f, 11f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(4f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(16f, 7f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(4f, 5f)
                        horizontalLineToRelative(12f)
                        verticalLineToRelative(2f)
                        lineTo(4f, 7f)
                        close()
                        moveTo(0f, 11f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(4f)
                        lineTo(0f, 15f)
                        close()
                        moveTo(12f, 9f)
                        horizontalLineToRelative(10f)
                        verticalLineToRelative(2f)
                        lineTo(12f, 11f)
                        close()
                        moveTo(2f, 7f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(4f)
                        lineTo(2f, 11f)
                        close()
                        moveTo(10f, 7f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        close()
                    }
                }
                .build()

        return _Car!!
    }

@Suppress("ObjectPropertyName") private var _Car: ImageVector? = null
