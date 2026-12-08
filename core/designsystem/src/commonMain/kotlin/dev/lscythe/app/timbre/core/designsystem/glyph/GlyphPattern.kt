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

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList

/**
 * Single circular dot in a [GlyphPattern] using normalized coordinates (`0f..1f`) and a radius
 * normalized to `min(canvasWidth, canvasHeight)`.
 */
@Immutable
data class GlyphDot(
    val x: Float,
    val y: Float,
    val radius: Float,
    val isAccent: Boolean,
)

/** Procedural dot-matrix glyph families seeded from album or artist names. */
enum class GlyphFamily {
    CONCENTRIC_RINGS,
    RADIAL_SUNBURST,
    SPIRAL,
    HALFTONE_MATRIX,
}

/**
 * Immutable collection of normalized [dots] representing either a procedural name-seeded glyph or a
 * duotone halftone rendition of an album cover, with an optional extracted dominant seed color
 * (`dominantColorArgb`).
 */
@Immutable
data class GlyphPattern(
    val dots: ImmutableList<GlyphDot>,
    val dominantColorArgb: Int? = null,
)
