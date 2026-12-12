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

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.graphics.shapes.RoundedPolygon
import dev.lscythe.app.timbre.core.designsystem.glyph.GlyphCanvas
import dev.lscythe.app.timbre.core.designsystem.glyph.GlyphFamily
import dev.lscythe.app.timbre.core.designsystem.glyph.NameGlyphGenerator

private const val PLAYLIST_ART_SCHEME = "timbre://playlist-art?"
private const val PLAYLIST_PATTERN_SEED = "timbre_playlist_cover"
private const val FNV_OFFSET_BASIS = 0x811c9dc5.toInt()
private const val FNV_PRIME = 0x01000193
private const val SHAPE_SALT = 0x1a2b3c4d
private const val PATTERN_SALT = 0x5e6f7a8b
private const val COLOR_SALT = 0x3c4d5e6f
private const val MIX_SHIFT_BITS = 16
private const val MIX_MULTIPLIER = 0x45d9f3b

private val SwatchObsidian = Color(0xFF16161A)
private val SwatchCrimson = Color(0xFFD62828)
private val SwatchNavy = Color(0xFF14213D)
private val SwatchStone = Color(0xFFDBD8D0)
private val SwatchBlush = Color(0xFFFAD4C4)
private val SwatchPaper = Color(0xFFFFFFFF)

enum class PlaylistCoverShape(val token: String, val label: String) {
    COOKIE_6("cookie6", "6-sided cookie"),
    COOKIE_9("cookie9", "9-sided cookie"),
    GHOSTISH("ghostish", "Ghost-ish"),
    COOKIE_12("cookie12", "12-sided cookie"),
    SUNNY("sunny", "Sunny"),
    PIXEL_CIRCLE("pixelcircle", "Pixel circle"),
    ARCH("arch", "Arch"),
    SQUARE("square", "Square");

    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    fun toPolygon(): RoundedPolygon =
        when (this) {
            COOKIE_6 -> MaterialShapes.Cookie6Sided
            COOKIE_9 -> MaterialShapes.Cookie9Sided
            GHOSTISH -> MaterialShapes.Ghostish
            COOKIE_12 -> MaterialShapes.Cookie12Sided
            SUNNY -> MaterialShapes.Sunny
            PIXEL_CIRCLE -> MaterialShapes.PixelCircle
            ARCH -> MaterialShapes.Arch
            SQUARE -> MaterialShapes.Square
        }

    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    @Composable
    fun toComposeShape(): Shape = toPolygon().toShape()

    companion object {
        fun fromToken(token: String?): PlaylistCoverShape =
            entries.firstOrNull { entry -> entry.token.equals(token, ignoreCase = true) }
                ?: COOKIE_6
    }
}

enum class PlaylistCoverPattern(
    val token: String,
    val label: String,
    val glyphFamily: GlyphFamily,
) {
    RINGS("rings", "RINGS", GlyphFamily.CONCENTRIC_RINGS),
    GRID("grid", "GRID", GlyphFamily.DIAMOND_LATTICE),
    SPIRAL("spiral", "SPIRAL", GlyphFamily.SPIRAL),
    HALFTONE("halftone", "HALFTONE", GlyphFamily.HALFTONE_MATRIX),
    EQ("eq", "EQ", GlyphFamily.EQUALIZER_BARS);

    companion object {
        fun fromToken(token: String?): PlaylistCoverPattern =
            entries.firstOrNull { entry -> entry.token.equals(token, ignoreCase = true) } ?: RINGS
    }
}

enum class PlaylistCoverColor(
    val token: String,
    val label: String,
    val containerColor: Color,
    val dotColor: Color,
    val accentColor: Color,
    val isDarkSwatch: Boolean,
) {
    OBSIDIAN(
        token = "obsidian",
        label = "Obsidian",
        containerColor = SwatchObsidian,
        dotColor = Color.White,
        accentColor = SwatchCrimson,
        isDarkSwatch = true,
    ),
    CRIMSON(
        token = "crimson",
        label = "Crimson",
        containerColor = SwatchCrimson,
        dotColor = Color.White,
        accentColor = SwatchObsidian,
        isDarkSwatch = true,
    ),
    NAVY(
        token = "navy",
        label = "Midnight navy",
        containerColor = SwatchNavy,
        dotColor = Color.White,
        accentColor = SwatchCrimson,
        isDarkSwatch = true,
    ),
    STONE(
        token = "stone",
        label = "Warm stone",
        containerColor = SwatchStone,
        dotColor = SwatchObsidian,
        accentColor = SwatchCrimson,
        isDarkSwatch = false,
    ),
    BLUSH(
        token = "blush",
        label = "Blush",
        containerColor = SwatchBlush,
        dotColor = SwatchObsidian,
        accentColor = SwatchCrimson,
        isDarkSwatch = false,
    ),
    PAPER(
        token = "paper",
        label = "Paper white",
        containerColor = SwatchPaper,
        dotColor = SwatchObsidian,
        accentColor = SwatchCrimson,
        isDarkSwatch = false,
    );

    companion object {
        fun fromToken(token: String?): PlaylistCoverColor =
            entries.firstOrNull { entry -> entry.token.equals(token, ignoreCase = true) } ?: NAVY
    }
}

