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

val TimbreIcons.Discover: ImageVector
    get() {
        if (_Discover != null) {
            return _Discover!!
        }
        _Discover =
            ImageVector.Builder(
                    name = "Discover",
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
                        moveTo(16.005f, 15.108f)
                        arcToRelative(
                            5.041f,
                            6.52f,
                            28.25f,
                            isMoreThanHalf = false,
                            isPositiveArc = false,
                            -8.008f,
                            -6.217f,
                        )
                        arcToRelative(
                            5.041f,
                            6.52f,
                            28.25f,
                            isMoreThanHalf = false,
                            isPositiveArc = false,
                            8.008f,
                            6.217f,
                        )
                        arcTo(
                            11.884f,
                            7.288f,
                            -60.76f,
                            isMoreThanHalf = false,
                            isPositiveArc = true,
                            4.029f,
                            7.001f,
                        )
                        moveTo(17f, 21f)
                        horizontalLineToRelative(0.01f)
                        moveTo(7f, 3f)
                        horizontalLineToRelative(0.01f)
                    }
                    path(
                        stroke = SolidColor(Color.Black),
                        strokeLineWidth = 2f,
                        strokeLineCap = StrokeCap.Round,
                        strokeLineJoin = StrokeJoin.Round,
                    ) {
                        moveTo(7.997f, 8.891f)
                        arcToRelative(
                            11.885f,
                            7.288f,
                            -60.756f,
                            isMoreThanHalf = false,
                            isPositiveArc = true,
                            11.977f,
                            8.107f,
                        )
                    }
                    path(
                        fill = SolidColor(Color.Black),
                        stroke = SolidColor(Color.Black),
                        strokeLineWidth = 2f,
                        strokeLineCap = StrokeCap.Round,
                        strokeLineJoin = StrokeJoin.Round,
                    ) {
                        moveTo(12f, 12f)
                        moveToRelative(-1f, 0f)
                        arcToRelative(
                            1f,
                            1f,
                            0f,
                            isMoreThanHalf = true,
                            isPositiveArc = true,
                            2f,
                            0f,
                        )
                        arcToRelative(
                            1f,
                            1f,
                            0f,
                            isMoreThanHalf = true,
                            isPositiveArc = true,
                            -2f,
                            0f,
                        )
                    }
                }
                .build()

        return _Discover!!
    }

@Suppress("ObjectPropertyName") private var _Discover: ImageVector? = null
