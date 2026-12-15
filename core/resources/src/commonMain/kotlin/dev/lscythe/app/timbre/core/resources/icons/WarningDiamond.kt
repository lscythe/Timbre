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

val TimbreIcons.WarningDiamond: ImageVector
    get() {
        if (_WarningDiamond != null) {
            return _WarningDiamond!!
        }
        _WarningDiamond =
            ImageVector.Builder(
                    name = "WarningDiamond",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f,
                )
                .apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(2f, 10f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        lineTo(2f, 12f)
                        close()
                        moveTo(2f, 14f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(-2f)
                        lineTo(2f, 12f)
                        close()
                        moveTo(22f, 10f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(22f, 14f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(4f, 8f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        lineTo(4f, 10f)
                        close()
                        moveTo(4f, 16f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(-2f)
                        lineTo(4f, 14f)
                        close()
                        moveTo(20f, 8f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(20f, 16f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(6f, 6f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        lineTo(6f, 8f)
                        close()
                        moveTo(6f, 18f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(-2f)
                        lineTo(6f, 16f)
                        close()
                        moveTo(18f, 6f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(18f, 18f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(8f, 4f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        lineTo(8f, 6f)
                        close()
                        moveTo(8f, 20f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(-2f)
                        lineTo(8f, 18f)
                        close()
                        moveTo(16f, 4f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(16f, 20f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(10f, 2f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(10f, 22f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(14f, 2f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(14f, 22f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(11f, 17f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(11f, 13f)
                        horizontalLineToRelative(2f)
                        lineTo(13f, 7f)
                        horizontalLineToRelative(-2f)
                        close()
                    }
                }
                .build()

        return _WarningDiamond!!
    }

@Suppress("ObjectPropertyName") private var _WarningDiamond: ImageVector? = null
