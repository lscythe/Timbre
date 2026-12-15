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

val TimbreIcons.OpenSubsonic: ImageVector
    get() {
        if (_OpenSubsonic != null) {
            return _OpenSubsonic!!
        }
        _OpenSubsonic =
            ImageVector.Builder(
                    name = "OpenSubsonic",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f,
                )
                .apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(6f, 4f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(4f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(9f, 7f)
                        horizontalLineToRelative(5f)
                        verticalLineToRelative(1f)
                        horizontalLineToRelative(-5f)
                        close()
                        moveTo(6f, 8f)
                        horizontalLineToRelative(10f)
                        verticalLineToRelative(1f)
                        horizontalLineToRelative(-10f)
                        close()
                        moveTo(6f, 9f)
                        horizontalLineToRelative(11f)
                        verticalLineToRelative(1f)
                        horizontalLineToRelative(-11f)
                        close()
                        moveTo(5f, 10f)
                        horizontalLineToRelative(13f)
                        verticalLineToRelative(1f)
                        horizontalLineToRelative(-13f)
                        close()
                        moveTo(4f, 11f)
                        horizontalLineToRelative(17f)
                        verticalLineToRelative(1f)
                        horizontalLineToRelative(-17f)
                        close()
                        moveTo(3f, 12f)
                        horizontalLineToRelative(19f)
                        verticalLineToRelative(1f)
                        horizontalLineToRelative(-19f)
                        close()
                        moveTo(0f, 13f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(3f, 13f)
                        horizontalLineToRelative(20f)
                        verticalLineToRelative(1f)
                        horizontalLineToRelative(-20f)
                        close()
                        moveTo(3f, 14f)
                        horizontalLineToRelative(3f)
                        verticalLineToRelative(1f)
                        horizontalLineToRelative(-3f)
                        close()
                        moveTo(8f, 14f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(3f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(12f, 14f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(3f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(16f, 14f)
                        horizontalLineToRelative(7f)
                        verticalLineToRelative(3f)
                        horizontalLineToRelative(-7f)
                        close()
                        moveTo(0f, 15f)
                        horizontalLineToRelative(6f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-6f)
                        close()
                        moveTo(0f, 17f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(3f, 17f)
                        horizontalLineToRelative(20f)
                        verticalLineToRelative(1f)
                        horizontalLineToRelative(-20f)
                        close()
                        moveTo(3f, 18f)
                        horizontalLineToRelative(19f)
                        verticalLineToRelative(1f)
                        horizontalLineToRelative(-19f)
                        close()
                        moveTo(4f, 19f)
                        horizontalLineToRelative(17f)
                        verticalLineToRelative(1f)
                        horizontalLineToRelative(-17f)
                        close()
                        moveTo(6f, 20f)
                        horizontalLineToRelative(13f)
                        verticalLineToRelative(1f)
                        horizontalLineToRelative(-13f)
                        close()
                    }
                }
                .build()

        return _OpenSubsonic!!
    }

@Suppress("ObjectPropertyName") private var _OpenSubsonic: ImageVector? = null