@Immutable
data class PlaylistArtworkSpec(
    val shape: PlaylistCoverShape = PlaylistCoverShape.COOKIE_6,
    val pattern: PlaylistCoverPattern = PlaylistCoverPattern.RINGS,
    val color: PlaylistCoverColor = PlaylistCoverColor.NAVY,
    val isPinnedToHome: Boolean = false,
) {
    companion object {
        /**
         * Derives a deterministic default cover spec from [seed] (typically the playlist name) so
         * Library, Detail, Options, Save-to-Playlist, and Edit screens always render the exact same
         * shape, glyph pattern, and color even when no explicit `timbre://playlist-art` URI exists.
         */
        fun defaultFor(seed: String): PlaylistArtworkSpec {
            val normalized = seed.trim().lowercase().ifEmpty { PLAYLIST_PATTERN_SEED }
            val baseHash = fnv1a32(normalized)
            val shapeIdx = mixIndex(baseHash xor SHAPE_SALT, PlaylistCoverShape.entries.size)
            val patternIdx = mixIndex(baseHash xor PATTERN_SALT, PlaylistCoverPattern.entries.size)
            val colorIdx = mixIndex(baseHash xor COLOR_SALT, PlaylistCoverColor.entries.size)
            return PlaylistArtworkSpec(
                shape = PlaylistCoverShape.entries[shapeIdx],
                pattern = PlaylistCoverPattern.entries[patternIdx],
                color = PlaylistCoverColor.entries[colorIdx],
                isPinnedToHome = false,
            )
        }
    }
}

private fun fnv1a32(input: String): Int {
    var hash = FNV_OFFSET_BASIS
    for (ch in input) {
        hash = hash xor ch.code
        hash *= FNV_PRIME
    }
    return hash
}

private fun mixIndex(hash: Int, size: Int): Int {
    var mixed = hash
    mixed = mixed xor (mixed ushr MIX_SHIFT_BITS)
    mixed *= MIX_MULTIPLIER
    mixed = mixed xor (mixed ushr MIX_SHIFT_BITS)
    return (mixed and Int.MAX_VALUE) % size
}

object PlaylistArtworkUriCodec {
    fun encode(spec: PlaylistArtworkSpec): String =
        "${PLAYLIST_ART_SCHEME}shape=${spec.shape.token}" +
            "&pattern=${spec.pattern.token}" +
            "&color=${spec.color.token}" +
            "&pinned=${if (spec.isPinnedToHome) "1" else "0"}"

    fun decode(uri: String?): PlaylistArtworkSpec? {
        if (uri == null || !uri.startsWith(PLAYLIST_ART_SCHEME)) return null
        val params =
            uri.removePrefix(PLAYLIST_ART_SCHEME)
                .split('&')
                .mapNotNull { segment ->
                    val sep = segment.indexOf('=')
                    if (sep <= 0) null else segment.substring(0, sep) to segment.substring(sep + 1)
                }
                .toMap()
        return PlaylistArtworkSpec(
            shape = PlaylistCoverShape.fromToken(params["shape"]),
            pattern = PlaylistCoverPattern.fromToken(params["pattern"]),
            color = PlaylistCoverColor.fromToken(params["color"]),
            isPinnedToHome = params["pinned"] == "1",
        )
    }

    fun isEncodedArtworkUri(uri: String?): Boolean = uri?.startsWith(PLAYLIST_ART_SCHEME) == true
}

@Composable
fun PlaylistCoverTile(
    spec: PlaylistArtworkSpec,
    seed: String,
    modifier: Modifier = Modifier,
) {
    val shape = spec.shape.toComposeShape()
    val effectiveSeed = seed.trim().ifEmpty { PLAYLIST_PATTERN_SEED }
    val glyph =
        remember(effectiveSeed, spec.pattern) {
            NameGlyphGenerator.generate(
                seed = "$effectiveSeed:${spec.pattern.token}",
                family = spec.pattern.glyphFamily,
            )
        }

    Box(modifier = modifier.clip(shape)) {
        GlyphCanvas(
            pattern = glyph,
            dotColor = spec.color.dotColor,
            accentColor = spec.color.accentColor,
            containerColor = spec.color.containerColor,
            modifier = Modifier.fillMaxSize(),
        )
    }
}
