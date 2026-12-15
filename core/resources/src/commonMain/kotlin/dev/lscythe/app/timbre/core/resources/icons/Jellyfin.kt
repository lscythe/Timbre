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

val TimbreIcons.Jellyfin: ImageVector
    get() {
        if (_Jellyfin != null) {
            return _Jellyfin!!
        }
        _Jellyfin =
            ImageVector.Builder(
                    name = "Jellyfin",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f,
                )
                .apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(10f, 1f)
                        horizontalLineTo(14f)
                        verticalLineTo(2f)
                        horizontalLineTo(15f)
                        verticalLineTo(3f)
                        horizontalLineTo(16f)
                        verticalLineTo(5f)
                        horizontalLineTo(17f)
                        verticalLineTo(6f)
                        horizontalLineTo(18f)
                        verticalLineTo(8f)
                        horizontalLineTo(19f)
                        verticalLineTo(10f)
                        horizontalLineTo(20f)
                        verticalLineTo(12f)
                        horizontalLineTo(21f)
                        verticalLineTo(14f)
                        horizontalLineTo(22f)
                        verticalLineTo(16f)
                        horizontalLineTo(23f)
                        verticalLineTo(22f)
                        horizontalLineTo(22f)
                        verticalLineTo(23f)
                        horizontalLineTo(2f)
                        verticalLineTo(22f)
                        horizontalLineTo(1f)
                        verticalLineTo(16f)
                        horizontalLineTo(2f)
                        verticalLineTo(14f)
                        horizontalLineTo(3f)
                        verticalLineTo(12f)
                        horizontalLineTo(4f)
                        verticalLineTo(10f)
                        horizontalLineTo(5f)
                        verticalLineTo(8f)
                        horizontalLineTo(6f)
                        verticalLineTo(6f)
                        horizontalLineTo(7f)
                        verticalLineTo(5f)
                        horizontalLineTo(8f)
                        verticalLineTo(3f)
                        horizontalLineTo(9f)
                        verticalLineTo(2f)
                        horizontalLineTo(10f)
                        close()
                        moveTo(11f, 5f)
                        verticalLineTo(6f)
                        horizontalLineTo(10f)
                        verticalLineTo(7f)
                        horizontalLineTo(9f)
                        verticalLineTo(9f)
                        horizontalLineTo(8f)
                        verticalLineTo(11f)
                        horizontalLineTo(7f)
                        verticalLineTo(13f)
                        horizontalLineTo(6f)
                        verticalLineTo(15f)
                        horizontalLineTo(5f)
                        verticalLineTo(17f)
                        horizontalLineTo(4f)
                        verticalLineTo(19f)
                        horizontalLineTo(5f)
                        verticalLineTo(20f)
                        horizontalLineTo(19f)
                        verticalLineTo(19f)
                        horizontalLineTo(20f)
                        verticalLineTo(17f)
                        horizontalLineTo(19f)
                        verticalLineTo(15f)
                        horizontalLineTo(18f)
                        verticalLineTo(13f)
                        horizontalLineTo(17f)
                        verticalLineTo(11f)
                        horizontalLineTo(16f)
                        verticalLineTo(9f)
                        horizontalLineTo(15f)
                        verticalLineTo(7f)
                        horizontalLineTo(14f)
                        verticalLineTo(6f)
                        horizontalLineTo(13f)
                        verticalLineTo(5f)
                        close()
                        moveTo(11f, 9f)
                        horizontalLineTo(13f)
                        verticalLineTo(11f)
                        horizontalLineTo(14f)
                        verticalLineTo(13f)
                        horizontalLineTo(15f)
                        verticalLineTo(15f)
                        horizontalLineTo(16f)
                        verticalLineTo(18f)
                        horizontalLineTo(8f)
                        verticalLineTo(15f)
                        horizontalLineTo(9f)
                        verticalLineTo(13f)
                        horizontalLineTo(10f)
                        verticalLineTo(11f)
                        horizontalLineTo(11f)
                        close()
                    }
                }
                .build()

        return _Jellyfin!!
    }

@Suppress("ObjectPropertyName") private var _Jellyfin: ImageVector? = null
