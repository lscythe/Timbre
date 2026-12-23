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
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

private const val FIRST_DOT_CENTER = 208f
private const val DOT_SPACING = 76f
private const val DOT_RADIUS = 28f
private const val ACCENT_DOT = '@'

private val AppDotGrid =
    listOf(
        "....#....",
        "..#.#.#..",
        "..#####..",
        ".#######.",
        "####@####",
        ".#######.",
        "..#####..",
        "..#.#.#..",
        "....#....",
    )

val TimbreIcons.App: ImageVector
    get() {
        if (_App != null) {
            return _App!!
        }
        _App = appIcon(name = "App", accent = Color(0xFFFF3B30))

        return _App!!
    }

val TimbreIcons.AppFoss: ImageVector
    get() {
        if (_AppFoss != null) {
            return _AppFoss!!
        }
        _AppFoss = appIcon(name = "AppFoss", accent = Color(0xFFA855F7))

        return _AppFoss!!
    }

private fun appIcon(name: String, accent: Color): ImageVector =
    ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 1024f,
            viewportHeight = 1024f,
        )
        .apply {
            AppDotGrid.forEachIndexed { row, dots ->
                dots.forEachIndexed { column, dot ->
                    if (dot != '.') {
                        path(fill = SolidColor(if (dot == ACCENT_DOT) accent else Color.Black)) {
                            circle(
                                centerX = FIRST_DOT_CENTER + column * DOT_SPACING,
                                centerY = FIRST_DOT_CENTER + row * DOT_SPACING,
                            )
                        }
                    }
                }
            }
        }
        .build()

private fun PathBuilder.circle(centerX: Float, centerY: Float) {
    moveTo(centerX - DOT_RADIUS, centerY)
    arcToRelative(
        DOT_RADIUS,
        DOT_RADIUS,
        0f,
        isMoreThanHalf = true,
        isPositiveArc = true,
        DOT_RADIUS * 2,
        0f,
    )
    arcToRelative(
        DOT_RADIUS,
        DOT_RADIUS,
        0f,
        isMoreThanHalf = true,
        isPositiveArc = true,
        -DOT_RADIUS * 2,
        0f,
    )
}

@Suppress("ObjectPropertyName") private var _App: ImageVector? = null

private var _AppFoss: ImageVector? = null
