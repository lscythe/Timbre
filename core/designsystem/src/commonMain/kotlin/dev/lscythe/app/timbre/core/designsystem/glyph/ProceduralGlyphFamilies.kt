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

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private const val CENTER = 0.5f
private const val TWO_PI = (2.0 * PI).toFloat()
private const val QUARTER_TURN = (PI / 4.0).toFloat()
private const val GLYPH_MARGIN = 0.11f
private const val GLYPH_SPAN = 0.78f

private const val WAVE_MIN_ROWS = 4
private const val WAVE_MAX_ROWS = 6
private const val WAVE_MIN_COLS = 8
private const val WAVE_MAX_COLS = 11
private const val WAVE_MIN_FREQ = 1.2f
private const val WAVE_FREQ_SPAN = 1.8f
private const val WAVE_ROW_PHASE_MIN = 0.45f
private const val WAVE_ROW_PHASE_SPAN = 0.65f
private const val WAVE_VERTICAL_PAD = 0.07f
private const val WAVE_VERTICAL_SPAN = 0.64f
private const val WAVE_AMPLITUDE = 0.065f
private const val WAVE_MIN_RADIUS = 0.015f
private const val WAVE_MAX_RADIUS = 0.036f
private const val WAVE_ACCENT_RADIUS = 0.042f

private const val EQ_MIN_COLS = 5
private const val EQ_MAX_COLS = 9
private const val EQ_MIN_HEIGHT = 2
private const val EQ_MAX_HEIGHT = 8
private const val EQ_DOT_RADIUS = 0.030f
private const val EQ_ACCENT_RADIUS = 0.036f
private const val EQ_BOTTOM_Y = 0.84f
private const val EQ_HEIGHT_SPAN = 0.68f

private const val STAR_MIN_ARMS = 4
private const val STAR_MAX_ARMS = 8
private const val STAR_MIN_LAYERS = 2
private const val STAR_MAX_LAYERS = 4
private const val STAR_INNER_RADIUS = 0.14f
private const val STAR_OUTER_RADIUS = 0.40f
private const val STAR_JITTER_BASE = 0.88f
private const val STAR_JITTER_SPAN = 0.14f
private const val STAR_MIN_DOT = 0.016f
private const val STAR_MAX_DOT = 0.040f
private const val STAR_ACCENT_RADIUS = 0.048f

private const val DIAMOND_MIN_RINGS = 2
private const val DIAMOND_MAX_RINGS = 4
private const val DIAMOND_SIDE_COUNT = 4
private const val DIAMOND_INNER_SPAN = 0.14f
private const val DIAMOND_OUTER_SPAN = 0.39f
private const val DIAMOND_DOT_MIN = 0.018f
private const val DIAMOND_DOT_MAX = 0.034f
private const val DIAMOND_ACCENT_RADIUS = 0.046f

internal fun generateWaveField(rng: SplitMix64): List<GlyphDot> {
    val rows = rng.nextInt(WAVE_MIN_ROWS, WAVE_MAX_ROWS)
    val cols = rng.nextInt(WAVE_MIN_COLS, WAVE_MAX_COLS)
    val freq = WAVE_MIN_FREQ + rng.nextFloat() * WAVE_FREQ_SPAN
    val phase = rng.nextFloat() * TWO_PI
    val rowPhaseStep = WAVE_ROW_PHASE_MIN + rng.nextFloat() * WAVE_ROW_PHASE_SPAN
    val accentRow = rng.nextInt(0, rows - 1)
    val accentCol = rng.nextInt(1, cols - 2)
    val dots = ArrayList<GlyphDot>(rows * cols)

    for (row in 0 until rows) {
        val baseY =
            GLYPH_MARGIN + WAVE_VERTICAL_PAD + WAVE_VERTICAL_SPAN * row / (rows - 1).toFloat()
        for (col in 0 until cols) {
            val u = col / (cols - 1).toFloat()
            val x = GLYPH_MARGIN + GLYPH_SPAN * u
            val wave = sin(u * freq * TWO_PI + phase + row * rowPhaseStep)
            val y = (baseY + wave * WAVE_AMPLITUDE).coerceIn(GLYPH_MARGIN, 1f - GLYPH_MARGIN)
            val isAccent = row == accentRow && col == accentCol
            val radius =
                if (isAccent) {
                    WAVE_ACCENT_RADIUS
                } else {
                    glyphLerp(WAVE_MIN_RADIUS, WAVE_MAX_RADIUS, (wave + 1f) / 2f)
                }
            dots += GlyphDot(x = x, y = y, radius = radius, isAccent = isAccent)
        }
    }
    return dots
}

internal fun generateEqualizerBars(rng: SplitMix64): List<GlyphDot> {
    val cols = rng.nextInt(EQ_MIN_COLS, EQ_MAX_COLS)
    val isMirrored = rng.nextInt(0, 1) == 1
    val heights = IntArray(cols)
    for (col in 0 until cols) {
        heights[col] =
            if (isMirrored && col >= cols / 2 && cols - 1 - col < col) {
                heights[cols - 1 - col]
            } else {
                rng.nextInt(EQ_MIN_HEIGHT, EQ_MAX_HEIGHT)
            }
    }
    val peakCol = heights.indices.maxByOrNull { col -> heights[col] } ?: 0
    val xStep = GLYPH_SPAN / (cols - 1).toFloat()
    val yStep = EQ_HEIGHT_SPAN / (EQ_MAX_HEIGHT - 1).toFloat()
    val dots = mutableListOf<GlyphDot>()

    for (col in 0 until cols) {
        val x = GLYPH_MARGIN + col * xStep
        val colHeight = heights[col]
        for (level in 0 until colHeight) {
            val y = EQ_BOTTOM_Y - level * yStep
            val isAccent = col == peakCol && level == colHeight - 1
            dots +=
                GlyphDot(
                    x = x,
                    y = y,
                    radius = if (isAccent) EQ_ACCENT_RADIUS else EQ_DOT_RADIUS,
                    isAccent = isAccent,
                )
        }
    }
    return dots
}

