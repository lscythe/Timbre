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

val TimbreIcons.Drum: ImageVector
    get() {
        if (_Drum != null) {
            return _Drum!!
        }
        _Drum =
            ImageVector.Builder(
                    name = "Drum",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f,
                )
                .apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(8f, 3f)
                        horizontalLineToRelative(8f)
                        verticalLineToRelative(2f)
                        lineTo(8f, 5f)
                        close()
                        moveTo(8f, 13f)
                        horizontalLineToRelative(8f)
                        verticalLineToRelative(2f)
                        lineTo(8f, 15f)
                        close()
                        moveTo(8f, 19f)
                        horizontalLineToRelative(8f)
                        verticalLineToRelative(2f)
                        lineTo(8f, 21f)
                        close()
                        moveTo(4f, 11f)
                        horizontalLineToRelative(4f)
                        verticalLineToRelative(2f)
                        lineTo(4f, 13f)
                        close()
                        moveTo(4f, 17f)
                        horizontalLineToRelative(4f)
                        verticalLineToRelative(2f)
                        lineTo(4f, 19f)
                        close()
                        moveTo(20f, 11f)
                        horizontalLineToRelative(-4f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(4f)
                        close()
                        moveTo(20f, 17f)
                        horizontalLineToRelative(-4f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(4f)
                        close()
                        moveTo(2f, 7f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(4f)
                        lineTo(2f, 11f)
                        close()
                        moveTo(2f, 11f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(6f)
                        lineTo(2f, 17f)
                        close()
                        moveTo(22f, 7f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(4f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(22f, 11f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(6f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(6f, 5f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        lineTo(6f, 7f)
                        close()
                        moveTo(4f, 3f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        lineTo(4f, 5f)
                        close()
                        moveTo(2f, 1f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        lineTo(2f, 3f)
                        close()
                        moveTo(8f, 7f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        lineTo(8f, 9f)
                        close()
                        moveTo(12f, 9f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(14f, 7f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(16f, 5f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(18f, 3f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        close()
                    }
                }
                .build()

        return _Drum!!
    }

@Suppress("ObjectPropertyName") private var _Drum: ImageVector? = null
