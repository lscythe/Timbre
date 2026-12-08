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
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlinx.collections.immutable.toImmutableList

private const val DEFAULT_SEED = "timbre"
private const val FNV_OFFSET_BASIS = -3_750_763_034_362_895_579L // 0xcbf29ce484222325
private const val FNV_PRIME = 1_099_511_628_211L // 0x100000001b3
private const val SPLITMIX_INCREMENT = -7_046_029_254_386_353_131L // 0x9e3779b97f4a7c15
private const val SPLITMIX_MUL_1 = -4_658_895_280_553_007_687L // 0xbf58476d1ce4e5b9
private const val SPLITMIX_MUL_2 = -7_723_592_293_110_705_685L // 0x94d049bb133111eb
private const val SPLITMIX_SHIFT_1 = 30
private const val SPLITMIX_SHIFT_2 = 27
private const val SPLITMIX_SHIFT_3 = 31
private const val FLOAT_MANTISSA_SHIFT = 40
private const val FLOAT_MANTISSA_DIVISOR = 16_777_216f // 2^24

private const val CENTER = 0.5f
private const val TWO_PI = (2.0 * PI).toFloat()

private const val RING_CENTER_RADIUS = 0.072f
private const val RING_DOT_RADIUS = 0.025f
private const val RING_INNER_RADIUS = 0.19f
private const val RING_MID_RADIUS = 0.30f
private const val RING_OUTER_RADIUS = 0.41f
private const val RING_INNER_MIN_DOTS = 8
private const val RING_INNER_MAX_DOTS = 10
private const val RING_MID_MIN_DOTS = 14
private const val RING_MID_MAX_DOTS = 16
private const val RING_OUTER_MIN_DOTS = 20
private const val RING_OUTER_MAX_DOTS = 22

private const val SUNBURST_CENTER_RADIUS = 0.072f
private const val SUNBURST_MIN_SPOKES = 10
private const val SUNBURST_MAX_SPOKES = 14
private const val SUNBURST_STEPS_PER_SPOKE = 4
private const val SUNBURST_INNER_DIST = 0.17f
private const val SUNBURST_OUTER_DIST = 0.42f
private const val SUNBURST_INNER_DOT_RADIUS = 0.036f
private const val SUNBURST_OUTER_DOT_RADIUS = 0.013f

private const val SPIRAL_CENTER_RADIUS = 0.056f
private const val SPIRAL_MIN_DOTS = 38
private const val SPIRAL_MAX_DOTS = 48
private const val SPIRAL_MIN_TURNS = 2.4f
private const val SPIRAL_TURNS_SPAN = 0.5f
private const val SPIRAL_INNER_DIST = 0.09f
private const val SPIRAL_OUTER_DIST = 0.40f
private const val SPIRAL_MIN_DOT_RADIUS = 0.013f
private const val SPIRAL_MAX_DOT_RADIUS = 0.038f

private const val MATRIX_MIN_SIZE = 6
private const val MATRIX_MAX_SIZE = 8
private const val MATRIX_INSET = 0.12f
private const val MATRIX_SPAN = 0.76f
private const val MATRIX_ANCHOR_RADIUS = 0.050f
private const val MATRIX_MAX_DOT_RADIUS = 0.044f
private const val MATRIX_MIN_DOT_RADIUS = 0.011f
private const val CORNER_COUNT = 4
private const val CORNER_TOP_RIGHT = 1
private const val CORNER_BOTTOM_LEFT = 2
private const val CORNER_BOTTOM_RIGHT = 3

/**
 * Deterministic procedural dot-matrix glyph generator seeded from an album or artist name. Produces
 * identical normalized patterns across Android, Desktop, and iOS.
 */
object NameGlyphGenerator {
    /** Selects the deterministic [GlyphFamily] for [seed]. */
    fun selectFamily(seed: String): GlyphFamily {
        val hash = fnv1a64(normalizeSeed(seed))
        val familyIndex = (hash.ushr(1) % GlyphFamily.entries.size.toLong()).toInt()
        return GlyphFamily.entries[familyIndex]
    }

