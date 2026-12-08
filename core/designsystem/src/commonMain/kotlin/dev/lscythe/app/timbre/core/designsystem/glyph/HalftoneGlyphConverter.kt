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

package dev.lscythe.app.timbre.core.designsystem.glyph

import com.materialkolor.quantize.QuantizerCelebi
import com.materialkolor.score.Score
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.min
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList

const val DEFAULT_HALFTONE_GRID_SIZE: Int = 26
const val COMPACT_HALFTONE_GRID_SIZE: Int = 10

private const val MAX_QUANTIZED_COLORS = 32
private const val CHANNEL_MASK = 0xFF
private const val RED_SHIFT = 16
private const val GREEN_SHIFT = 8
private const val MAX_CHANNEL_F = 255f
private const val LUMA_R = 0.2126f
private const val LUMA_G = 0.7152f
private const val LUMA_B = 0.0722f
private const val LUMA_INTENSITY_WEIGHT = 0.60f
private const val VALUE_INTENSITY_WEIGHT = 0.40f
private const val HUE_CIRCLE_DEGREES = 360f
private const val HUE_SECTOR_DEGREES = 60f
private const val HUE_GREEN_OFFSET = 2f
private const val HUE_BLUE_OFFSET = 4f
private const val MIN_SEED_SATURATION = 0.18f
private const val MIN_IMAGE_LUMINANCE = 0.04f
private const val LOW_PERCENTILE = 0.02f
private const val HIGH_PERCENTILE = 0.96f
private const val MAX_DARK_FLOOR = 0.12f
private const val MIN_CONTRAST_SPAN = 0.20f
private const val MIN_VISIBLE_INTENSITY = 0.04f
private const val GRID_INSET = 0.04f
private const val GRID_SPAN = 1f - 2f * GRID_INSET
private const val MIN_CELL_RADIUS_FACTOR = 0.14f
private const val MAX_CELL_RADIUS_FACTOR = 0.44f
private const val MIN_ACCENT_SATURATION = 0.32f
private const val MIN_ACCENT_VALUE = 0.25f
private const val MAX_ACCENT_HUE_DELTA = 24f
private const val MAX_ACCENT_FRACTION = 0.65f
private const val AFFINITY_VALUE_BASE = 0.5f
private const val AFFINITY_TIE_EPSILON = 0.02f

/**
 * Converts a downsampled ARGB album cover grid into a duotone halftone [GlyphPattern] while
 * extracting the album's dominant Material You seed color via MaterialKolor's [QuantizerCelebi] and
 * [Score].
 */
object HalftoneGlyphConverter {
    /**
     * Converts [argbPixels] of dimensions [width] × [height] into a [gridSize] × [gridSize] duotone
     * halftone [GlyphPattern]. Returns an empty pattern if dimensions are invalid or the image is
     * effectively uniform black.
     */
    fun convert(
        argbPixels: IntArray,
        width: Int,
        height: Int,
        gridSize: Int = DEFAULT_HALFTONE_GRID_SIZE,
    ): GlyphPattern {
        val hasValidBounds = width > 0 && height > 0 && gridSize > 0
        if (!hasValidBounds || argbPixels.size < width * height) {
            return GlyphPattern(dots = persistentListOf(), dominantColorArgb = null)
        }

        val dominantColorArgb = extractDominantSeedColor(argbPixels)
        val dominantHue = dominantColorArgb?.let(::extractHueDegrees)
        val cells = sampleCells(argbPixels, width, height, gridSize)
        val maxLuminance = cells.maxOfOrNull(CellSample::luminance) ?: 0f
        if (maxLuminance < MIN_IMAGE_LUMINANCE) {
            return GlyphPattern(dots = persistentListOf(), dominantColorArgb = dominantColorArgb)
        }

        val [lowLuma, contrastSpan] = computeContrastWindow(cells)
        val cellStep = GRID_SPAN / gridSize.toFloat()
        val gridMetrics =
            GridMetrics(
                lowLuma = lowLuma,
                contrastSpan = contrastSpan,
                cellStep = cellStep,
                minRadius = cellStep * MIN_CELL_RADIUS_FACTOR,
                maxRadius = cellStep * MAX_CELL_RADIUS_FACTOR,
            )

        val candidates = buildVisibleCandidates(cells, gridMetrics)
        val accentIndices = selectAccentIndices(candidates, dominantHue)
        val dots =
            candidates
                .mapIndexed { idx, (val x, val y, val radius) ->
                    GlyphDot(
                        x = x,
                        y = y,
                        radius = radius,
                        isAccent = idx in accentIndices,
                    )
                }
                .toImmutableList()

        return GlyphPattern(dots = dots, dominantColorArgb = dominantColorArgb)
    }

