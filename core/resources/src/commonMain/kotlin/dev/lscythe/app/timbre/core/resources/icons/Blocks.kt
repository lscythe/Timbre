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

val TimbreIcons.Blocks: ImageVector
    get() {
        if (_Blocks != null) {
            return _Blocks!!
        }
        _Blocks =
            ImageVector.Builder(
                    name = "Blocks",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f,
                )
                .apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(15f, 1f)
                        horizontalLineToRelative(6f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-6f)
                        close()
                        moveTo(13f, 3f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(6f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(15f, 9f)
                        horizontalLineToRelative(6f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-6f)
                        close()
                        moveTo(21f, 3f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(6f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(3f, 5f)
                        horizontalLineToRelative(6f)
                        verticalLineToRelative(2f)
                        lineTo(3f, 7f)
                        close()
                        moveTo(1f, 7f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(14f)
                        lineTo(1f, 21f)
                        close()
                        moveTo(3f, 21f)
                        horizontalLineToRelative(14f)
                        verticalLineToRelative(2f)
                        lineTo(3f, 23f)
                        close()
                        moveTo(17f, 15f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(6f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(3f, 13f)
                        horizontalLineToRelative(14f)
                        verticalLineToRelative(2f)
                        lineTo(3f, 15f)
                        close()
                    }
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(9f, 7f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(14f)
                        horizontalLineTo(9f)
                        close()
                    }
                }
                .build()

        return _Blocks!!
    }

@Suppress("ObjectPropertyName") private var _Blocks: ImageVector? = null
