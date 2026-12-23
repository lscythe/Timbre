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

package dev.lscythe.app.timbre.core.ui.artwork

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import dev.lscythe.app.timbre.core.designsystem.shape.PlaylistArtworkSpec
import dev.lscythe.app.timbre.core.designsystem.shape.PlaylistArtworkUriCodec
import dev.lscythe.app.timbre.core.designsystem.shape.PlaylistCoverTile
import dev.lscythe.app.timbre.core.designsystem.theme.LocalTimbreBrandAccent

private const val DEFAULT_PLAYLIST_DECODE_PX = 256

/**
 * Renders a playlist's cover artwork, honoring custom `timbre://playlist-art?...` specifications
 * (shape + pattern + color), external image URIs, or a deterministic name-seeded
 * [PlaylistArtworkSpec.defaultFor] cover so Library, Detail, Options, and Edit always match.
 */
@Composable
fun PlaylistCoverArtwork(
    playlistName: String,
    artworkUri: String?,
    modifier: Modifier = Modifier,
    decodeSizePx: Int = DEFAULT_PLAYLIST_DECODE_PX,
) {
    val customSpec = remember(artworkUri) { PlaylistArtworkUriCodec.decode(artworkUri) }
    val defaultSpec = remember(playlistName) { PlaylistArtworkSpec.defaultFor(playlistName) }
    val resolvedSpec = customSpec ?: defaultSpec

    if (customSpec != null || artworkUri.isNullOrBlank()) {
        PlaylistCoverTile(spec = resolvedSpec, seed = playlistName, modifier = modifier)
        return
    }

    val brandAccent = LocalTimbreBrandAccent.current
    TimbreArtwork(
        artworkUri = artworkUri,
        contentDescription = playlistName,
        decodeSizePx = decodeSizePx,
        glyphSeed = playlistName,
        shapeOverride = resolvedSpec.shape.toComposeShape(),
        containerColorOverride = resolvedSpec.color.containerColor(brandAccent),
        glyphPaletteOverride =
            GlyphPalette(
                dotColor = resolvedSpec.color.dotColor,
                accentColor = resolvedSpec.color.accentColor(brandAccent),
            ),
        modifier = modifier,
    )
}
