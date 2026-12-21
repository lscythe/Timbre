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

import android.content.ContentUris
import android.content.Context
import android.database.Cursor
import android.os.Build
import android.provider.MediaStore
import dev.lscythe.app.timbre.extension.api.SourcePlaylist

internal data class MediaStoreTrackRef(
    val providerTrackId: String,
    val displayName: String?,
    val relativePath: String?,
)

internal object AndroidLocalPlaylistScanner {
    private const val PLAYLIST_SELECTION =
        "${MediaStore.Files.FileColumns.DISPLAY_NAME} LIKE '%.m3u' OR " +
            "${MediaStore.Files.FileColumns.DISPLAY_NAME} LIKE '%.m3u8'"

    fun scanPlaylists(
        context: Context,
        trackRefs: List<MediaStoreTrackRef>,
    ): List<SourcePlaylist> {
        if (trackRefs.isEmpty()) {
            return emptyList()
        }
        val lookup = buildTrackLookup(trackRefs)
        val filesUri = MediaStore.Files.getContentUri("external")
        return runCatching {
                val results = mutableListOf<SourcePlaylist>()
                context.contentResolver
                    .query(filesUri, buildPlaylistProjection(), PLAYLIST_SELECTION, null, null)
                    ?.use { cursor ->
                        val columns = PlaylistColumns.from(cursor)
                        while (cursor.moveToNext()) {
                            readPlaylistFromCursor(context, cursor, columns, lookup)
                                ?.let(results::add)
                        }
                    }
                results
            }
            .getOrDefault(emptyList())
    }

    private fun buildTrackLookup(trackRefs: List<MediaStoreTrackRef>): TrackLookup {
        val byRelativePath =
            trackRefs
                .mapNotNull { ref ->
                    ref.normalizedRelativePath()?.let { path -> path to ref.providerTrackId }
                }
                .toMap()
        val byFileName =
            trackRefs
                .mapNotNull { ref ->
                    val name =
                        ref.displayName?.trim()?.lowercase()?.takeIf(String::isNotEmpty)
                            ?: return@mapNotNull null
                    name to ref.providerTrackId
                }
                .groupBy({ it.first }, { it.second })
        return TrackLookup(byRelativePath = byRelativePath, byFileName = byFileName)
    }

    private fun buildPlaylistProjection(): Array<String> =
        buildList {
                add(MediaStore.Files.FileColumns._ID)
                add(MediaStore.Files.FileColumns.DISPLAY_NAME)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    add(MediaStore.Files.FileColumns.RELATIVE_PATH)
                    add(MediaStore.Files.FileColumns.VOLUME_NAME)
                }
            }
            .toTypedArray()

    private fun readPlaylistFromCursor(
        context: Context,
        cursor: Cursor,
        columns: PlaylistColumns,
        lookup: TrackLookup,
    ): SourcePlaylist? {
        val id = cursor.getLong(columns.id)
        val displayName = cursor.readOptionalString(columns.displayName) ?: return null
        val parentDir = cursor.readOptionalString(columns.relativePath)
        val uri = ContentUris.withAppendedId(MediaStore.Files.getContentUri("external"), id)
        val content =
            runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { reader ->
                        reader.readText()
                    }
                }
                .getOrNull() ?: return null
        val parsed =
            M3uPlaylistParser.parse(
                content = content,
                fallbackName = displayName.substringBeforeLast('.'),
                parentDir = parentDir,
            )
        val matchedTrackIds = parsed.entries.mapNotNull { entry -> lookup.resolve(entry) }
        if (matchedTrackIds.isEmpty()) {
            return null
        }
        return SourcePlaylist(
            providerPlaylistId =
                stablePlaylistId(
                    volumeName = cursor.readOptionalString(columns.volumeName)?.lowercase(),
                    relativePath = parentDir,
                    displayName = displayName,
                    uri = uri.toString(),
                ),
            name = parsed.name,
            trackProviderIds = matchedTrackIds,
        )
    }

    private fun MediaStoreTrackRef.normalizedRelativePath(): String? {
        val name = displayName?.trim()?.takeIf(String::isNotEmpty) ?: return null
        val dir = relativePath?.replace('\\', '/')?.trim('/')?.takeIf(String::isNotEmpty)
        return (if (dir != null) "$dir/$name" else name).lowercase()
    }

    private fun Cursor.readOptionalString(columnIndex: Int): String? =
        if (columnIndex >= 0 && !isNull(columnIndex)) getString(columnIndex) else null

    private data class TrackLookup(
        val byRelativePath: Map<String, String>,
        val byFileName: Map<String, List<String>>,
    ) {
        fun resolve(entry: String): String? {
            val normalized = entry.replace('\\', '/').trimStart('/').lowercase()
            return byRelativePath[normalized]
                ?: byRelativePath.entries
                    .firstOrNull { (key, _) ->
                        normalized.endsWith("/$key") || key.endsWith("/$normalized")
                    }
                    ?.value
                ?: byFileName[normalized.substringAfterLast('/')]?.firstOrNull()
        }
    }

    private data class PlaylistColumns(
        val id: Int,
        val displayName: Int,
        val relativePath: Int,
        val volumeName: Int,
    ) {
        companion object {
            fun from(cursor: Cursor): PlaylistColumns =
                PlaylistColumns(
                    id = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns._ID),
                    displayName =
                        cursor.getColumnIndex(MediaStore.Files.FileColumns.DISPLAY_NAME),
                    relativePath =
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            cursor.getColumnIndex(MediaStore.Files.FileColumns.RELATIVE_PATH)
                        } else {
                            -1
                        },
                    volumeName =
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            cursor.getColumnIndex(MediaStore.Files.FileColumns.VOLUME_NAME)
                        } else {
                            -1
                        },
                )
        }
    }
}