    /** Generates a deterministic [GlyphPattern] for [seed], optionally forcing a [family]. */
    fun generate(seed: String, family: GlyphFamily? = null): GlyphPattern {
        val normalized = normalizeSeed(seed)
        val hash = fnv1a64(normalized)
        val resolvedFamily = family ?: selectFamily(normalized)
        val rng = SplitMix64(hash)
        val dots =
            when (resolvedFamily) {
                GlyphFamily.CONCENTRIC_RINGS -> generateConcentricRings(rng)
                GlyphFamily.RADIAL_SUNBURST -> generateRadialSunburst(rng)
                GlyphFamily.SPIRAL -> generateSpiral(rng)
                GlyphFamily.HALFTONE_MATRIX -> generateHalftoneMatrix(rng)
            }
        return GlyphPattern(dots = dots.toImmutableList(), dominantColorArgb = null)
    }

    private fun generateConcentricRings(rng: SplitMix64): List<GlyphDot> {
        val dots = mutableListOf(GlyphDot(CENTER, CENTER, RING_CENTER_RADIUS, isAccent = true))
        val ringSpecs =
            listOf(
                RING_INNER_RADIUS to rng.nextInt(RING_INNER_MIN_DOTS, RING_INNER_MAX_DOTS),
                RING_MID_RADIUS to rng.nextInt(RING_MID_MIN_DOTS, RING_MID_MAX_DOTS),
                RING_OUTER_RADIUS to rng.nextInt(RING_OUTER_MIN_DOTS, RING_OUTER_MAX_DOTS),
            )
        val basePhase = rng.nextFloat() * TWO_PI
        ringSpecs.forEachIndexed { ringIndex, [ringRadius, count] ->
            val phaseOffset = basePhase + ringIndex * PI.toFloat() / count
            for (i in 0 until count) {
                val angle = phaseOffset + TWO_PI * i / count
                dots +=
                    GlyphDot(
                        x = CENTER + cos(angle) * ringRadius,
                        y = CENTER + sin(angle) * ringRadius,
                        radius = RING_DOT_RADIUS,
                        isAccent = false,
                    )
            }
        }
        return dots
    }

    private fun generateRadialSunburst(rng: SplitMix64): List<GlyphDot> {
        val dots = mutableListOf(GlyphDot(CENTER, CENTER, SUNBURST_CENTER_RADIUS, isAccent = true))
        val spokeCount = rng.nextInt(SUNBURST_MIN_SPOKES, SUNBURST_MAX_SPOKES)
        val phaseOffset = rng.nextFloat() * (TWO_PI / spokeCount)
        val maxStepIndex = (SUNBURST_STEPS_PER_SPOKE - 1).toFloat()
        for (spoke in 0 until spokeCount) {
            val angle = phaseOffset + TWO_PI * spoke / spokeCount
            val cosA = cos(angle)
            val sinA = sin(angle)
            for (step in 0 until SUNBURST_STEPS_PER_SPOKE) {
                val t = step / maxStepIndex
                val dist = lerp(SUNBURST_INNER_DIST, SUNBURST_OUTER_DIST, t)
                val dotRadius = lerp(SUNBURST_INNER_DOT_RADIUS, SUNBURST_OUTER_DOT_RADIUS, t)
                dots +=
                    GlyphDot(
                        x = CENTER + cosA * dist,
                        y = CENTER + sinA * dist,
                        radius = dotRadius,
                        isAccent = false,
                    )
            }
        }
        return dots
    }

