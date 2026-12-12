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

private const val RING_CENTER_RADIUS = 0.064f
private const val RING_ORBIT_ACCENT_RADIUS = 0.046f
private const val RING_DOT_MIN = 0.017f
private const val RING_DOT_MAX = 0.032f
private const val RING_MIN_COUNT = 2
private const val RING_MAX_COUNT = 4
private const val RING_INNER_RADIUS = 0.16f
private const val RING_OUTER_RADIUS = 0.41f
private const val RING_BASE_DOTS = 7
private const val RING_DOTS_STEP = 5
private const val RING_EXTRA_DOTS_MAX = 4
private const val RING_MAX_PULSE_FREQ = 3

private const val SUNBURST_CENTER_RADIUS = 0.062f
private const val SUNBURST_MIN_SPOKES = 7
private const val SUNBURST_MAX_SPOKES = 16
private const val SUNBURST_MIN_STEPS = 3
private const val SUNBURST_MAX_STEPS = 5
private const val SUNBURST_INNER_DIST = 0.15f
private const val SUNBURST_OUTER_DIST = 0.42f
private const val SUNBURST_INNER_DOT_RADIUS = 0.036f
private const val SUNBURST_OUTER_DOT_RADIUS = 0.013f
private const val SUNBURST_MAX_TWIST = 0.42f

private const val SPIRAL_CENTER_RADIUS = 0.056f
private const val SPIRAL_MIN_ARMS = 1
private const val SPIRAL_MAX_ARMS = 3
private const val SPIRAL_MIN_DOTS = 14
private const val SPIRAL_MAX_DOTS = 28
private const val SPIRAL_MIN_DOTS_PER_ARM = 8
private const val SPIRAL_MIN_TURNS = 1.1f
private const val SPIRAL_TURNS_SPAN = 1.6f
private const val SPIRAL_INNER_DIST = 0.09f
private const val SPIRAL_OUTER_DIST = 0.41f
private const val SPIRAL_MIN_DOT_RADIUS = 0.013f
private const val SPIRAL_MAX_DOT_RADIUS = 0.036f

private const val MATRIX_MIN_SIZE = 6
private const val MATRIX_MAX_SIZE = 9
private const val MATRIX_INSET = 0.12f
private const val MATRIX_SPAN = 0.76f
private const val MATRIX_ANCHOR_RADIUS = 0.048f
private const val MATRIX_MAX_DOT_RADIUS = 0.042f
private const val MATRIX_MIN_DOT_RADIUS = 0.011f
private const val MATRIX_RADIAL_WEIGHT = 0.65f
private const val MATRIX_WAVE_WEIGHT = 0.35f
private const val MATRIX_WAVE_SCALE = 0.9f

