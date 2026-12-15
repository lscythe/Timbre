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

val TimbreIcons.Github: ImageVector
    get() {
        if (_Github != null) {
            return _Github!!
        }
        _Github =
            ImageVector.Builder(
                    name = "Github",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f,
                )
                .apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(5f, 2f)
                        horizontalLineToRelative(4f)
                        verticalLineToRelative(2f)
                        lineTo(7f, 4f)
                        verticalLineToRelative(2f)
                        lineTo(5f, 6f)
                        close()
                        moveTo(5f, 12f)
                        lineTo(3f, 12f)
                        lineTo(3f, 6f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(7f, 14f)
                        lineTo(5f, 14f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(9f, 16f)
                        verticalLineToRelative(-2f)
                        lineTo(7f, 14f)
                        verticalLineToRelative(2f)
                        lineTo(3f, 16f)
                        verticalLineToRelative(-2f)
                        lineTo(1f, 14f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(4f)
                        verticalLineToRelative(4f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(-4f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(-2f)
                        close()
                        moveTo(9f, 16f)
                        verticalLineToRelative(2f)
                        lineTo(7f, 18f)
                        verticalLineToRelative(-2f)
                        close()
                        moveTo(15f, 4f)
                        verticalLineToRelative(2f)
                        lineTo(9f, 6f)
                        lineTo(9f, 4f)
                        close()
                        moveTo(19f, 6f)
                        horizontalLineToRelative(-2f)
                        lineTo(17f, 4f)
                        horizontalLineToRelative(-2f)
                        lineTo(15f, 2f)
                        horizontalLineToRelative(4f)
                        close()
                        moveTo(19f, 12f)
                        lineTo(19f, 6f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(6f)
                        close()
                        moveTo(17f, 14f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        close()
                        moveTo(15f, 16f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        close()
                        moveTo(15f, 18f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(15f, 18f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(4f)
                        horizontalLineToRelative(-2f)
                        close()
                    }
                }
                .build()

        return _Github!!
    }

@Suppress("ObjectPropertyName") private var _Github: ImageVector? = null
