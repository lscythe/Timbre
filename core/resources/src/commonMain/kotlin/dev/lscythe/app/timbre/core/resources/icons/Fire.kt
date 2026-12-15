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

val TimbreIcons.Fire: ImageVector
    get() {
        if (_Fire != null) {
            return _Fire!!
        }
        _Fire =
            ImageVector.Builder(
                    name = "Fire",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f,
                )
                .apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(9f, 2f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(4f)
                        lineTo(9f, 6f)
                        close()
                        moveTo(7f, 6f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        lineTo(7f, 8f)
                        close()
                        moveTo(5f, 8f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        lineTo(5f, 10f)
                        close()
                        moveTo(13f, 10f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(15f, 8f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(17f, 10f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(19f, 12f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(6f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(3f, 10f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(8f)
                        lineTo(3f, 18f)
                        close()
                        moveTo(11f, 6f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(4f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(17f, 18f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(7f, 20f)
                        horizontalLineToRelative(10f)
                        verticalLineToRelative(2f)
                        lineTo(7f, 22f)
                        close()
                        moveTo(5f, 18f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        lineTo(5f, 20f)
                        close()
                        moveTo(9f, 16f)
                        horizontalLineToRelative(6f)
                        verticalLineToRelative(4f)
                        lineTo(9f, 20f)
                        close()
                    }
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(11f, 14f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(3f)
                        horizontalLineToRelative(-2f)
                        close()
                    }
                }
                .build()

        return _Fire!!
    }

@Suppress("ObjectPropertyName") private var _Fire: ImageVector? = null
