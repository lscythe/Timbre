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

val TimbreIcons.ArrowUpWideNarrow: ImageVector
    get() {
        if (_ArrowUpWideNarrow != null) {
            return _ArrowUpWideNarrow!!
        }
        _ArrowUpWideNarrow =
            ImageVector.Builder(
                    name = "ArrowUpWideNarrow",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f,
                )
                .apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(6f, 21f)
                        horizontalLineToRelative(2f)
                        verticalLineTo(3f)
                        horizontalLineTo(6f)
                        close()
                    }
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(4f, 7f)
                        horizontalLineToRelative(6f)
                        lineTo(10f, 5f)
                        lineTo(4f, 5f)
                        close()
                        moveTo(2f, 9f)
                        horizontalLineToRelative(10f)
                        lineTo(12f, 7f)
                        lineTo(2f, 7f)
                        close()
                        moveTo(10f, 21f)
                        horizontalLineToRelative(6f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(-6f)
                        close()
                        moveTo(10f, 17f)
                        horizontalLineToRelative(9f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(-9f)
                        close()
                        moveTo(10f, 13f)
                        horizontalLineToRelative(12f)
                        verticalLineToRelative(-2f)
                        lineTo(10f, 11f)
                        close()
                    }
                }
                .build()

        return _ArrowUpWideNarrow!!
    }

@Suppress("ObjectPropertyName") private var _ArrowUpWideNarrow: ImageVector? = null
