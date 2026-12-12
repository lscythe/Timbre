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

val TimbreIcons.InfoBox: ImageVector
    get() {
        if (_InfoBox != null) {
            return _InfoBox!!
        }
        _InfoBox =
            ImageVector.Builder(
                    name = "InfoBox",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f,
                )
                .apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(4f, 2f)
                        horizontalLineToRelative(16f)
                        verticalLineToRelative(2f)
                        lineTo(4f, 4f)
                        close()
                        moveTo(4f, 20f)
                        horizontalLineToRelative(16f)
                        verticalLineToRelative(2f)
                        lineTo(4f, 22f)
                        close()
                        moveTo(2f, 4f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(16f)
                        lineTo(2f, 20f)
                        close()
                        moveTo(20f, 4f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(16f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(11f, 9f)
                        horizontalLineToRelative(2f)
                        lineTo(13f, 7f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(11f, 17f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(-6f)
                        horizontalLineToRelative(-2f)
                        close()
                    }
                }
                .build()

        return _InfoBox!!
    }

@Suppress("ObjectPropertyName") private var _InfoBox: ImageVector? = null
