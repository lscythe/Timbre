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

val TimbreIcons.Share: ImageVector
    get() {
        if (_Share != null) {
            return _Share!!
        }
        _Share =
            ImageVector.Builder(
                    name = "Share",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f,
                )
                .apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(20f, 22f)
                        lineTo(4f, 22f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(16f)
                        close()
                        moveTo(4f, 20f)
                        lineTo(2f, 20f)
                        verticalLineToRelative(-6f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(22f, 20f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(-6f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(13f, 4f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-4f)
                        verticalLineToRelative(10f)
                        horizontalLineToRelative(-2f)
                        lineTo(11f, 8f)
                        lineTo(7f, 8f)
                        lineTo(7f, 6f)
                        horizontalLineToRelative(2f)
                        lineTo(9f, 4f)
                        horizontalLineToRelative(2f)
                        lineTo(11f, 2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(9f, 14f)
                        lineTo(4f, 14f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(5f)
                        close()
                        moveTo(20f, 14f)
                        horizontalLineToRelative(-5f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(5f)
                        close()
                    }
                }
                .build()

        return _Share!!
    }

@Suppress("ObjectPropertyName") private var _Share: ImageVector? = null
