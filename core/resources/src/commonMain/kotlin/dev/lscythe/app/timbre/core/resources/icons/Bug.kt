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

val TimbreIcons.Bug: ImageVector
    get() {
        if (_Bug != null) {
            return _Bug!!
        }
        _Bug =
            ImageVector.Builder(
                    name = "Bug",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f,
                )
                .apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(2f, 5f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(4f)
                        lineTo(2f, 9f)
                        close()
                        moveTo(22f, 5f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(4f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(4f, 9f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        lineTo(4f, 11f)
                        close()
                        moveTo(20f, 9f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(2f, 13f)
                        horizontalLineToRelative(4f)
                        verticalLineToRelative(2f)
                        lineTo(2f, 15f)
                        close()
                        moveTo(22f, 13f)
                        horizontalLineToRelative(-4f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(4f)
                        close()
                        moveTo(4f, 17f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        lineTo(4f, 19f)
                        close()
                        moveTo(20f, 17f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(2f, 19f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        lineTo(2f, 21f)
                        close()
                        moveTo(22f, 19f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(6f, 11f)
                        horizontalLineToRelative(12f)
                        verticalLineToRelative(2f)
                        lineTo(6f, 13f)
                        close()
                    }
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(6f, 7f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(12f)
                        lineTo(6f, 19f)
                        close()
                        moveTo(16f, 7f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(12f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(8f, 19f)
                        horizontalLineToRelative(8f)
                        verticalLineToRelative(2f)
                        lineTo(8f, 21f)
                        close()
                        moveTo(8f, 5f)
                        horizontalLineToRelative(8f)
                        verticalLineToRelative(2f)
                        lineTo(8f, 7f)
                        close()
                    }
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(11f, 15f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(6f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(8f, 1f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(6f)
                        lineTo(8f, 7f)
                        close()
                        moveTo(14f, 1f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(6f)
                        horizontalLineToRelative(-2f)
                        close()
                    }
                }
                .build()

        return _Bug!!
    }

@Suppress("ObjectPropertyName") private var _Bug: ImageVector? = null
