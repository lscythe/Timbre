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

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import coil3.SingletonImageLoader
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.decode.DataSource
import coil3.memory.MemoryCache
import coil3.request.ImageRequest
import coil3.request.crossfade
import coil3.size.Precision
import dev.lscythe.app.timbre.core.designsystem.component.loading.DotMatrixImageLoadingOverlay
import dev.lscythe.app.timbre.core.designsystem.component.motion.RadialReveal
import dev.lscythe.app.timbre.core.designsystem.glyph.COMPACT_HALFTONE_GRID_SIZE
import dev.lscythe.app.timbre.core.designsystem.glyph.DEFAULT_HALFTONE_GRID_SIZE
import dev.lscythe.app.timbre.core.designsystem.glyph.GlyphCanvas
import dev.lscythe.app.timbre.core.designsystem.glyph.GlyphPainter
import dev.lscythe.app.timbre.core.designsystem.glyph.NameGlyphGenerator
import dev.lscythe.app.timbre.core.designsystem.shape.expressiveGlyphTileColorsFor
import dev.lscythe.app.timbre.core.designsystem.theme.LocalTimbreDarkTheme
import dev.lscythe.app.timbre.core.model.ArtworkDisplayStyle
import dev.lscythe.app.timbre.core.resources.icons.Album
import dev.lscythe.app.timbre.core.resources.icons.Artist
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import dev.lscythe.app.timbre.core.resources.icons.Track
import dev.lscythe.app.timbre.core.ui.glyph.rememberCoverGlyph

const val DEFAULT_ARTWORK_DECODE_SIZE_PX = 128
private const val ARTWORK_BUCKET_SMALL_PX = 160
private const val ARTWORK_BUCKET_MEDIUM_PX = 384
private const val ARTWORK_BUCKET_LARGE_PX = 512
private val StandardArtworkBuckets =
    listOf(ARTWORK_BUCKET_LARGE_PX, ARTWORK_BUCKET_MEDIUM_PX, ARTWORK_BUCKET_SMALL_PX)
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
    shapeOverride: Shape? = null,
    containerColorOverride: Color? = null,
    glyphPaletteOverride: GlyphPalette? = null,
    defaults: TimbreArtworkDefaults = rememberTimbreArtworkDefaults(),
) {
    val effectiveShape = shapeOverride ?: defaults.shape
    val cleanSeed = glyphSeed?.takeIf(String::isNotBlank)
    val (effectiveContainerColor, effectiveGlyphPalette) =
        rememberArtworkColors(
            cleanSeed = cleanSeed,
            containerColorOverride = containerColorOverride,
            glyphPaletteOverride = glyphPaletteOverride,
            defaults = defaults,
        )
    val artworkModifier = modifier.clip(effectiveShape).background(effectiveContainerColor)
    val fallbackPattern = remember(cleanSeed) { cleanSeed?.let(NameGlyphGenerator::generate) }
    val fallbackPainter =
        remember(fallbackPattern, effectiveGlyphPalette, defaults.fallbackPainter) {
            if (fallbackPattern != null) {
                GlyphPainter(
                    pattern = fallbackPattern,
                    dotColor = effectiveGlyphPalette.dotColor,
                    accentColor = effectiveGlyphPalette.accentColor,
                )
            } else {
                defaults.fallbackPainter
            }
        }
    val effectiveStyle = displayStyleOverride ?: defaults.artworkDisplayStyle

    if (artworkUri.isNullOrBlank()) {
        Image(
            painter = fallbackPainter,
            contentDescription = contentDescription,
            modifier = artworkModifier,
        )
        return
    }
    RadialReveal(
        isRevealed = effectiveStyle == ArtworkDisplayStyle.DOTS,
        modifier = modifier.clip(effectiveShape),
        base = {
            CoverAsyncArtwork(
                artworkUri = artworkUri,
                contentDescription = contentDescription,
                decodeSizePx = decodeSizePx,
                fallbackPainter = fallbackPainter,
                hasGlyphFallback = fallbackPattern != null,
                keepPreviousCoverWhileLoading = keepPreviousCoverWhileLoading,
                defaults = defaults,
                modifier = Modifier.background(effectiveContainerColor),
            )
        },
    ) {
        CoverGlyphArtwork(
            artworkUri = artworkUri,
            fallbackSeed = cleanSeed.orEmpty(),
            decodeSizePx = decodeSizePx,
            keepPreviousWhileLoading = keepPreviousCoverWhileLoading,
            seededContainerColor = effectiveContainerColor,
            seededGlyphPalette = effectiveGlyphPalette,
            defaults = defaults,
        )
    }
}

