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

val TimbreIcons.Settings: ImageVector
    get() {
        if (_Settings != null) {
            return _Settings!!
        }
        _Settings =
            ImageVector.Builder(
                    name = "Settings",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f,
                )
                .apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(4f, 20f)
                        horizontalLineToRelative(3f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(4f)
                        verticalLineToRelative(4f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(-4f)
                        horizontalLineToRelative(4f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(4f)
                        lineTo(9f, 24f)
                        verticalLineToRelative(-4f)
                        lineTo(7f, 20f)
                        verticalLineToRelative(2f)
                        lineTo(2f, 22f)
                        verticalLineToRelative(-5f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(22f, 22f)
                        horizontalLineToRelative(-5f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(3f)
                        verticalLineToRelative(-3f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(6f, 11f)
                        lineTo(2f, 11f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(4f)
                        verticalLineToRelative(4f)
                        lineTo(4f, 17f)
                        verticalLineToRelative(-2f)
                        lineTo(0f, 15f)
                        lineTo(0f, 9f)
                        horizontalLineToRelative(4f)
                        lineTo(4f, 7f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(20f, 9f)
                        horizontalLineToRelative(4f)
                        verticalLineToRelative(6f)
                        horizontalLineToRelative(-4f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(-4f)
                        horizontalLineToRelative(4f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(-4f)
                        lineTo(18f, 7f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(14f, 16f)
                        horizontalLineToRelative(-4f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(4f)
                        close()
                        moveTo(10f, 14f)
                        lineTo(8f, 14f)
                        verticalLineToRelative(-4f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(16f, 14f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(-4f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(14f, 10f)
                        horizontalLineToRelative(-4f)
                        lineTo(10f, 8f)
                        horizontalLineToRelative(4f)
                        close()
                        moveTo(7f, 4f)
                        lineTo(4f, 4f)
                        verticalLineToRelative(3f)
                        lineTo(2f, 7f)
                        lineTo(2f, 2f)
                        horizontalLineToRelative(5f)
                        close()
                        moveTo(15f, 4f)
                        horizontalLineToRelative(2f)
                        lineTo(17f, 2f)
                        horizontalLineToRelative(5f)
                        verticalLineToRelative(5f)
                        horizontalLineToRelative(-2f)
                        lineTo(20f, 4f)
                        horizontalLineToRelative(-3f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-4f)
                        lineTo(13f, 2f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(4f)
                        lineTo(7f, 6f)
                        lineTo(7f, 4f)
                        horizontalLineToRelative(2f)
                        lineTo(9f, 0f)
                        horizontalLineToRelative(6f)
                        close()
                    }
                }
                .build()

        return _Settings!!
    }

@Suppress("ObjectPropertyName") private var _Settings: ImageVector? = null
