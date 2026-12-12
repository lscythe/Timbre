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

val TimbreIcons.ViewList: ImageVector
    get() {
        if (_ViewList != null) {
            return _ViewList!!
        }
        _ViewList =
            ImageVector.Builder(
                    name = "ViewList",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f,
                )
                .apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(7f, 1f)
                        horizontalLineTo(17f)
                        verticalLineTo(3f)
                        horizontalLineTo(19f)
                        verticalLineTo(5f)
                        horizontalLineTo(17f)
                        verticalLineTo(7f)
                        horizontalLineTo(7f)
                        verticalLineTo(5f)
                        horizontalLineTo(5f)
                        verticalLineTo(3f)
                        horizontalLineTo(7f)
                        close()
                        moveTo(7f, 9f)
                        horizontalLineTo(17f)
                        verticalLineTo(11f)
                        horizontalLineTo(19f)
                        verticalLineTo(13f)
                        horizontalLineTo(17f)
                        verticalLineTo(15f)
                        horizontalLineTo(7f)
                        verticalLineTo(13f)
                        horizontalLineTo(5f)
                        verticalLineTo(11f)
                        horizontalLineTo(7f)
                        close()
                        moveTo(7f, 17f)
                        horizontalLineTo(17f)
                        verticalLineTo(19f)
                        horizontalLineTo(19f)
                        verticalLineTo(21f)
                        horizontalLineTo(17f)
                        verticalLineTo(23f)
                        horizontalLineTo(7f)
                        verticalLineTo(21f)
                        horizontalLineTo(5f)
                        verticalLineTo(19f)
                        horizontalLineTo(7f)
                        close()
                    }
                }
                .build()

        return _ViewList!!
    }

@Suppress("ObjectPropertyName") private var _ViewList: ImageVector? = null