@Composable
private fun CoverGlyphArtwork(
    artworkUri: String,
    fallbackSeed: String,
    decodeSizePx: Int,
    keepPreviousWhileLoading: Boolean,
    seededContainerColor: Color,
    seededGlyphPalette: GlyphPalette,
    defaults: TimbreArtworkDefaults,
    modifier: Modifier = Modifier,
) {
    val gridSize =
        if (decodeSizePx <= COMPACT_GLYPH_DECODE_THRESHOLD_PX) {
            COMPACT_HALFTONE_GRID_SIZE
        } else {
            DEFAULT_HALFTONE_GRID_SIZE
        }
    val pattern =
        rememberCoverGlyph(
            artworkUri = artworkUri,
            fallbackSeed = fallbackSeed,
            gridSize = gridSize,
            keepPreviousWhileLoading = keepPreviousWhileLoading,
            platformContext = defaults.platformContext,
        )
    val coverAccent = pattern.dominantColorArgb?.let(::Color)
    val containerColor = if (coverAccent != null) defaults.containerColor else seededContainerColor
    val dotColor =
        if (coverAccent != null) defaults.glyphPalette.dotColor else seededGlyphPalette.dotColor
    GlyphCanvas(
        pattern = pattern,
        dotColor = dotColor,
        accentColor = coverAccent ?: seededGlyphPalette.accentColor,
        containerColor = containerColor,
        modifier = modifier,
    )
}

@Composable
private fun rememberArtworkColors(
    cleanSeed: String?,
    containerColorOverride: Color?,
    glyphPaletteOverride: GlyphPalette?,
    defaults: TimbreArtworkDefaults,
): Pair<Color, GlyphPalette> {
    val isDarkTheme = LocalTimbreDarkTheme.current
    val seeded =
        remember(cleanSeed, isDarkTheme) {
            cleanSeed?.let { seed ->
                expressiveGlyphTileColorsFor(seed = seed, isDarkTheme = isDarkTheme)
            }
        }
    val containerColor = containerColorOverride ?: seeded?.containerColor ?: defaults.containerColor
    val glyphPalette =
        glyphPaletteOverride
            ?: seeded?.let { colors ->
                GlyphPalette(dotColor = colors.dotColor, accentColor = colors.accentColor)
            }
            ?: defaults.glyphPalette
    return containerColor to glyphPalette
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
    val bucketSizePx = normalizeArtworkDecodeSizePx(decodeSizePx)
    val cacheKey = artworkCacheKey(artworkUri, bucketSizePx)
    val lastLoadedCacheKey = remember { LastCacheKeyRef() }
    val cachedKey = rememberCachedArtworkKey(defaults.platformContext, artworkUri, bucketSizePx)
    val loadState = remember(cacheKey) { CoverLoadState() }
    val previousCoverKey =
        lastLoadedCacheKey.value?.takeIf { keepPreviousCoverWhileLoading && it != cacheKey }
    val fallbackPlaceholderKey = cachedKey?.takeIf { previousCoverKey == null && it != cacheKey }
    val imageRequest =
        remember(
            defaults.platformContext,
            artworkUri,
            bucketSizePx,
            previousCoverKey,
            fallbackPlaceholderKey,
        ) {
            buildCoverImageRequest(
                platformContext = defaults.platformContext,
                artworkUri = artworkUri,
                bucketSizePx = bucketSizePx,
                placeholderKey = previousCoverKey ?: fallbackPlaceholderKey,
                crossfadeEnabled = previousCoverKey != null,
            )
        }
    Box(modifier = modifier) {
        AsyncImage(
            model = imageRequest,
            contentDescription = contentDescription,
            placeholder = if (hasGlyphFallback) null else defaults.fallbackPainter,
            error = fallbackPainter,
            fallback = fallbackPainter,
            onLoading = {
                loadState.onLoading(keepPreviousCoverWhileLoading || cachedKey != null)
            },
            onSuccess = { success ->
                if (keepPreviousCoverWhileLoading) {
                    lastLoadedCacheKey.value = cacheKey
                }
                loadState.onSuccess(success.result.dataSource == DataSource.MEMORY_CACHE)
            },
            onError = { loadState.onError() },
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize(),
        )
        DotMatrixImageLoadingOverlay(
            isLoading = loadState.isLoading,
            isRevealing = loadState.isRevealing,
            onRevealFinish = loadState::onRevealFinish,
            modifier = Modifier.matchParentSize(),
        )
    }
}

