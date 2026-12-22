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

val TimbreIcons.Reload: ImageVector
    get() {
        if (_Reload != null) {
            return _Reload!!
        }
        _Reload =
            ImageVector.Builder(
                    name = "Reload",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f,
                )
                .apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(16f, 4f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(6f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(14f, 2f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(14f, 4f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(8f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(4f, 8f)
                        lineTo(2f, 8f)
                        verticalLineToRelative(5f)
                        horizontalLineToRelative(2f)
                        close()
                    }
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(4f, 6f)
                        horizontalLineToRelative(16f)
                        verticalLineToRelative(2f)
                        lineTo(4f, 8f)
                        close()
                        moveTo(8f, 20f)
                        lineTo(6f, 20f)
                        verticalLineToRelative(-6f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(10f, 22f)
                        lineTo(8f, 22f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(10f, 20f)
                        lineTo(8f, 20f)
                        verticalLineToRelative(-8f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(20f, 16f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(-5f)
                        horizontalLineToRelative(-2f)
                        close()
                    }
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(20f, 18f)
                        horizontalLineTo(4f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(16f)
                        close()
                    }
                }
                .build()

        return _Reload!!
    }

@Suppress("ObjectPropertyName") private var _Reload: ImageVector? = null
