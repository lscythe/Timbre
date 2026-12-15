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

val TimbreIcons.Plex: ImageVector
    get() {
        if (_Plex != null) {
            return _Plex!!
        }
        _Plex =
            ImageVector.Builder(
                    name = "Plex",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f,
                )
                .apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(6f, 1f)
                        horizontalLineTo(12f)
                        verticalLineTo(4f)
                        horizontalLineTo(14f)
                        verticalLineTo(7f)
                        horizontalLineTo(16f)
                        verticalLineTo(10f)
                        horizontalLineTo(18f)
                        verticalLineTo(14f)
                        horizontalLineTo(16f)
                        verticalLineTo(17f)
                        horizontalLineTo(14f)
                        verticalLineTo(20f)
                        horizontalLineTo(12f)
                        verticalLineTo(23f)
                        horizontalLineTo(6f)
                        verticalLineTo(20f)
                        horizontalLineTo(8f)
                        verticalLineTo(17f)
                        horizontalLineTo(10f)
                        verticalLineTo(14f)
                        horizontalLineTo(12f)
                        verticalLineTo(10f)
                        horizontalLineTo(10f)
                        verticalLineTo(7f)
                        horizontalLineTo(8f)
                        verticalLineTo(4f)
                        horizontalLineTo(6f)
                        close()
                    }
                }
                .build()

        return _Plex!!
    }

@Suppress("ObjectPropertyName") private var _Plex: ImageVector? = null
