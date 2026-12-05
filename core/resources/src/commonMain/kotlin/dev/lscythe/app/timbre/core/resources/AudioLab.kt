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

package dev.lscythe.app.timbre.core.resources

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

val TimbreIcons.AudioLab: ImageVector
    get() {
        if (_AudioLab != null) {
            return _AudioLab!!
        }
        _AudioLab =
            ImageVector.Builder(
                    name = "AudioLab",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f,
                )
                .apply {
                    path(
                        stroke = SolidColor(Color.Black),
                        strokeLineWidth = 2f,
                        strokeLineCap = StrokeCap.Round,
                        strokeLineJoin = StrokeJoin.Round,
                    ) {
                        moveTo(10.586f, 21.414f)
                        arcToRelative(
                            2f,
                            2f,
                            0f,
                            isMoreThanHalf = false,
                            isPositiveArc = false,
                            3.378f,
                            -1.791f,
                        )
                        lineTo(11.036f, 4.377f)
                        arcToRelative(
                            2f,
                            2f,
                            0f,
                            isMoreThanHalf = true,
                            isPositiveArc = true,
                            3.378f,
                            1.037f,
                        )
                        curveTo(12.414f, 7.414f, 7f, 8f, 7f, 13f)
                        arcToRelative(
                            5f,
                            5f,
                            0f,
                            isMoreThanHalf = false,
                            isPositiveArc = false,
                            5f,
                            5f,
                        )
                        arcToRelative(
                            5f,
                            4f,
                            0f,
                            isMoreThanHalf = false,
                            isPositiveArc = false,
                            5f,
                            -4f,
                        )
                        arcToRelative(
                            3f,
                            3f,
                            0f,
                            isMoreThanHalf = false,
                            isPositiveArc = false,
                            -3f,
                            -3f,
                        )
                        arcToRelative(
                            3f,
                            2f,
                            0f,
                            isMoreThanHalf = false,
                            isPositiveArc = false,
                            -3f,
                            2f,
                        )
                    }
                }
                .build()

        return _AudioLab!!
    }

@Suppress("ObjectPropertyName") private var _AudioLab: ImageVector? = null
