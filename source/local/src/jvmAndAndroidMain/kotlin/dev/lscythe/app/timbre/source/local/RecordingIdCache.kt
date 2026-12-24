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

package dev.lscythe.app.timbre.source.local

import arrow.core.Either
import java.io.File
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
internal data class RecordingIds(val recordingMbid: String? = null, val isrc: String? = null)

@Serializable internal data class FileRevision(val sizeBytes: Long, val modifiedAt: Long)

internal class RecordingIdCache(private val file: File) {
    private val previous: Map<String, CachedRecordingIds> =
        Either.catch { Json.decodeFromString<Map<String, CachedRecordingIds>>(file.readText()) }
            .getOrNull()
            .orEmpty()

    private val current = HashMap<String, CachedRecordingIds>()

    fun idsOf(uri: String, revision: FileRevision?, read: () -> RecordingIds?): RecordingIds? {
        val known =
            previous[uri]?.takeIf { cached ->
                val hasNoIds = cached.ids == RecordingIds()
                val isOutdated = hasNoIds && cached.readerVersion != READER_VERSION
                cached.revision == revision && !isOutdated
            }
        val ids = known?.ids ?: read()
        if (revision != null && ids != null) {
            current[uri] = CachedRecordingIds(revision, ids, READER_VERSION)
        }
        return ids
    }

    fun save() {
        if (current == previous) return
        val _ = Either.catch {
            file.parentFile?.mkdirs()
            file.writeText(Json.encodeToString<Map<String, CachedRecordingIds>>(current))
        }
    }
}

private const val READER_VERSION = 2

@Serializable
private data class CachedRecordingIds(
    val revision: FileRevision,
    val ids: RecordingIds,
    val readerVersion: Int = 1,
)
