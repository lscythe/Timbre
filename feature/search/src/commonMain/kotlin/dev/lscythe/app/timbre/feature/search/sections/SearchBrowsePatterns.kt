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

package dev.lscythe.app.timbre.feature.search.sections

import dev.lscythe.app.timbre.core.designsystem.glyph.GlyphDot
import dev.lscythe.app.timbre.core.designsystem.glyph.GlyphPattern
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.collections.immutable.toImmutableList

private const val GRID_UNITS = 104f
private const val CENTER = 52f
private const val TWO_PI = (2.0 * PI).toFloat()

private const val HALFTONE_SIDE = 7
private const val HALFTONE_ORIGIN = 10f
private const val HALFTONE_STEP = 14f
private const val HALFTONE_MIN_DIAMETER = 2f
private const val HALFTONE_GROWTH = 9f

private const val BURST_RAYS = 12
private const val BURST_RINGS = 4
private const val BURST_INNER_DISTANCE = 18f
private const val BURST_RING_STEP = 9f
private const val BURST_DIAMETER = 8f
private const val BURST_SHRINK = 1.5f
private const val BURST_CORE_DIAMETER = 14f

private const val GRID_SIDE = 6
private const val GRID_ORIGIN = 12f
private const val GRID_STEP = 16f
private const val GRID_LARGE_DIAMETER = 9f
private const val GRID_SMALL_DIAMETER = 5f
private const val GRID_LARGE_EVERY = 3
private const val GRID_ACCENT_CELL = 2 * GRID_SIDE + 3

private val EqualizerHeights = listOf(3, 5, 7, 4, 8, 6, 3, 5, 2)
private const val EQUALIZER_ACCENT_COLUMN = 4
private const val EQUALIZER_ORIGIN_X = 8f
private const val EQUALIZER_STEP = 11f
private const val EQUALIZER_BASELINE = 96f
private const val EQUALIZER_DIAMETER = 7f

private const val SPIRAL_DOTS = 46
private const val SPIRAL_TURN = 0.42f
private const val SPIRAL_START = 4f
private const val SPIRAL_GROWTH = 0.95f
private const val SPIRAL_DIAMETER = 3f
private const val SPIRAL_DIAMETER_GROWTH = 0.12f
private const val SPIRAL_CORE_DIAMETER = 10f

private val Rings = listOf(46f to 22, 32f to 16, 18f to 10)
private const val RING_DIAMETER = 6f
private const val RING_CORE_DIAMETER = 16f

internal enum class BrowsePattern {
    HALFTONE,
    BURST,
    GRID,
    EQUALIZER,
    SPIRAL,
    RINGS,
}

internal fun buildBrowsePattern(pattern: BrowsePattern): GlyphPattern {
    val dots =
        when (pattern) {
            BrowsePattern.HALFTONE -> halftoneDots()
            BrowsePattern.BURST -> burstDots()
            BrowsePattern.GRID -> gridDots()
            BrowsePattern.EQUALIZER -> equalizerDots()
            BrowsePattern.SPIRAL -> spiralDots()
            BrowsePattern.RINGS -> ringDots()
        }
    return GlyphPattern(dots.toImmutableList())
}

private fun dot(x: Float, y: Float, diameter: Float, isAccent: Boolean = false) =
    GlyphDot(
        x = x / GRID_UNITS,
        y = y / GRID_UNITS,
        radius = diameter / 2 / GRID_UNITS,
        isAccent = isAccent,
    )

private fun polarDot(angle: Float, distance: Float, diameter: Float) =
    dot(CENTER + distance * cos(angle), CENTER + distance * sin(angle), diameter)

private fun coreDot(diameter: Float) = dot(CENTER, CENTER, diameter, isAccent = true)

private fun halftoneDots(): List<GlyphDot> =
    List(HALFTONE_SIDE * HALFTONE_SIDE) { cell ->
        val row = cell / HALFTONE_SIDE
        val column = cell % HALFTONE_SIDE
        val weight = (row + HALFTONE_SIDE - 1 - column).toFloat() / (2 * (HALFTONE_SIDE - 1))
        dot(
            x = HALFTONE_ORIGIN + column * HALFTONE_STEP,
            y = HALFTONE_ORIGIN + row * HALFTONE_STEP,
            diameter = HALFTONE_MIN_DIAMETER + HALFTONE_GROWTH * weight,
            isAccent = row == HALFTONE_SIDE - 1 && column == 0,
        )
    }

private fun burstDots(): List<GlyphDot> =
    List(BURST_RAYS * BURST_RINGS) { index ->
        val ring = index % BURST_RINGS
        polarDot(
            angle = TWO_PI * (index / BURST_RINGS) / BURST_RAYS,
            distance = BURST_INNER_DISTANCE + ring * BURST_RING_STEP,
            diameter = BURST_DIAMETER - ring * BURST_SHRINK,
        )
    } + coreDot(BURST_CORE_DIAMETER)

private fun gridDots(): List<GlyphDot> =
    List(GRID_SIDE * GRID_SIDE) { cell ->
        val row = cell / GRID_SIDE
        val column = cell % GRID_SIDE
        val isLarge = (row + column) % GRID_LARGE_EVERY == 0
        dot(
            x = GRID_ORIGIN + column * GRID_STEP,
            y = GRID_ORIGIN + row * GRID_STEP,
            diameter = if (isLarge) GRID_LARGE_DIAMETER else GRID_SMALL_DIAMETER,
            isAccent = cell == GRID_ACCENT_CELL,
        )
    }

private fun equalizerDots(): List<GlyphDot> = EqualizerHeights.flatMapIndexed { column, height ->
    List(height) { row ->
        dot(
            x = EQUALIZER_ORIGIN_X + column * EQUALIZER_STEP,
            y = EQUALIZER_BASELINE - row * EQUALIZER_STEP,
            diameter = EQUALIZER_DIAMETER,
            isAccent = column == EQUALIZER_ACCENT_COLUMN && row == height - 1,
        )
    }
}

private fun spiralDots(): List<GlyphDot> =
    List(SPIRAL_DOTS) { index ->
        polarDot(
            angle = index * SPIRAL_TURN,
            distance = SPIRAL_START + index * SPIRAL_GROWTH,
            diameter = SPIRAL_DIAMETER + index * SPIRAL_DIAMETER_GROWTH,
        )
    } + coreDot(SPIRAL_CORE_DIAMETER)

private fun ringDots(): List<GlyphDot> =
    Rings.flatMap { (distance, count) ->
        List(count) { index -> polarDot(TWO_PI * index / count, distance, RING_DIAMETER) }
    } + coreDot(RING_CORE_DIAMETER)