    private fun extractDominantSeedColor(argbPixels: IntArray): Int? {
        val quantized = QuantizerCelebi.quantize(argbPixels, MAX_QUANTIZED_COLORS)
        val scored =
            Score.score(
                    colorsToPopulation = quantized,
                    desired = 1,
                    fallbackColorArgb = null,
                    filter = true,
                )
                .firstOrNull() ?: return null
        val [_, saturation, _] = rgbToHsv(scored)
        return scored.takeIf { saturation >= MIN_SEED_SATURATION }
    }

    private fun sampleCells(
        argbPixels: IntArray,
        width: Int,
        height: Int,
        gridSize: Int,
    ): List<CellSample> {
        val samples = ArrayList<CellSample>(gridSize * gridSize)
        for (row in 0 until gridSize) {
            val yStart = row * height / gridSize
            val yEnd =
                ((row + 1) * height / gridSize).coerceAtLeast(yStart + 1).coerceAtMost(height)
            for (col in 0 until gridSize) {
                val xStart = col * width / gridSize
                val xEnd =
                    ((col + 1) * width / gridSize).coerceAtLeast(xStart + 1).coerceAtMost(width)
                val bounds =
                    CellBounds(
                        col = col,
                        row = row,
                        xStart = xStart,
                        xEnd = xEnd,
                        yStart = yStart,
                        yEnd = yEnd,
                    )
                samples += averageCell(argbPixels, width, bounds)
            }
        }
        return samples
    }

    private fun averageCell(
        argbPixels: IntArray,
        width: Int,
        bounds: CellBounds,
    ): CellSample {
        var rSum = 0L
        var gSum = 0L
        var bSum = 0L
        var count = 0
        for (y in bounds.yStart until bounds.yEnd) {
            val rowOffset = y * width
            for (x in bounds.xStart until bounds.xEnd) {
                val pixel = argbPixels[rowOffset + x]
                rSum += pixel ushr RED_SHIFT and CHANNEL_MASK
                gSum += pixel ushr GREEN_SHIFT and CHANNEL_MASK
                bSum += pixel and CHANNEL_MASK
                count++
            }
        }
        val safeCount = count.coerceAtLeast(1)
        val r = (rSum / safeCount).toFloat() / MAX_CHANNEL_F
        val g = (gSum / safeCount).toFloat() / MAX_CHANNEL_F
        val b = (bSum / safeCount).toFloat() / MAX_CHANNEL_F
        val luminance = LUMA_R * r + LUMA_G * g + LUMA_B * b
        val [hue, sat, value] = normalizedRgbToHsv(r, g, b)
        val visualIntensity = LUMA_INTENSITY_WEIGHT * luminance + VALUE_INTENSITY_WEIGHT * value
        return CellSample(
            col = bounds.col,
            row = bounds.row,
            luminance = visualIntensity,
            hue = hue,
            saturation = sat,
            value = value,
        )
    }

    private fun computeContrastWindow(cells: List<CellSample>): Pair<Float, Float> {
        val sorted = cells.map(CellSample::luminance).sorted()
        val lastIndex = sorted.lastIndex
        val low =
            min(
                sorted[(lastIndex * LOW_PERCENTILE).toInt().coerceIn(0, lastIndex)],
                MAX_DARK_FLOOR,
            )
        val high = sorted[(lastIndex * HIGH_PERCENTILE).toInt().coerceIn(0, lastIndex)]
        val span = (high - low).coerceAtLeast(MIN_CONTRAST_SPAN)
        return low to span
    }

