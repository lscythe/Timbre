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

package dev.lscythe.app.timbre.feature.detail.common.component

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.lscythe.app.timbre.core.designsystem.shape.ExpressiveShapeRole
import dev.lscythe.app.timbre.core.designsystem.shape.expressiveGlyphTileColorsFor
import dev.lscythe.app.timbre.core.designsystem.shape.rememberExpressiveShape
import dev.lscythe.app.timbre.core.designsystem.theme.LocalTimbreDarkTheme
import dev.lscythe.app.timbre.core.ui.artwork.GlyphPalette
import dev.lscythe.app.timbre.core.ui.artwork.TimbreArtwork

private const val SUMMARY_ARTWORK_DECODE_PX = 128
private val SummaryArtworkSize = 48.dp

@Composable
internal fun ExpressiveSummaryArtwork(
    seed: String,
    role: ExpressiveShapeRole,
    artworkUri: String?,
    modifier: Modifier = Modifier,
) {
    val shape = rememberExpressiveShape(seed = seed, role = role)
    val isDark = LocalTimbreDarkTheme.current
    val tileColors =
        remember(seed, isDark) { expressiveGlyphTileColorsFor(seed = seed, isDarkTheme = isDark) }
    TimbreArtwork(
        artworkUri = artworkUri,
        contentDescription = seed,
        decodeSizePx = SUMMARY_ARTWORK_DECODE_PX,
        glyphSeed = seed,
        shapeOverride = shape,
        containerColorOverride = tileColors.containerColor,
        glyphPaletteOverride =
            GlyphPalette(dotColor = tileColors.dotColor, accentColor = tileColors.accentColor),
        modifier = modifier.size(SummaryArtworkSize),
    )
}
