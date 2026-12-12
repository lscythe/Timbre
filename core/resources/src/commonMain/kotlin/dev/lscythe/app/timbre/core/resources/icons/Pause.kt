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

val TimbreIcons.Pause: ImageVector
    get() {
        if (_Pause != null) {
            return _Pause!!
        }
        _Pause =
            ImageVector.Builder(
                    name = "Pause",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f,
                )
                .apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(10f, 20f)
                        lineTo(4f, 20f)
                        lineTo(4f, 4f)
                        horizontalLineToRelative(6f)
                        close()
                        moveTo(18f, 4f)
                        verticalLineToRelative(16f)
                        horizontalLineToRelative(-6f)
                        lineTo(12f, 4f)
                        close()
                        moveTo(14f, 6f)
                        verticalLineToRelative(12f)
                        horizontalLineToRelative(2f)
                        lineTo(16f, 6f)
                        close()
                        moveTo(6f, 18f)
                        horizontalLineToRelative(2f)
                        lineTo(8f, 6f)
                        lineTo(6f, 6f)
                        close()
                    }
                }
                .build()

        return _Pause!!
    }

@Suppress("ObjectPropertyName") private var _Pause: ImageVector? = null
