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

import androidx.compose.ui.graphics.ImageBitmap

internal const val DEFAULT_GLYPH_BITMAP_CACHE_BYTES: Int = 16 * 1024 * 1024
internal const val MAX_CACHED_GLYPH_SIDE_PX: Int = 1024
internal const val BYTES_PER_ARGB_PIXEL: Int = 4

internal data class GlyphBitmapKey(
    val pattern: GlyphPattern,
    val dotColorValue: ULong,
    val accentColorValue: ULong,
    val containerColorValue: ULong,
    val widthPx: Int,
    val heightPx: Int,
)

internal class GlyphBitmapCache<V>(
    private val maxBytes: Int = DEFAULT_GLYPH_BITMAP_CACHE_BYTES,
    private val sizeOf: (V) -> Int,
) {
    private val entries = LinkedHashMap<GlyphBitmapKey, V>()

    var currentBytes: Int = 0
        private set

    fun get(key: GlyphBitmapKey): V? {
        val existing = entries.remove(key) ?: return null
        entries[key] = existing
        return existing
    }

    fun put(key: GlyphBitmapKey, value: V) {
        val entryBytes = sizeOf(value)
        if (maxBytes <= 0 || entryBytes <= 0 || entryBytes > maxBytes) return
        entries.remove(key)?.let { previous -> currentBytes -= sizeOf(previous) }
        entries[key] = value
        currentBytes += entryBytes
        evictOverflow()
    }

    private fun evictOverflow() {
        val iterator = entries.entries.iterator()
        while (currentBytes > maxBytes && iterator.hasNext()) {
            val oldest = iterator.next()
            iterator.remove()
            currentBytes -= sizeOf(oldest.value)
        }
    }

    fun clear() {
        entries.clear()
        currentBytes = 0
    }
}

internal val DefaultGlyphBitmapCache: GlyphBitmapCache<ImageBitmap> =
    GlyphBitmapCache(
        sizeOf = { bitmap -> bitmap.width * bitmap.height * BYTES_PER_ARGB_PIXEL },
    )
