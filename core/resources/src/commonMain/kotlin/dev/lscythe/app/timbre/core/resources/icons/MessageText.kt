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

val TimbreIcons.MessageText: ImageVector
    get() {
        if (_MessageText != null) {
            return _MessageText!!
        }
        _MessageText =
            ImageVector.Builder(
                    name = "MessageText",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f,
                )
                .apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(20f, 2f)
                        lineTo(4f, 2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(16f)
                        close()
                        moveTo(20f, 16f)
                        lineTo(6f, 16f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(14f)
                        close()
                        moveTo(22f, 4f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(12f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(4f, 4f)
                        lineTo(2f, 4f)
                        verticalLineToRelative(18f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(6f, 18f)
                        lineTo(4f, 18f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(6f, 12f)
                        horizontalLineToRelative(4f)
                        verticalLineToRelative(2f)
                        lineTo(6f, 14f)
                        close()
                        moveTo(6f, 8f)
                        horizontalLineToRelative(8f)
                        verticalLineToRelative(2f)
                        lineTo(6f, 10f)
                        close()
                    }
                }
                .build()

        return _MessageText!!
    }

@Suppress("ObjectPropertyName") private var _MessageText: ImageVector? = null
