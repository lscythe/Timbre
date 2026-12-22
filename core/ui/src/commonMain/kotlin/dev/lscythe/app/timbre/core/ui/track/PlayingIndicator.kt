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

package dev.lscythe.app.timbre.core.ui.track

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.delay

private const val GRID_UNITS = 24f
private const val GROUND_Y = 20
private const val BAR_WIDTH = 6
private const val NOTCH_WIDTH = 2
private const val NOTCH_DROP = 2
private const val PIXEL_STEP = 2
private const val MIN_BAR_HEIGHT = 4
private const val MAX_BAR_HEIGHT = 16
private const val FRAME_DURATION_MS = 120L
private const val PRIMARY_WAVE_SPEED = 0.9
private const val PRIMARY_WAVE_WEIGHT = 0.6
private const val PRIMARY_BAR_PHASE = 2.1
private const val SECONDARY_WAVE_SPEED = 0.37
private const val SECONDARY_WAVE_WEIGHT = 0.4
private const val SECONDARY_BAR_PHASE = 1.3
private const val PLAYING_INDICATOR_ARTWORK_FRACTION = 0.5f
private val PlayingArtworkScrim = Color.Black.copy(alpha = 0.55f)
private val BarLeftEdges = intArrayOf(2, 9, 16)
private val PausedBarHeights = listOf(6, 10, 16)

/** How a track row shows the playing indicator. */
enum class TrackPlaybackState {
    INACTIVE,
    PAUSED,
    PLAYING;

    companion object {
        fun of(isCurrent: Boolean, isPlaybackActive: Boolean): TrackPlaybackState =
            when {
                !isCurrent -> INACTIVE
                isPlaybackActive -> PLAYING
                else -> PAUSED
            }
    }
}

/**
 * Three pixel-art signal bars on a 24-unit grid. While [isPlaying] the bars step between pixel
 * heights out of phase with each other; otherwise they hold the static signal shape.
 */
@Composable
fun PlayingIndicator(
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    color: Color = LocalContentColor.current,
) {
    var frame by remember { mutableIntStateOf(0) }
    LaunchedEffect(isPlaying) {
        if (!isPlaying) return@LaunchedEffect
        while (true) {
            delay(FRAME_DURATION_MS)
            frame++
        }
    }
    Canvas(modifier = modifier) {
        val unit = size.minDimension / GRID_UNITS
        val grid =
            PixelGrid(
                left = (size.width - unit * GRID_UNITS) / 2f,
                top = (size.height - unit * GRID_UNITS) / 2f,
                unit = unit,
            )
        BarLeftEdges.forEachIndexed { bar, left ->
            val height = if (isPlaying) playingBarHeight(frame, bar) else PausedBarHeights[bar]
            drawCells(
                grid = grid,
                color = color,
                left = left,
                right = left + NOTCH_WIDTH,
                top = GROUND_Y - height + NOTCH_DROP,
            )
            drawCells(
                grid = grid,
                color = color,
                left = left + NOTCH_WIDTH,
                right = left + BAR_WIDTH,
                top = GROUND_Y - height,
            )
        }
    }
}

/** Dims artwork clipped to [shape] and centers a white [PlayingIndicator] over it. */
@Composable
fun PlayingArtworkOverlay(
    isPlaying: Boolean,
    shape: Shape,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.clip(shape).background(PlayingArtworkScrim),
        contentAlignment = Alignment.Center,
    ) {
        PlayingIndicator(
            isPlaying = isPlaying,
            color = Color.White,
            modifier = Modifier.fillMaxSize(PLAYING_INDICATOR_ARTWORK_FRACTION),
        )
    }
}

internal fun playingIndicatorBarHeights(frame: Int, isPlaying: Boolean): List<Int> =
    if (isPlaying) {
        BarLeftEdges.indices.map { bar -> playingBarHeight(frame, bar) }
    } else {
        PausedBarHeights
    }

private fun playingBarHeight(frame: Int, bar: Int): Int {
    val primary = sin(frame * PRIMARY_WAVE_SPEED + bar * PRIMARY_BAR_PHASE)
    val secondary = sin(frame * SECONDARY_WAVE_SPEED + bar * SECONDARY_BAR_PHASE)
    val level = (primary * PRIMARY_WAVE_WEIGHT + secondary * SECONDARY_WAVE_WEIGHT + 1.0) / 2.0
    val steps = (MAX_BAR_HEIGHT - MIN_BAR_HEIGHT) / PIXEL_STEP
    return MIN_BAR_HEIGHT + (level * steps).roundToInt().coerceIn(0, steps) * PIXEL_STEP
}

private class PixelGrid(
    private val left: Float,
    private val top: Float,
    private val unit: Float,
) {
    fun x(units: Int): Float = (left + units * unit).roundToInt().toFloat()

    fun y(units: Int): Float = (top + units * unit).roundToInt().toFloat()
}

private fun DrawScope.drawCells(grid: PixelGrid, color: Color, left: Int, right: Int, top: Int) {
    val x = grid.x(left)
    val y = grid.y(top)
    drawRect(
        color = color,
        topLeft = Offset(x, y),
        size = Size(grid.x(right) - x, grid.y(GROUND_Y) - y),
    )
}
