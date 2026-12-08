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
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.compositionLocalOf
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
import coil3.request.crossfade
import coil3.size.Precision
import dev.lscythe.app.timbre.core.designsystem.glyph.COMPACT_HALFTONE_GRID_SIZE
import dev.lscythe.app.timbre.core.designsystem.glyph.DEFAULT_HALFTONE_GRID_SIZE
import dev.lscythe.app.timbre.core.designsystem.glyph.GlyphCanvas
import dev.lscythe.app.timbre.core.designsystem.glyph.GlyphPainter
import dev.lscythe.app.timbre.core.designsystem.glyph.NameGlyphGenerator
import dev.lscythe.app.timbre.core.model.ArtworkDisplayStyle
import dev.lscythe.app.timbre.core.resources.icons.Album
import dev.lscythe.app.timbre.core.resources.icons.Artist
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import dev.lscythe.app.timbre.core.resources.icons.Track
import dev.lscythe.app.timbre.core.ui.glyph.rememberCoverGlyph

const val DEFAULT_ARTWORK_DECODE_SIZE_PX = 128
private const val COMPACT_GLYPH_DECODE_THRESHOLD_PX = 160
private val FallbackIconSize = 24.dp

/** App-wide artwork display style provided by the root shell from user settings. */
val LocalArtworkDisplayStyle: ProvidableCompositionLocal<ArtworkDisplayStyle> = compositionLocalOf {
    ArtworkDisplayStyle.COVER
}

/** Colors used when rendering procedural or cover-derived glyphs inside [TimbreArtwork]. */
@Immutable
data class GlyphPalette(
    val dotColor: Color,
    val accentColor: Color,
)

/**
 * Pre-resolved theme tokens, shared fallback [Painter], glyph colors, and Coil [PlatformContext]
 * hoisted above lazy lists so individual rows avoid per-item `rememberVectorPainter` and
 * `CompositionLocal` overhead while scrolling.
 */
@Immutable
class TimbreArtworkDefaults(
    val shape: Shape,
    val containerColor: Color,
    val fallbackPainter: Painter,
    val glyphPalette: GlyphPalette,
    val artworkDisplayStyle: ArtworkDisplayStyle,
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
    val colorScheme = MaterialTheme.colorScheme
    val containerColor = colorScheme.surfaceContainerHigh
    val fallbackTint = colorScheme.onSurfaceVariant
    val glyphPalette =
        remember(colorScheme.onSurface, colorScheme.primary) {
            GlyphPalette(dotColor = colorScheme.onSurface, accentColor = colorScheme.primary)
        }
    val artworkDisplayStyle = LocalArtworkDisplayStyle.current
    val iconPainter =
        rememberVectorPainter(
            when (kind) {
                ArtworkKind.TRACK -> TimbreIcons.Track
                ArtworkKind.ALBUM -> TimbreIcons.Album
                ArtworkKind.ARTIST -> TimbreIcons.Artist
            },
        )
    val platformContext = LocalPlatformContext.current
    return remember(
        shape,
        containerColor,
        fallbackTint,
        glyphPalette,
        artworkDisplayStyle,
        iconPainter,
        platformContext,
    ) {
        TimbreArtworkDefaults(
            shape = shape,
            containerColor = containerColor,
            fallbackPainter =
                CenteredPlaceholderPainter(
                    iconPainter = iconPainter,
                    iconSize = FallbackIconSize,
                    tintFilter = ColorFilter.tint(fallbackTint),
                ),
            glyphPalette = glyphPalette,
            artworkDisplayStyle = artworkDisplayStyle,
            platformContext = platformContext,
        )
    }
}

/**
 * Renders track, album, or artist artwork using Coil 3 inside a rounded surface container. Supports
 * both full cover rendering and duotone halftone dot-matrix rendering (governed by
 * [displayStyleOverride] or [LocalArtworkDisplayStyle]), and displays a deterministic procedural
 * glyph from [glyphSeed] whenever [artworkUri] is blank or fails to load.
 */
