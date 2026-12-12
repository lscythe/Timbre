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

package dev.lscythe.app.timbre.core.designsystem.shape

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.graphics.shapes.RoundedPolygon

private const val FNV_OFFSET_BASIS = 0x811c9dc5u
private const val FNV_PRIME = 0x01000193u
private const val POSITIVE_INT_MASK = 0x7fffffffu
private const val TONE_SALT = "#tone"
private const val SHAPE_SALT = "#shape"

private val LightInkSurface = Color(0xFF1C1B1F)
private val LightCrimsonSurface = Color(0xFFC63530)
private val LightStoneSurface = Color(0xFFE5E3DD)
private val LightWhiteSurface = Color(0xFFFFFFFF)
private val LightBlushSurface = Color(0xFFF7DDD6)

private val DarkInkSurface = Color(0xFF1F1F1F)
private val DarkCrimsonSurface = Color(0xFFE03E38)
private val DarkStoneSurface = Color(0xFF2B2A28)
private val DarkIvorySurface = Color(0xFFECEAE4)
private val DarkBlushSurface = Color(0xFF362220)

enum class ExpressiveShapeRole {
    ARTIST,
    ALBUM,
    GENRE,
}

@Immutable
data class ExpressiveGlyphTileColors(
    val containerColor: Color,
    val dotColor: Color,
    val accentColor: Color,
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
internal val CuratedExpressivePolygons: List<RoundedPolygon> by lazy {
    listOf(
        MaterialShapes.Square,
        MaterialShapes.Arch,
        MaterialShapes.Cookie6Sided,
        MaterialShapes.Sunny,
        MaterialShapes.Ghostish,
        MaterialShapes.PixelCircle,
        MaterialShapes.Cookie9Sided,
        MaterialShapes.Cookie12Sided,
    )
}

private val LightArtistTones: List<ExpressiveGlyphTileColors> =
    listOf(
        ExpressiveGlyphTileColors(
            containerColor = LightInkSurface,
            dotColor = Color.White,
            accentColor = LightCrimsonSurface,
        ),
        ExpressiveGlyphTileColors(
            containerColor = LightCrimsonSurface,
            dotColor = Color.White,
            accentColor = LightInkSurface,
        ),
        ExpressiveGlyphTileColors(
            containerColor = LightStoneSurface,
            dotColor = LightInkSurface,
            accentColor = LightCrimsonSurface,
        ),
        ExpressiveGlyphTileColors(
            containerColor = LightWhiteSurface,
            dotColor = LightInkSurface,
            accentColor = LightCrimsonSurface,
        ),
        ExpressiveGlyphTileColors(
            containerColor = LightBlushSurface,
            dotColor = LightInkSurface,
            accentColor = LightCrimsonSurface,
        ),
    )

private val DarkArtistTones: List<ExpressiveGlyphTileColors> =
    listOf(
        ExpressiveGlyphTileColors(
            containerColor = DarkInkSurface,
            dotColor = Color.White,
            accentColor = DarkCrimsonSurface,
        ),
        ExpressiveGlyphTileColors(
            containerColor = DarkCrimsonSurface,
            dotColor = Color.White,
            accentColor = LightInkSurface,
        ),
        ExpressiveGlyphTileColors(
            containerColor = DarkStoneSurface,
            dotColor = Color.White,
            accentColor = DarkCrimsonSurface,
        ),
        ExpressiveGlyphTileColors(
            containerColor = DarkIvorySurface,
            dotColor = LightInkSurface,
            accentColor = LightCrimsonSurface,
        ),
        ExpressiveGlyphTileColors(
            containerColor = DarkBlushSurface,
            dotColor = Color.White,
            accentColor = DarkCrimsonSurface,
        ),
    )

fun expressivePolygonFor(seed: String, role: ExpressiveShapeRole): RoundedPolygon {
    val saltedSeed = "${role.name}:${seed.trim().lowercase()}"
    return CuratedExpressivePolygons[
        expressiveShapeIndex(seed = saltedSeed, count = CuratedExpressivePolygons.size),
    ]
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun rememberExpressiveShape(seed: String, role: ExpressiveShapeRole): Shape =
    expressivePolygonFor(seed = seed, role = role).toShape()

fun expressiveGlyphTileColorsFor(
    seed: String,
    isDarkTheme: Boolean,
): ExpressiveGlyphTileColors {
    val pool = if (isDarkTheme) DarkArtistTones else LightArtistTones
    val index = fnv1aHash("${seed.trim().lowercase()}$TONE_SALT").mod(pool.size)
    return pool[index]
}

internal fun expressiveShapeIndex(seed: String, count: Int): Int {
    if (count <= 1) return 0
    return fnv1aHash("${seed.trim().lowercase()}$SHAPE_SALT").mod(count)
}

private fun fnv1aHash(input: String): Int {
    var hash = FNV_OFFSET_BASIS
    for (index in input.indices) {
        hash = hash xor input[index].code.toUInt()
        hash *= FNV_PRIME
    }
    return (hash and POSITIVE_INT_MASK).toInt()
}