    private fun generateSpiral(rng: SplitMix64): List<GlyphDot> {
        val dots = mutableListOf(GlyphDot(CENTER, CENTER, SPIRAL_CENTER_RADIUS, isAccent = true))
        val dotCount = rng.nextInt(SPIRAL_MIN_DOTS, SPIRAL_MAX_DOTS)
        val turns = SPIRAL_MIN_TURNS + rng.nextFloat() * SPIRAL_TURNS_SPAN
        val direction = if (rng.nextInt(0, 1) == 0) 1f else -1f
        val startAngle = rng.nextFloat() * TWO_PI
        val maxIndex = (dotCount - 1).toFloat()
        for (i in 0 until dotCount) {
            val t = i / maxIndex
            val angle = startAngle + direction * t * turns * TWO_PI
            val dist = lerp(SPIRAL_INNER_DIST, SPIRAL_OUTER_DIST, t)
            val dotRadius = lerp(SPIRAL_MIN_DOT_RADIUS, SPIRAL_MAX_DOT_RADIUS, t)
            dots +=
                GlyphDot(
                    x = CENTER + cos(angle) * dist,
                    y = CENTER + sin(angle) * dist,
                    radius = dotRadius,
                    isAccent = false,
                )
        }
        return dots
    }

    private fun generateHalftoneMatrix(rng: SplitMix64): List<GlyphDot> {
        val gridSize = rng.nextInt(MATRIX_MIN_SIZE, MATRIX_MAX_SIZE)
        val last = gridSize - 1
        val [anchorCol, anchorRow] =
            when (rng.nextInt(0, CORNER_COUNT - 1)) {
                CORNER_TOP_RIGHT -> last to 0
                CORNER_BOTTOM_LEFT -> 0 to last
                CORNER_BOTTOM_RIGHT -> last to last
                else -> 0 to 0
            }
        val step = MATRIX_SPAN / last.toFloat()
        val maxDistance = hypot(last.toDouble(), last.toDouble()).toFloat()
        val dots = ArrayList<GlyphDot>(gridSize * gridSize)
        for (row in 0 until gridSize) {
            for (col in 0 until gridSize) {
                val isAnchor = col == anchorCol && row == anchorRow
                val dist =
                    hypot((col - anchorCol).toDouble(), (row - anchorRow).toDouble()).toFloat()
                val normalizedDist = (dist / maxDistance).coerceIn(0f, 1f)
                val radius =
                    if (isAnchor) {
                        MATRIX_ANCHOR_RADIUS
                    } else {
                        lerp(MATRIX_MAX_DOT_RADIUS, MATRIX_MIN_DOT_RADIUS, normalizedDist)
                    }
                dots +=
                    GlyphDot(
                        x = MATRIX_INSET + col * step,
                        y = MATRIX_INSET + row * step,
                        radius = radius,
                        isAccent = isAnchor,
                    )
            }
        }
        return dots
    }

    private fun normalizeSeed(seed: String): String =
        seed.trim().lowercase().ifEmpty { DEFAULT_SEED }

    private fun fnv1a64(input: String): Long {
        var hash = FNV_OFFSET_BASIS
        for (index in input.indices) {
            hash = hash xor input[index].code.toLong()
            hash *= FNV_PRIME
        }
        return hash
    }

    private fun lerp(start: Float, end: Float, fraction: Float): Float =
        start + (end - start) * fraction
}

private class SplitMix64(private var state: Long) {
    fun nextLong(): Long {
        state += SPLITMIX_INCREMENT
        var z = state
        z = (z xor z.ushr(SPLITMIX_SHIFT_1)) * SPLITMIX_MUL_1
        z = (z xor z.ushr(SPLITMIX_SHIFT_2)) * SPLITMIX_MUL_2
        return z xor z.ushr(SPLITMIX_SHIFT_3)
    }

    fun nextFloat(): Float =
        nextLong().ushr(FLOAT_MANTISSA_SHIFT).toFloat() / FLOAT_MANTISSA_DIVISOR

    fun nextInt(minInclusive: Int, maxInclusive: Int): Int {
        val span = (maxInclusive - minInclusive + 1).toLong()
        val offset = (nextLong().ushr(1) % span).toInt()
        return minInclusive + offset
    }
}