private class CoverLoadState {
    var isLoading by mutableStateOf(false)
        private set

    var isRevealing by mutableStateOf(false)
        private set

    private var hasSeenLoading: Boolean = false

    fun onLoading(shouldSkipOverlay: Boolean) {
        if (!shouldSkipOverlay) {
            isLoading = true
            hasSeenLoading = true
        }
    }

    fun onSuccess(isFromMemoryCache: Boolean) {
        if (isFromMemoryCache) {
            isLoading = false
            isRevealing = false
        } else if (hasSeenLoading) {
            isLoading = false
            isRevealing = true
        }
    }

    fun onError() {
        isLoading = false
        isRevealing = false
    }

    fun onRevealFinish() {
        isRevealing = false
    }
}

internal fun normalizeArtworkDecodeSizePx(decodeSizePx: Int): Int =
    when {
        decodeSizePx <= ARTWORK_BUCKET_SMALL_PX -> ARTWORK_BUCKET_SMALL_PX
        decodeSizePx <= ARTWORK_BUCKET_MEDIUM_PX -> ARTWORK_BUCKET_MEDIUM_PX
        decodeSizePx <= ARTWORK_BUCKET_LARGE_PX -> ARTWORK_BUCKET_LARGE_PX
        else -> decodeSizePx
    }

internal fun artworkCacheKey(artworkUri: String, bucketSizePx: Int): String =
    "${artworkUri}_$bucketSizePx"

internal fun fallbackCacheKeysFor(artworkUri: String, bucketSizePx: Int): List<String> =
    StandardArtworkBuckets.filter { bucket -> bucket != bucketSizePx }
        .map { bucket -> artworkCacheKey(artworkUri, bucket) }

@Composable
private fun rememberCachedArtworkKey(
    platformContext: PlatformContext,
    artworkUri: String,
    bucketSizePx: Int,
): String? =
    remember(platformContext, artworkUri, bucketSizePx) {
        val memoryCache = SingletonImageLoader.get(platformContext).memoryCache
        val candidates =
            listOf(artworkCacheKey(artworkUri, bucketSizePx)) +
                fallbackCacheKeysFor(artworkUri, bucketSizePx)
        candidates.firstOrNull { key -> memoryCache?.get(MemoryCache.Key(key)) != null }
    }

private fun buildCoverImageRequest(
    platformContext: PlatformContext,
    artworkUri: String,
    bucketSizePx: Int,
    placeholderKey: String?,
    crossfadeEnabled: Boolean,
): ImageRequest =
    ImageRequest.Builder(platformContext)
        .data(artworkUri)
        .memoryCacheKey(artworkCacheKey(artworkUri, bucketSizePx))
        .apply {
            if (placeholderKey != null) {
                placeholderMemoryCacheKey(placeholderKey)
            }
            if (crossfadeEnabled) {
                crossfade(true)
            }
        }
        .size(bucketSizePx)
        .precision(Precision.INEXACT)
        .build()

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