internal fun generateConstellation(rng: SplitMix64): List<GlyphDot> {
    val arms = rng.nextInt(STAR_MIN_ARMS, STAR_MAX_ARMS)
    val layers = rng.nextInt(STAR_MIN_LAYERS, STAR_MAX_LAYERS)
    val baseRotation = rng.nextFloat() * TWO_PI
    val dots = mutableListOf<GlyphDot>()
    val isAccentCentered = rng.nextInt(0, 1) == 1

    if (isAccentCentered) {
        dots += GlyphDot(x = CENTER, y = CENTER, radius = STAR_ACCENT_RADIUS, isAccent = true)
    }

    val accentLayer = rng.nextInt(0, layers - 1)
    val accentArm = rng.nextInt(0, arms - 1)
    for (layer in 0 until layers) {
        val layerFraction = (layer + 1).toFloat() / layers.toFloat()
        val dist =
            glyphLerp(STAR_INNER_RADIUS, STAR_OUTER_RADIUS, layerFraction) *
                (STAR_JITTER_BASE + rng.nextFloat() * STAR_JITTER_SPAN)
        val layerAngleShift = rng.nextFloat() * TWO_PI / arms
        val dotRadius = glyphLerp(STAR_MAX_DOT, STAR_MIN_DOT, rng.nextFloat())
        for (arm in 0 until arms) {
            val angle = baseRotation + layerAngleShift + TWO_PI * arm / arms
            val isAccent = !isAccentCentered && layer == accentLayer && arm == accentArm
            dots +=
                GlyphDot(
                    x = CENTER + cos(angle) * dist,
                    y = CENTER + sin(angle) * dist,
                    radius = if (isAccent) STAR_ACCENT_RADIUS else dotRadius,
                    isAccent = isAccent,
                )
        }
    }
    return dots
}

internal fun generateDiamondLattice(rng: SplitMix64): List<GlyphDot> {
    val rings = rng.nextInt(DIAMOND_MIN_RINGS, DIAMOND_MAX_RINGS)
    val tilt = if (rng.nextInt(0, 1) == 0) 0f else QUARTER_TURN
    val isCenterAccent = rng.nextInt(0, 1) == 1
    val dots = mutableListOf<GlyphDot>()
    if (isCenterAccent) {
        dots += GlyphDot(x = CENTER, y = CENTER, radius = DIAMOND_ACCENT_RADIUS, isAccent = true)
    }

    val accentRing = if (isCenterAccent) -1 else rng.nextInt(1, rings)
    val accentVertex = rng.nextInt(0, DIAMOND_SIDE_COUNT - 1)
    for (ring in 1..rings) {
        val span =
            if (rings == 1) {
                DIAMOND_OUTER_SPAN
            } else {
                glyphLerp(DIAMOND_INNER_SPAN, DIAMOND_OUTER_SPAN, (ring - 1f) / (rings - 1f))
            }
        val radius = glyphLerp(DIAMOND_DOT_MAX, DIAMOND_DOT_MIN, ring.toFloat() / rings)
        dots +=
            buildDiamondRing(
                spec = DiamondRingSpec(ring = ring, span = span, radius = radius, tilt = tilt),
                accentSide = if (ring == accentRing) accentVertex else -1,
            )
    }
    return dots
}

private data class DiamondRingSpec(
    val ring: Int,
    val span: Float,
    val radius: Float,
    val tilt: Float,
)

private fun buildDiamondRing(
    spec: DiamondRingSpec,
    accentSide: Int,
): List<GlyphDot> {
    val cosT = cos(spec.tilt)
    val sinT = sin(spec.tilt)
    val segments = spec.ring * 2
    val ringDots = ArrayList<GlyphDot>(DIAMOND_SIDE_COUNT * segments)
    for (side in 0 until DIAMOND_SIDE_COUNT) {
        for (step in 0 until segments) {
            val [lx, ly] = diamondSidePoint(side, step.toFloat() / segments.toFloat(), spec.span)
            val isAccent = side == accentSide && step == 0
            ringDots +=
                GlyphDot(
                    x = CENTER + lx * cosT - ly * sinT,
                    y = CENTER + lx * sinT + ly * cosT,
                    radius = if (isAccent) DIAMOND_ACCENT_RADIUS else spec.radius,
                    isAccent = isAccent,
                )
        }
    }
    return ringDots
}

private fun diamondSidePoint(side: Int, fraction: Float, span: Float): Pair<Float, Float> {
    val edge = glyphLerp(-span, span, fraction)
    return when (side) {
        0 -> edge to abs(edge) - span
        1 -> span - abs(edge) to edge
        2 -> -edge to span - abs(edge)
        else -> abs(edge) - span to -edge
    }
}

internal fun glyphLerp(start: Float, end: Float, fraction: Float): Float =
    start + (end - start) * fraction
