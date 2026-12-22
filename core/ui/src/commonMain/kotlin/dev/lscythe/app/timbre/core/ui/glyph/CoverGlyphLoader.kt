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
import coil3.disk.DiskCache
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.size.Precision
import dev.lscythe.app.timbre.core.common.DefaultAppDispatchers
import dev.lscythe.app.timbre.core.designsystem.glyph.DEFAULT_HALFTONE_GRID_SIZE
import dev.lscythe.app.timbre.core.designsystem.glyph.GlyphPattern
import dev.lscythe.app.timbre.core.designsystem.glyph.HalftoneGlyphConverter
import dev.lscythe.app.timbre.core.designsystem.glyph.NameGlyphGenerator
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okio.Buffer
import okio.use

private const val GLYPH_SAMPLE_SIZE_PX = 48
private const val DEFAULT_CACHE_MAX_ENTRIES = 512
private const val GLYPH_DISK_CACHE_KEY_PREFIX = "timbre-glyph-v1"
private val LocalArtworkPrefixes = listOf("content:", "file:", "/")

internal class RgbaPixelGrid(
    val pixels: IntArray,
    val width: Int,
    val height: Int,
)

internal data class CoverGlyphKey(
    val artworkUri: String,
    val gridSize: Int,
)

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

internal class CoverGlyphLoadCoordinator(
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob()),
) {
    private val mutex = Mutex()
    private val inFlight = mutableMapOf<CoverGlyphKey, Deferred<GlyphPattern?>>()

    suspend fun loadOrJoin(
        key: CoverGlyphKey,
        loader: suspend () -> GlyphPattern?,
    ): GlyphPattern? {
        val deferred = mutex.withLock {
            inFlight[key]
                ?: scope
                    .async {
                        try {
                            loader()
                        } finally {
                            withContext(NonCancellable) { mutex.withLock { inFlight.remove(key) } }
                        }
                    }
                    .also { created -> inFlight[key] = created }
        }
        return deferred.await()
    }
}

private val DefaultCoverGlyphCache = CoverGlyphCache()
private val DefaultCoverGlyphCoordinator = CoverGlyphLoadCoordinator()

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
    val resolvedStateKey = if (keepPreviousWhileLoading) null else cacheKey
    var resolvedPattern by
        remember(resolvedStateKey) { mutableStateOf(cachedPattern ?: fallbackPattern) }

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
        loadOrFetchGlyph(
            platformContext = platformContext,
            cacheKey = cacheKey,
            computationDispatcher = computationDispatcher,
            ioDispatcher = DefaultAppDispatchers.io,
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
        loadOrFetchGlyph(
            platformContext = platformContext,
            cacheKey = cacheKey,
            computationDispatcher = computationDispatcher,
            ioDispatcher = DefaultAppDispatchers.io,
        )
    if (loaded != null && loaded.dots.isNotEmpty()) {
        DefaultCoverGlyphCache.put(cacheKey, loaded)
        return loaded
    }
    return fallbackPattern
}

private suspend fun loadOrFetchGlyph(
    platformContext: PlatformContext,
    cacheKey: CoverGlyphKey,
    computationDispatcher: CoroutineDispatcher,
    ioDispatcher: CoroutineDispatcher,
): GlyphPattern? {
    val diskCache =
        SingletonImageLoader.get(platformContext).diskCache.takeIf {
            isGlyphDiskCacheable(cacheKey.artworkUri)
        }
    return DefaultCoverGlyphCoordinator.loadOrJoin(cacheKey) {
        val fromDisk = withContext(ioDispatcher) { readGlyphFromDiskCache(diskCache, cacheKey) }
        if (fromDisk != null && fromDisk.dots.isNotEmpty()) {
            return@loadOrJoin fromDisk
        }
        val computed =
            loadCoverGlyph(
                platformContext = platformContext,
                artworkUri = cacheKey.artworkUri,
                gridSize = cacheKey.gridSize,
                computationDispatcher = computationDispatcher,
            )
        if (computed != null && computed.dots.isNotEmpty()) {
            withContext(ioDispatcher) { writeGlyphToDiskCache(diskCache, cacheKey, computed) }
        }
        computed
    }
}

internal fun isGlyphDiskCacheable(artworkUri: String): Boolean =
    LocalArtworkPrefixes.none { prefix ->
        artworkUri.startsWith(prefix, ignoreCase = true)
    }

private fun glyphDiskCacheKey(cacheKey: CoverGlyphKey): String =
    "$GLYPH_DISK_CACHE_KEY_PREFIX:${cacheKey.gridSize}:${cacheKey.artworkUri}"

private fun readGlyphFromDiskCache(
    diskCache: DiskCache?,
    cacheKey: CoverGlyphKey,
): GlyphPattern? {
    val cache = diskCache ?: return null
    return try {
        val bytes =
            cache.openSnapshot(glyphDiskCacheKey(cacheKey))?.use { snapshot ->
                cache.fileSystem.read(snapshot.data) { readByteArray() }
            } ?: return null
        CoverGlyphCodec.decode(bytes)
    } catch (_: Exception) {
        null
    }
}

private fun writeGlyphToDiskCache(
    diskCache: DiskCache?,
    cacheKey: CoverGlyphKey,
    pattern: GlyphPattern,
) {
    val cache = diskCache ?: return
    var editor: DiskCache.Editor? = null
    try {
        editor = cache.openEditor(glyphDiskCacheKey(cacheKey)) ?: return
        val encoded = CoverGlyphCodec.encode(pattern)
        Buffer().write(encoded).use { buffer ->
            cache.fileSystem.write(editor.data) { writeAll(buffer) }
        }
        editor.commit()
    } catch (_: Exception) {
        try {
            editor?.abort()
        } catch (_: Exception) {
            return
        }
    }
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