/**
 * Deterministic procedural dot-matrix glyph generator seeded from a track, album, or artist name.
 * Produces varied, name-unique normalized patterns across Android, Desktop, and iOS.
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
                GlyphFamily.WAVE_FIELD -> generateWaveField(rng)
                GlyphFamily.EQUALIZER_BARS -> generateEqualizerBars(rng)
                GlyphFamily.CONSTELLATION -> generateConstellation(rng)
                GlyphFamily.DIAMOND_LATTICE -> generateDiamondLattice(rng)
            }
        return GlyphPattern(dots = dots.toImmutableList(), dominantColorArgb = null)
    }

    private fun generateConcentricRings(rng: SplitMix64): List<GlyphDot> {
        val ringCount = rng.nextInt(RING_MIN_COUNT, RING_MAX_COUNT)
        val hasCenterAccent = rng.nextInt(0, 1) == 1
        val dots = mutableListOf<GlyphDot>()
        if (hasCenterAccent) {
            dots += GlyphDot(CENTER, CENTER, RING_CENTER_RADIUS, isAccent = true)
        }
        val basePhase = rng.nextFloat() * TWO_PI
        val accentRing = rng.nextInt(0, ringCount - 1)
        val pulseFreq = rng.nextInt(1, RING_MAX_PULSE_FREQ)
        for (ringIndex in 0 until ringCount) {
            val t = if (ringCount == 1) 1f else ringIndex / (ringCount - 1).toFloat()
            val ringRadius = glyphLerp(RING_INNER_RADIUS, RING_OUTER_RADIUS, t)
            val count =
                RING_BASE_DOTS + ringIndex * RING_DOTS_STEP + rng.nextInt(0, RING_EXTRA_DOTS_MAX)
            val accentSlot = rng.nextInt(0, count - 1)
            val phaseOffset = basePhase + ringIndex * PI.toFloat() / count
            for (i in 0 until count) {
                val angle = phaseOffset + TWO_PI * i / count
                val pulse = (sin(angle * pulseFreq) + 1f) / 2f
                val isAccent = !hasCenterAccent && ringIndex == accentRing && i == accentSlot
                val radius =
                    if (isAccent) {
                        RING_ORBIT_ACCENT_RADIUS
                    } else {
                        glyphLerp(RING_DOT_MIN, RING_DOT_MAX, pulse)
                    }
                dots +=
                    GlyphDot(
                        x = CENTER + cos(angle) * ringRadius,
                        y = CENTER + sin(angle) * ringRadius,
                        radius = radius,
                        isAccent = isAccent,
                    )
            }
        }
        return dots
    }

    private fun generateRadialSunburst(rng: SplitMix64): List<GlyphDot> {
        val dots = mutableListOf(GlyphDot(CENTER, CENTER, SUNBURST_CENTER_RADIUS, isAccent = true))
        val spokeCount = rng.nextInt(SUNBURST_MIN_SPOKES, SUNBURST_MAX_SPOKES)
        val steps = rng.nextInt(SUNBURST_MIN_STEPS, SUNBURST_MAX_STEPS)
        val phaseOffset = rng.nextFloat() * (TWO_PI / spokeCount)
        val twist = (rng.nextFloat() * 2f - 1f) * SUNBURST_MAX_TWIST
        val isInvertedTaper = rng.nextInt(0, 1) == 1
        val hasAlternatingLength = rng.nextInt(0, 1) == 1
        val maxStepIndex = (steps - 1).toFloat()
        for (spoke in 0 until spokeCount) {
            val spokeSteps =
                if (hasAlternatingLength && spoke % 2 == 1) (steps - 1).coerceAtLeast(2) else steps
            for (step in 0 until spokeSteps) {
                val t = step / maxStepIndex
                val angle = phaseOffset + TWO_PI * spoke / spokeCount + t * twist
                val dist = glyphLerp(SUNBURST_INNER_DIST, SUNBURST_OUTER_DIST, t)
                val taperT = if (isInvertedTaper) 1f - t else t
                val dotRadius =
                    glyphLerp(SUNBURST_INNER_DOT_RADIUS, SUNBURST_OUTER_DOT_RADIUS, taperT)
                dots +=
                    GlyphDot(
                        x = CENTER + cos(angle) * dist,
                        y = CENTER + sin(angle) * dist,
                        radius = dotRadius,
                        isAccent = false,
                    )
            }
        }
        return dots
    }

    private fun generateSpiral(rng: SplitMix64): List<GlyphDot> {
        val dots = mutableListOf(GlyphDot(CENTER, CENTER, SPIRAL_CENTER_RADIUS, isAccent = true))
        val arms = rng.nextInt(SPIRAL_MIN_ARMS, SPIRAL_MAX_ARMS)
        val dotsPerArm =
            rng.nextInt(SPIRAL_MIN_DOTS, SPIRAL_MAX_DOTS) / arms + SPIRAL_MIN_DOTS_PER_ARM
        val turns = SPIRAL_MIN_TURNS + rng.nextFloat() * SPIRAL_TURNS_SPAN / arms
        val direction = if (rng.nextInt(0, 1) == 0) 1f else -1f
        val startAngle = rng.nextFloat() * TWO_PI
        val maxIndex = (dotsPerArm - 1).toFloat()
        for (arm in 0 until arms) {
            val armOffset = TWO_PI * arm / arms
            for (i in 0 until dotsPerArm) {
                val t = i / maxIndex
                val angle = startAngle + armOffset + direction * t * turns * TWO_PI
                val dist = glyphLerp(SPIRAL_INNER_DIST, SPIRAL_OUTER_DIST, t)
                val dotRadius = glyphLerp(SPIRAL_MIN_DOT_RADIUS, SPIRAL_MAX_DOT_RADIUS, t)
                dots +=
                    GlyphDot(
                        x = CENTER + cos(angle) * dist,
                        y = CENTER + sin(angle) * dist,
                        radius = dotRadius,
                        isAccent = false,
                    )
            }
        }
        return dots
    }

    private fun generateHalftoneMatrix(rng: SplitMix64): List<GlyphDot> {
        val gridSize = rng.nextInt(MATRIX_MIN_SIZE, MATRIX_MAX_SIZE)
        val last = gridSize - 1
        val anchorCol = rng.nextInt(0, last)
        val anchorRow = rng.nextInt(0, last)
        val isWaveField = rng.nextInt(0, 1) == 1
        val wavePhase = rng.nextFloat() * TWO_PI
        val step = MATRIX_SPAN / last.toFloat()
        val maxDistance = hypot(last.toDouble(), last.toDouble()).toFloat()
        val dots = ArrayList<GlyphDot>(gridSize * gridSize)
        for (row in 0 until gridSize) {
            for (col in 0 until gridSize) {
                val isAnchor = col == anchorCol && row == anchorRow
                val dist =
                    hypot((col - anchorCol).toDouble(), (row - anchorRow).toDouble()).toFloat()
                val normalizedDist = (dist / maxDistance).coerceIn(0f, 1f)
                val field =
                    if (isWaveField) {
                        val waveTerm = (sin((col + row) * MATRIX_WAVE_SCALE + wavePhase) + 1f) / 2f
                        (1f - normalizedDist) * MATRIX_RADIAL_WEIGHT + waveTerm * MATRIX_WAVE_WEIGHT
                    } else {
                        1f - normalizedDist
                    }
                val radius =
                    if (isAnchor) {
                        MATRIX_ANCHOR_RADIUS
                    } else {
                        glyphLerp(
                            MATRIX_MIN_DOT_RADIUS,
                            MATRIX_MAX_DOT_RADIUS,
                            field.coerceIn(0f, 1f),
                        )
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
}

internal class SplitMix64(private var state: Long) {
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
