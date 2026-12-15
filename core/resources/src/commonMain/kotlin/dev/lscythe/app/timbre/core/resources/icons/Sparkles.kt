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

val TimbreIcons.Sparkles: ImageVector
    get() {
        if (_Sparkles != null) {
            return _Sparkles!!
        }
        _Sparkles =
            ImageVector.Builder(
                    name = "Sparkles",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f,
                )
                .apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(11f, 1f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(4f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(11f, 23f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(-4f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(9f, 5f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(4f)
                        lineTo(9f, 9f)
                        close()
                        moveTo(9f, 19f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(-4f)
                        lineTo(9f, 15f)
                        close()
                        moveTo(13f, 5f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(4f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(13f, 19f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(-4f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(5f, 9f)
                        horizontalLineToRelative(4f)
                        verticalLineToRelative(2f)
                        lineTo(5f, 11f)
                        close()
                        moveTo(19f, 9f)
                        horizontalLineToRelative(-4f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(4f)
                        close()
                        moveTo(1f, 11f)
                        horizontalLineToRelative(4f)
                        verticalLineToRelative(2f)
                        lineTo(1f, 13f)
                        close()
                        moveTo(23f, 11f)
                        horizontalLineToRelative(-4f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(4f)
                        close()
                        moveTo(5f, 13f)
                        horizontalLineToRelative(4f)
                        verticalLineToRelative(2f)
                        lineTo(5f, 15f)
                        close()
                        moveTo(19f, 13f)
                        horizontalLineToRelative(-4f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(4f)
                        close()
                        moveTo(19f, 1f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(6f)
                        horizontalLineToRelative(-2f)
                        close()
                    }
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(17f, 3f)
                        horizontalLineToRelative(6f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-6f)
                        close()
                        moveTo(3f, 17f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        lineTo(3f, 19f)
                        close()
                        moveTo(1f, 19f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        lineTo(1f, 21f)
                        close()
                        moveTo(3f, 21f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        lineTo(3f, 23f)
                        close()
                        moveTo(5f, 19f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        lineTo(5f, 21f)
                        close()
                    }
                }
                .build()

        return _Sparkles!!
    }

@Suppress("ObjectPropertyName") private var _Sparkles: ImageVector? = null