    private fun buildVisibleCandidates(
        cells: List<CellSample>,
        metrics: GridMetrics,
    ): List<DotCandidate> {
        val halfStep = metrics.cellStep * AFFINITY_VALUE_BASE
        val candidates = ArrayList<DotCandidate>(cells.size)
        for (cell in cells) {
            if (cell.luminance < MIN_VISIBLE_INTENSITY) continue
            val stretched =
                ((cell.luminance - metrics.lowLuma) / metrics.contrastSpan).coerceIn(0f, 1f)
            val radius = metrics.minRadius + (metrics.maxRadius - metrics.minRadius) * stretched
            candidates +=
                DotCandidate(
                    x = GRID_INSET + cell.col * metrics.cellStep + halfStep,
                    y = GRID_INSET + cell.row * metrics.cellStep + halfStep,
                    radius = radius,
                    hue = cell.hue,
                    saturation = cell.saturation,
                    value = cell.value,
                )
        }
        return candidates
    }

    private fun selectAccentIndices(
        candidates: List<DotCandidate>,
        dominantHue: Float?,
    ): Set<Int> {
        if (dominantHue == null || candidates.isEmpty()) return emptySet()
        val maxAccentCount = ceil(candidates.size * MAX_ACCENT_FRACTION).toInt().coerceAtLeast(1)
        val scored = ArrayList<Pair<Int, Float>>()
        candidates.forEachIndexed { index, candidate ->
            if (
                candidate.saturation >= MIN_ACCENT_SATURATION && candidate.value >= MIN_ACCENT_VALUE
            ) {
                val hueDelta = circularHueDelta(candidate.hue, dominantHue)
                if (hueDelta <= MAX_ACCENT_HUE_DELTA) {
                    val hueScore = 1f - hueDelta / MAX_ACCENT_HUE_DELTA
                    val affinity =
                        candidate.saturation *
                            hueScore *
                            (AFFINITY_VALUE_BASE + AFFINITY_VALUE_BASE * candidate.value)
                    scored += index to affinity
                }
            }
        }
        if (scored.isEmpty()) return emptySet()
        if (scored.size <= maxAccentCount) {
            return scored.mapTo(HashSet()) { it.first }
        }
        val sorted = scored.sortedByDescending { it.second }
        val cutoffAffinity = sorted[maxAccentCount - 1].second + AFFINITY_TIE_EPSILON
        return sorted.filter { it.second >= cutoffAffinity }.mapTo(HashSet()) { it.first }
    }

    private fun extractHueDegrees(argb: Int): Float = rgbToHsv(argb).first

    private fun rgbToHsv(argb: Int): Triple<Float, Float, Float> {
        val r = (argb ushr RED_SHIFT and CHANNEL_MASK) / MAX_CHANNEL_F
        val g = (argb ushr GREEN_SHIFT and CHANNEL_MASK) / MAX_CHANNEL_F
        val b = (argb and CHANNEL_MASK) / MAX_CHANNEL_F
        return normalizedRgbToHsv(r, g, b)
    }

    private fun normalizedRgbToHsv(r: Float, g: Float, b: Float): Triple<Float, Float, Float> {
        val maxChannel = maxOf(r, g, b)
        val minChannel = minOf(r, g, b)
        val delta = maxChannel - minChannel
        val saturation = if (maxChannel > 0f) delta / maxChannel else 0f
        val hue =
            when {
                delta == 0f -> 0f
                maxChannel == r -> HUE_SECTOR_DEGREES * ((g - b) / delta % 6f)
                maxChannel == g -> HUE_SECTOR_DEGREES * ((b - r) / delta + HUE_GREEN_OFFSET)
                else -> HUE_SECTOR_DEGREES * ((r - g) / delta + HUE_BLUE_OFFSET)
            }.let { raw -> if (raw < 0f) raw + HUE_CIRCLE_DEGREES else raw }
        return Triple(hue, saturation, maxChannel)
    }

    private fun circularHueDelta(a: Float, b: Float): Float {
        val raw = abs(a - b) % HUE_CIRCLE_DEGREES
        return min(raw, HUE_CIRCLE_DEGREES - raw)
    }
}

private data class CellBounds(
    val col: Int,
    val row: Int,
    val xStart: Int,
    val xEnd: Int,
    val yStart: Int,
    val yEnd: Int,
)

private data class GridMetrics(
    val lowLuma: Float,
    val contrastSpan: Float,
    val cellStep: Float,
    val minRadius: Float,
    val maxRadius: Float,
)

private data class CellSample(
    val col: Int,
    val row: Int,
    val luminance: Float,
    val hue: Float,
    val saturation: Float,
    val value: Float,
)

private data class DotCandidate(
    val x: Float,
    val y: Float,
    val radius: Float,
    val hue: Float,
    val saturation: Float,
    val value: Float,
)
