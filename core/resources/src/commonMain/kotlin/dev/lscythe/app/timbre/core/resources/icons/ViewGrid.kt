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

val TimbreIcons.ViewGrid: ImageVector
    get() {
        if (_ViewGrid != null) {
            return _ViewGrid!!
        }
        _ViewGrid =
            ImageVector.Builder(
                    name = "ViewGrid",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f,
                )
                .apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(4f, 2f)
                        horizontalLineTo(8f)
                        verticalLineTo(4f)
                        horizontalLineTo(10f)
                        verticalLineTo(8f)
                        horizontalLineTo(8f)
                        verticalLineTo(10f)
                        horizontalLineTo(4f)
                        verticalLineTo(8f)
                        horizontalLineTo(2f)
                        verticalLineTo(4f)
                        horizontalLineTo(4f)
                        close()
                        moveTo(16f, 2f)
                        horizontalLineTo(20f)
                        verticalLineTo(4f)
                        horizontalLineTo(22f)
                        verticalLineTo(8f)
                        horizontalLineTo(20f)
                        verticalLineTo(10f)
                        horizontalLineTo(16f)
                        verticalLineTo(8f)
                        horizontalLineTo(14f)
                        verticalLineTo(4f)
                        horizontalLineTo(16f)
                        close()
                        moveTo(4f, 14f)
                        horizontalLineTo(8f)
                        verticalLineTo(16f)
                        horizontalLineTo(10f)
                        verticalLineTo(20f)
                        horizontalLineTo(8f)
                        verticalLineTo(22f)
                        horizontalLineTo(4f)
                        verticalLineTo(20f)
                        horizontalLineTo(2f)
                        verticalLineTo(16f)
                        horizontalLineTo(4f)
                        close()
                        moveTo(16f, 14f)
                        horizontalLineTo(20f)
                        verticalLineTo(16f)
                        horizontalLineTo(22f)
                        verticalLineTo(20f)
                        horizontalLineTo(20f)
                        verticalLineTo(22f)
                        horizontalLineTo(16f)
                        verticalLineTo(20f)
                        horizontalLineTo(14f)
                        verticalLineTo(16f)
                        horizontalLineTo(16f)
                        close()
                    }
                }
                .build()

        return _ViewGrid!!
    }

@Suppress("ObjectPropertyName") private var _ViewGrid: ImageVector? = null
