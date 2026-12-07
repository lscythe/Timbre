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

package dev.lscythe.app.timbre.core.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.PlatformContext
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.size.Precision
import dev.lscythe.app.timbre.core.resources.icons.Album
import dev.lscythe.app.timbre.core.resources.icons.Artist
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import dev.lscythe.app.timbre.core.resources.icons.Track

const val DEFAULT_ARTWORK_DECODE_SIZE_PX = 128
private val FallbackIconSize = 24.dp

/**
 * Pre-resolved theme tokens, shared fallback [Painter], and Coil [PlatformContext] hoisted above
 * lazy lists so individual rows avoid per-item `rememberVectorPainter` and `CompositionLocal`
 * overhead while scrolling.
 */
@Immutable
class TimbreArtworkDefaults(
    val shape: Shape,
    val containerColor: Color,
    val fallbackPainter: Painter,
    val platformContext: PlatformContext,
)

enum class ArtworkKind {
    TRACK,
    ALBUM,
    ARTIST,
}

/** Remembers [TimbreArtworkDefaults] once per list or screen container. */
@Composable
fun rememberTimbreArtworkDefaults(kind: ArtworkKind = ArtworkKind.TRACK): TimbreArtworkDefaults {
    val shape = MaterialTheme.shapes.small
    val containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val fallbackTint = MaterialTheme.colorScheme.onSurfaceVariant
    val iconPainter =
        rememberVectorPainter(
            when (kind) {
                ArtworkKind.TRACK -> TimbreIcons.Track
                ArtworkKind.ALBUM -> TimbreIcons.Album
                ArtworkKind.ARTIST -> TimbreIcons.Artist
            },
        )
    val platformContext = LocalPlatformContext.current
    return remember(shape, containerColor, fallbackTint, iconPainter, platformContext) {
        TimbreArtworkDefaults(
            shape = shape,
            containerColor = containerColor,
            fallbackPainter =
                CenteredPlaceholderPainter(
                    iconPainter = iconPainter,
                    iconSize = FallbackIconSize,
                    tintFilter = ColorFilter.tint(fallbackTint),
                ),
            platformContext = platformContext,
        )
    }
}

/**
 * Renders track or album artwork using Coil 3 inside a rounded surface container, subsampling to
 * [decodeSizePx] for smooth scrolling and displaying a centered placeholder icon when [artworkUri]
 * is blank or fails to load.
 */
@Composable
fun TimbreArtwork(
    artworkUri: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    decodeSizePx: Int = DEFAULT_ARTWORK_DECODE_SIZE_PX,
    defaults: TimbreArtworkDefaults = rememberTimbreArtworkDefaults(),
) {
    val artworkModifier = modifier.clip(defaults.shape).background(defaults.containerColor)

    if (artworkUri.isNullOrBlank()) {
        Image(
            painter = defaults.fallbackPainter,
            contentDescription = contentDescription,
            modifier = artworkModifier,
        )
    } else {
        val imageRequest =
            remember(defaults.platformContext, artworkUri, decodeSizePx) {
                ImageRequest.Builder(defaults.platformContext)
                    .data(artworkUri)
                    .memoryCacheKey("${artworkUri}_$decodeSizePx")
                    .size(decodeSizePx)
                    .precision(Precision.INEXACT)
                    .build()
            }
        AsyncImage(
            model = imageRequest,
            contentDescription = contentDescription,
            placeholder = defaults.fallbackPainter,
            error = defaults.fallbackPainter,
            fallback = defaults.fallbackPainter,
            contentScale = ContentScale.Crop,
            modifier = artworkModifier,
        )
    }
}

private class CenteredPlaceholderPainter(
    private val iconPainter: Painter,
    private val iconSize: Dp,
    private val tintFilter: ColorFilter,
) : Painter() {
    private var currentAlpha: Float = 1f

    override val intrinsicSize: Size = Size.Unspecified

    override fun applyAlpha(alpha: Float): Boolean {
        currentAlpha = alpha
        return true
    }

    override fun DrawScope.onDraw() {
        val iconPx = iconSize.toPx().coerceAtMost(minOf(size.width, size.height))
        val left = (size.width - iconPx) / 2f
        val top = (size.height - iconPx) / 2f
        translate(left = left, top = top) {
            with(iconPainter) {
                draw(
                    size = Size(iconPx, iconPx),
                    alpha = currentAlpha,
                    colorFilter = tintFilter,
                )
            }
        }
    }
}
