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
                    path(
                        stroke = SolidColor(Color.Black),
                        strokeLineWidth = 2f,
                        strokeLineCap = StrokeCap.Round,
                        strokeLineJoin = StrokeJoin.Round,
                    ) {
                        moveTo(9.671f, 4.136f)
                        arcToRelative(
                            2.34f,
                            2.34f,
                            0f,
                            isMoreThanHalf = false,
                            isPositiveArc = true,
                            4.659f,
                            0f,
                        )
                        arcToRelative(
                            2.34f,
                            2.34f,
                            0f,
                            isMoreThanHalf = false,
                            isPositiveArc = false,
                            3.319f,
                            1.915f,
                        )
                        arcToRelative(
                            2.34f,
                            2.34f,
                            0f,
                            isMoreThanHalf = false,
                            isPositiveArc = true,
                            2.33f,
                            4.033f,
                        )
                        arcToRelative(
                            2.34f,
                            2.34f,
                            0f,
                            isMoreThanHalf = false,
                            isPositiveArc = false,
                            0f,
                            3.831f,
                        )
                        arcToRelative(
                            2.34f,
                            2.34f,
                            0f,
                            isMoreThanHalf = false,
                            isPositiveArc = true,
                            -2.33f,
                            4.033f,
                        )
                        arcToRelative(
                            2.34f,
                            2.34f,
                            0f,
                            isMoreThanHalf = false,
                            isPositiveArc = false,
                            -3.319f,
                            1.915f,
                        )
                        arcToRelative(
                            2.34f,
                            2.34f,
                            0f,
                            isMoreThanHalf = false,
                            isPositiveArc = true,
                            -4.659f,
                            0f,
                        )
                        arcToRelative(
                            2.34f,
                            2.34f,
                            0f,
                            isMoreThanHalf = false,
                            isPositiveArc = false,
                            -3.32f,
                            -1.915f,
                        )
                        arcToRelative(
                            2.34f,
                            2.34f,
                            0f,
                            isMoreThanHalf = false,
                            isPositiveArc = true,
                            -2.33f,
                            -4.033f,
                        )
                        arcToRelative(
                            2.34f,
                            2.34f,
                            0f,
                            isMoreThanHalf = false,
                            isPositiveArc = false,
                            0f,
                            -3.831f,
                        )
                        arcTo(
                            2.34f,
                            2.34f,
                            0f,
                            isMoreThanHalf = false,
                            isPositiveArc = true,
                            6.35f,
                            6.051f,
                        )
                        arcToRelative(
                            2.34f,
                            2.34f,
                            0f,
                            isMoreThanHalf = false,
                            isPositiveArc = false,
                            3.319f,
                            -1.915f,
                        )
                    }
                    path(
                        stroke = SolidColor(Color.Black),
                        strokeLineWidth = 2f,
                        strokeLineCap = StrokeCap.Round,
                        strokeLineJoin = StrokeJoin.Round,
                    ) {
                        moveTo(12f, 12f)
                        moveToRelative(-3f, 0f)
                        arcToRelative(
                            3f,
                            3f,
                            0f,
                            isMoreThanHalf = true,
                            isPositiveArc = true,
                            6f,
                            0f,
                        )
                        arcToRelative(
                            3f,
                            3f,
                            0f,
                            isMoreThanHalf = true,
                            isPositiveArc = true,
                            -6f,
                            0f,
                        )
                    }
                }
                .build()

        return _Settings!!
    }

@Suppress("ObjectPropertyName") private var _Settings: ImageVector? = null
