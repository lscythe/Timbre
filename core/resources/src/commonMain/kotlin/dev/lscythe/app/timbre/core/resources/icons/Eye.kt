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

val TimbreIcons.Eye: ImageVector
    get() {
        if (_Eye != null) {
            return _Eye!!
        }
        _Eye =
            ImageVector.Builder(
                    name = "Eye",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f,
                )
                .apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(16f, 20f)
                        lineTo(8f, 20f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(8f)
                        close()
                        moveTo(8f, 18f)
                        lineTo(4f, 18f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(4f)
                        close()
                        moveTo(20f, 18f)
                        horizontalLineToRelative(-4f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(4f)
                        close()
                        moveTo(4f, 16f)
                        lineTo(2f, 16f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(14f, 10f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(2f)
                        close()
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(4f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-4f)
                        verticalLineToRelative(-2f)
                        lineTo(8f, 14f)
                        verticalLineToRelative(-4f)
                        horizontalLineToRelative(2f)
                        lineTo(10f, 8f)
                        horizontalLineToRelative(4f)
                        close()
                        moveTo(22f, 16f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(2f, 14f)
                        lineTo(0f, 14f)
                        verticalLineToRelative(-4f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(24f, 14f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(-4f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(4f, 10f)
                        lineTo(2f, 10f)
                        lineTo(2f, 8f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(22f, 10f)
                        horizontalLineToRelative(-2f)
                        lineTo(20f, 8f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(8f, 8f)
                        lineTo(4f, 8f)
                        lineTo(4f, 6f)
                        horizontalLineToRelative(4f)
                        close()
                        moveTo(20f, 8f)
                        horizontalLineToRelative(-4f)
                        lineTo(16f, 6f)
                        horizontalLineToRelative(4f)
                        close()
                        moveTo(16f, 6f)
                        lineTo(8f, 6f)
                        lineTo(8f, 4f)
                        horizontalLineToRelative(8f)
                        close()
                    }
                }
                .build()

        return _Eye!!
    }

@Suppress("ObjectPropertyName") private var _Eye: ImageVector? = null
