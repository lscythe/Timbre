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

package dev.lscythe.app.timbre.core.ui.glyph

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.size.Precision
import dev.lscythe.app.timbre.core.common.DefaultAppDispatchers
import dev.lscythe.app.timbre.core.designsystem.glyph.DEFAULT_HALFTONE_GRID_SIZE
import dev.lscythe.app.timbre.core.designsystem.glyph.GlyphPattern
import dev.lscythe.app.timbre.core.designsystem.glyph.HalftoneGlyphConverter
import dev.lscythe.app.timbre.core.designsystem.glyph.NameGlyphGenerator
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

private const val GLYPH_SAMPLE_SIZE_PX = 48
private const val DEFAULT_CACHE_MAX_ENTRIES = 128

internal class RgbaPixelGrid(
    val pixels: IntArray,
    val width: Int,
    val height: Int,
)

internal data class CoverGlyphKey(
    val artworkUri: String,
    val gridSize: Int,
)

/**
 * Bounded LRU cache of computed cover [GlyphPattern]s accessed on the main coroutine context while
 * heavy pixel quantization runs off-thread.
 */
internal class CoverGlyphCache(
    private val maxEntries: Int = DEFAULT_CACHE_MAX_ENTRIES,
) {
    private val entries = LinkedHashMap<CoverGlyphKey, GlyphPattern>()

    fun get(key: CoverGlyphKey): GlyphPattern? {
        val existing = entries.remove(key) ?: return null
        entries[key] = existing
        return existing
    }

    fun put(key: CoverGlyphKey, value: GlyphPattern) {
        if (maxEntries <= 0) return
        entries.remove(key)
        entries[key] = value
        while (entries.size > maxEntries) {
            val oldestKey = entries.keys.firstOrNull() ?: break
            entries.remove(oldestKey)
        }
    }
}

private val DefaultCoverGlyphCache = CoverGlyphCache()

/**
 * Loads and caches a duotone halftone [GlyphPattern] (plus dominant MaterialKolor seed color) from
 * [artworkUri] via Coil 3, falling back to a deterministic [NameGlyphGenerator] pattern from
 * [fallbackSeed] while loading or when [artworkUri] is blank or fails to decode.
 */
@Composable
fun rememberCoverGlyph(
    artworkUri: String?,
    fallbackSeed: String,
    gridSize: Int = DEFAULT_HALFTONE_GRID_SIZE,
    keepPreviousWhileLoading: Boolean = false,
    platformContext: PlatformContext = LocalPlatformContext.current,
    computationDispatcher: CoroutineDispatcher = DefaultAppDispatchers.default,
): GlyphPattern {
    val fallbackPattern = remember(fallbackSeed) { NameGlyphGenerator.generate(fallbackSeed) }
    val cleanUri = artworkUri?.takeIf(String::isNotBlank)
    val cacheKey = remember(cleanUri, gridSize) { cleanUri?.let { CoverGlyphKey(it, gridSize) } }
    val cachedPattern = remember(cacheKey) { cacheKey?.let(DefaultCoverGlyphCache::get) }
    var resolvedPattern by remember { mutableStateOf(cachedPattern ?: fallbackPattern) }

    LaunchedEffect(platformContext, cacheKey, fallbackPattern, keepPreviousWhileLoading) {
        if (cacheKey == null) {
            resolvedPattern = fallbackPattern
            return@LaunchedEffect
        }
        if (cachedPattern != null) {
            resolvedPattern = cachedPattern
            return@LaunchedEffect
        }
        if (!keepPreviousWhileLoading) {
            resolvedPattern = fallbackPattern
        }
        resolvedPattern =
            loadAndCacheCoverGlyph(
                platformContext = platformContext,
                cacheKey = cacheKey,
                fallbackPattern = fallbackPattern,
                computationDispatcher = computationDispatcher,
            )
    }

    return when {
        cacheKey == null -> fallbackPattern
        cachedPattern != null -> cachedPattern
        else -> resolvedPattern
    }
}

/**
 * Pre-warms [DefaultCoverGlyphCache] for [artworkUri] at [gridSize] so surfaces like Now Playing
 * render the halftone glyph and dominant color on frame zero without flashing a fallback pattern.
 */
suspend fun prefetchCoverGlyph(
    platformContext: PlatformContext,
    artworkUri: String?,
    gridSize: Int = DEFAULT_HALFTONE_GRID_SIZE,
    computationDispatcher: CoroutineDispatcher = DefaultAppDispatchers.default,
) {
    val cleanUri = artworkUri?.takeIf(String::isNotBlank) ?: return
    val cacheKey = CoverGlyphKey(cleanUri, gridSize)
    if (DefaultCoverGlyphCache.get(cacheKey) != null) return
    val loaded =
        loadCoverGlyph(
            platformContext = platformContext,
            artworkUri = cleanUri,
            gridSize = gridSize,
            computationDispatcher = computationDispatcher,
        )
    if (loaded != null && loaded.dots.isNotEmpty()) {
        DefaultCoverGlyphCache.put(cacheKey, loaded)
    }
}

private suspend fun loadAndCacheCoverGlyph(
    platformContext: PlatformContext,
    cacheKey: CoverGlyphKey,
    fallbackPattern: GlyphPattern,
    computationDispatcher: CoroutineDispatcher,
): GlyphPattern {
    DefaultCoverGlyphCache.get(cacheKey)?.let { cached ->
        return cached
    }
    val loaded =
        loadCoverGlyph(
            platformContext = platformContext,
            artworkUri = cacheKey.artworkUri,
            gridSize = cacheKey.gridSize,
            computationDispatcher = computationDispatcher,
        )
    if (loaded != null && loaded.dots.isNotEmpty()) {
        DefaultCoverGlyphCache.put(cacheKey, loaded)
        return loaded
    }
    return fallbackPattern
}

private suspend fun loadCoverGlyph(
    platformContext: PlatformContext,
    artworkUri: String,
    gridSize: Int,
    computationDispatcher: CoroutineDispatcher,
): GlyphPattern? {
    val request =
        ImageRequest.Builder(platformContext)
            .data(artworkUri)
            .size(GLYPH_SAMPLE_SIZE_PX)
            .precision(Precision.EXACT)
            .configureSoftwareBitmap()
            .build()
    val result = SingletonImageLoader.get(platformContext).execute(request) as? SuccessResult
    val image = result?.image ?: return null
    return withContext(computationDispatcher) {
        val pixelGrid = image.extractArgbPixels() ?: return@withContext null
        HalftoneGlyphConverter.convert(
            argbPixels = pixelGrid.pixels,
            width = pixelGrid.width,
            height = pixelGrid.height,
            gridSize = gridSize,
        )
    }
}
