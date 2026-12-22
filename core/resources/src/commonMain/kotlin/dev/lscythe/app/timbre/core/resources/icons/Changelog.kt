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

val TimbreIcons.Changelog: ImageVector
    get() {
        if (_Changelog != null) {
            return _Changelog!!
        }
        _Changelog =
            ImageVector.Builder(
                    name = "Changelog",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f,
                )
                .apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(6f, 8f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(12f)
                        lineTo(6f, 20f)
                        close()
                        moveTo(2f, 4f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(12f)
                        lineTo(2f, 16f)
                        close()
                        moveTo(20f, 8f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(8f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(8f, 6f)
                        horizontalLineToRelative(12f)
                        verticalLineToRelative(2f)
                        lineTo(8f, 8f)
                        close()
                        moveTo(4f, 2f)
                        horizontalLineToRelative(12f)
                        verticalLineToRelative(2f)
                        lineTo(4f, 4f)
                        close()
                        moveTo(18f, 16f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(16f, 18f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(8f, 20f)
                        horizontalLineToRelative(8f)
                        verticalLineToRelative(2f)
                        lineTo(8f, 22f)
                        close()
                        moveTo(14f, 14f)
                        horizontalLineToRelative(6f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-6f)
                        close()
                    }
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(14f, 14f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(6f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(16f, 4f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(4f, 16f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        lineTo(4f, 18f)
                        close()
                    }
                }
                .build()

        return _Changelog!!
    }

@Suppress("ObjectPropertyName") private var _Changelog: ImageVector? = null