@Composable
fun TimbreArtwork(
    artworkUri: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    decodeSizePx: Int = DEFAULT_ARTWORK_DECODE_SIZE_PX,
    glyphSeed: String? = null,
    displayStyleOverride: ArtworkDisplayStyle? = null,
    keepPreviousCoverWhileLoading: Boolean = false,
    defaults: TimbreArtworkDefaults = rememberTimbreArtworkDefaults(),
) {
    val artworkModifier = modifier.clip(defaults.shape).background(defaults.containerColor)
    val cleanSeed = glyphSeed?.takeIf(String::isNotBlank)
    val fallbackPattern = remember(cleanSeed) { cleanSeed?.let(NameGlyphGenerator::generate) }
    val fallbackPainter =
        remember(fallbackPattern, defaults.glyphPalette, defaults.fallbackPainter) {
            if (fallbackPattern != null) {
                GlyphPainter(
                    pattern = fallbackPattern,
                    dotColor = defaults.glyphPalette.dotColor,
                    accentColor = defaults.glyphPalette.accentColor,
                )
            } else {
                defaults.fallbackPainter
            }
        }
    val effectiveStyle = displayStyleOverride ?: defaults.artworkDisplayStyle

    when {
        artworkUri.isNullOrBlank() -> {
            Image(
                painter = fallbackPainter,
                contentDescription = contentDescription,
                modifier = artworkModifier,
            )
        }

        effectiveStyle == ArtworkDisplayStyle.DOTS -> {
            val gridSize =
                if (decodeSizePx <= COMPACT_GLYPH_DECODE_THRESHOLD_PX) {
                    COMPACT_HALFTONE_GRID_SIZE
                } else {
                    DEFAULT_HALFTONE_GRID_SIZE
                }
            val pattern =
                rememberCoverGlyph(
                    artworkUri = artworkUri,
                    fallbackSeed = cleanSeed.orEmpty(),
                    gridSize = gridSize,
                    keepPreviousWhileLoading = keepPreviousCoverWhileLoading,
                    platformContext = defaults.platformContext,
                )
            GlyphCanvas(
                pattern = pattern,
                dotColor = defaults.glyphPalette.dotColor,
                accentColor = defaults.glyphPalette.accentColor,
                containerColor = defaults.containerColor,
                modifier = artworkModifier,
            )
        }

        else -> {
            CoverAsyncArtwork(
                artworkUri = artworkUri,
                contentDescription = contentDescription,
                decodeSizePx = decodeSizePx,
                fallbackPainter = fallbackPainter,
                hasGlyphFallback = fallbackPattern != null,
                keepPreviousCoverWhileLoading = keepPreviousCoverWhileLoading,
                defaults = defaults,
                modifier = artworkModifier,
            )
        }
    }
}

@Composable
private fun CoverAsyncArtwork(
    artworkUri: String,
    contentDescription: String?,
    decodeSizePx: Int,
    fallbackPainter: Painter,
    hasGlyphFallback: Boolean,
    keepPreviousCoverWhileLoading: Boolean,
    defaults: TimbreArtworkDefaults,
    modifier: Modifier = Modifier,
) {
    val cacheKey = "${artworkUri}_$decodeSizePx"
    val lastLoadedCacheKey = remember { LastCacheKeyRef() }
    val imageRequest =
        remember(
            defaults.platformContext,
            artworkUri,
            decodeSizePx,
            keepPreviousCoverWhileLoading,
        ) {
            val previousCoverKey =
                if (keepPreviousCoverWhileLoading) {
                    lastLoadedCacheKey.value?.takeIf { it != cacheKey }
                } else {
                    null
                }
            val thumbnailPlaceholderKey =
                if (previousCoverKey == null && decodeSizePx != DEFAULT_ARTWORK_DECODE_SIZE_PX) {
                    "${artworkUri}_$DEFAULT_ARTWORK_DECODE_SIZE_PX"
                } else {
                    null
                }
            ImageRequest.Builder(defaults.platformContext)
                .data(artworkUri)
                .memoryCacheKey(cacheKey)
                .apply {
                    when {
                        previousCoverKey != null -> {
                            placeholderMemoryCacheKey(previousCoverKey)
                            crossfade(true)
                        }

                        thumbnailPlaceholderKey != null -> {
                            placeholderMemoryCacheKey(thumbnailPlaceholderKey)
                        }
                    }
                }
                .size(decodeSizePx)
                .precision(Precision.INEXACT)
                .build()
        }
    AsyncImage(
        model = imageRequest,
        contentDescription = contentDescription,
        placeholder = if (hasGlyphFallback) null else defaults.fallbackPainter,
        error = fallbackPainter,
        fallback = fallbackPainter,
        onSuccess = {
            if (keepPreviousCoverWhileLoading) {
                lastLoadedCacheKey.value = cacheKey
            }
        },
        contentScale = ContentScale.Crop,
        modifier = modifier,
    )
}

private class LastCacheKeyRef(var value: String? = null)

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
