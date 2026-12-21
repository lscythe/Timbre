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

internal data class StorageFolder(val volume: String, val path: String) {
    fun fullDirectory(): String =
        if (volume == PRIMARY_VOLUME) {
            path
        } else {
            listOf("$REMOVABLE_LABEL $volume", path).filter(String::isNotEmpty).joinToString("/")
        }

    fun contains(other: StorageFolder): Boolean =
        volume == other.volume && pathSegments(other.path).startsWith(pathSegments(path))
}

private const val PRIMARY_VOLUME = "external_primary"
private const val PRIMARY_TREE_VOLUME = "primary"
private const val REMOVABLE_LABEL = "SD card"
private const val EXTERNAL_STORAGE_AUTHORITY = "com.android.externalstorage.documents"
private const val CONTENT_SCHEME_PREFIX = "content://"
private const val TREE_SEGMENT = "tree"
private const val EMULATED_SEGMENT = "emulated"
private const val EMULATED_PREFIX_SEGMENTS = 3
private const val VOLUME_PREFIX_SEGMENTS = 2

internal fun storageFolderFromTreeUri(treeUri: String): StorageFolder? {
    if (!treeUri.startsWith(CONTENT_SCHEME_PREFIX)) return null
    val locator = treeUri.removePrefix(CONTENT_SCHEME_PREFIX)
    if (locator.substringBefore('/') != EXTERNAL_STORAGE_AUTHORITY) return null
    val segments = locator.substringAfter('/', "").split('/')
    val treeIndex = segments.indexOf(TREE_SEGMENT)
    if (treeIndex < 0) return null
    val treeId = segments.getOrNull(treeIndex + 1) ?: return null
    val decoded = decodePercent(treeId)
    return storageFolder(decoded.substringBefore(':'), decoded.substringAfter(':', ""))
}

internal fun mediaStoreFolder(volumeName: String?, relativePath: String?): StorageFolder? =
    relativePath?.let { path ->
        storageFolder(volumeName ?: PRIMARY_VOLUME, path)
    }

internal fun storageFolderFromDataPath(dataPath: String): StorageFolder? {
    val segments = dataPath.replace('\\', '/').split('/').filter(String::isNotEmpty)
    val directory = segments.dropLast(1)
    return when {
        directory.firstOrNull() == "sdcard" -> storageFolder(PRIMARY_VOLUME, directory.drop(1))
        directory.firstOrNull() != "storage" -> null
        directory.getOrNull(1) == EMULATED_SEGMENT ->
            storageFolder(PRIMARY_VOLUME, directory.drop(EMULATED_PREFIX_SEGMENTS))
        directory.size >= VOLUME_PREFIX_SEGMENTS ->
            storageFolder(directory[1], directory.drop(VOLUME_PREFIX_SEGMENTS))
        else -> null
    }
}

internal fun keepMediaStoreTrack(
    folder: StorageFolder?,
    pickedFolders: List<StorageFolder>,
    restrictToPicked: Boolean,
    matcher: SkippedFolderMatcher,
): Boolean {
    if (folder == null) return !restrictToPicked
    val scanRoot =
        if (restrictToPicked) {
            pickedFolders
                .filter { picked -> picked.contains(folder) }
                .maxByOrNull { picked -> pathSegments(picked.path).size }
                ?.fullDirectory() ?: return false
        } else {
            ""
        }
    return !matcher.isSkipped(folder.fullDirectory(), scanRoot)
}

internal fun stablePlaylistId(
    volumeName: String?,
    relativePath: String?,
    displayName: String?,
    uri: String,
): String {
    val directory = relativePath?.trim('/') ?: return uri
    val name = displayName?.takeIf(String::isNotBlank) ?: return uri
    val path = listOf(directory, name).filter(String::isNotEmpty).joinToString("/")
    return "${volumeName ?: PRIMARY_VOLUME}:$path"
}

private fun storageFolder(volume: String, path: String): StorageFolder =
    storageFolder(volume, path.replace('\\', '/').split('/').filter(String::isNotEmpty))

private fun storageFolder(volume: String, segments: List<String>): StorageFolder =
    StorageFolder(
        volume = if (volume == PRIMARY_TREE_VOLUME) PRIMARY_VOLUME else volume.lowercase(),
        path = segments.joinToString("/"),
    )
