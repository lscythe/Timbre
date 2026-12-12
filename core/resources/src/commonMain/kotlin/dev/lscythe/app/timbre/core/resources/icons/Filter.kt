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

val TimbreIcons.Filter: ImageVector
    get() {
        if (_Filter != null) {
            return _Filter!!
        }
        _Filter =
            ImageVector.Builder(
                    name = "Filter",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f,
                )
                .apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(4f, 14f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(6f)
                        lineTo(4f, 20f)
                        close()
                        moveTo(10f, 14f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(6f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(6f, 12f)
                        horizontalLineToRelative(4f)
                        verticalLineToRelative(2f)
                        lineTo(6f, 14f)
                        close()
                        moveTo(6f, 20f)
                        horizontalLineToRelative(4f)
                        verticalLineToRelative(2f)
                        lineTo(6f, 22f)
                        close()
                        moveTo(2f, 16f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        lineTo(2f, 18f)
                        close()
                        moveTo(22f, 8f)
                        horizontalLineToRelative(-4f)
                        lineTo(18f, 6f)
                        horizontalLineToRelative(4f)
                        close()
                    }
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(10f, 16f)
                        horizontalLineToRelative(12f)
                        verticalLineToRelative(2f)
                        lineTo(10f, 18f)
                        close()
                        moveTo(14f, 8f)
                        lineTo(2f, 8f)
                        lineTo(2f, 6f)
                        horizontalLineToRelative(12f)
                        close()
                        moveTo(20f, 4f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        lineTo(18f, 4f)
                        close()
                        moveTo(20f, 10f)
                        lineTo(20f, 8f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(2f)
                        close()
                        moveTo(14f, 2f)
                        horizontalLineToRelative(4f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-4f)
                        close()
                        moveTo(14f, 12f)
                        horizontalLineToRelative(4f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(-4f)
                        close()
                        moveTo(12f, 4f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(12f, 10f)
                        horizontalLineToRelative(2f)
                        lineTo(14f, 8f)
                        horizontalLineToRelative(-2f)
                        close()
                    }
                }
                .build()

        return _Filter!!
    }

@Suppress("ObjectPropertyName") private var _Filter: ImageVector? = null
