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

package dev.lscythe.app.timbre.feature.settings.localfiles

private const val CONTENT_SCHEME_PREFIX = "content://"
private const val EXTERNAL_STORAGE_AUTHORITY = "com.android.externalstorage.documents"
private const val TREE_SEGMENT = "tree"
private const val PRIMARY_VOLUME = "primary"
private const val INTERNAL_STORAGE_LABEL = "Internal storage"
private const val REMOVABLE_STORAGE_LABEL = "SD card"
private const val HEX_RADIX = 16
private const val ESCAPE_LENGTH = 3

internal fun folderLabel(storedFolder: String): String {
    if (!storedFolder.startsWith(CONTENT_SCHEME_PREFIX)) return storedFolder
    val locator = storedFolder.removePrefix(CONTENT_SCHEME_PREFIX)
    val authority = locator.substringBefore('/')
    val segments = locator.substringAfter('/', "").split('/').filter(String::isNotEmpty)
    val treeIndex = segments.indexOf(TREE_SEGMENT)
    val treeId = segments.getOrNull(treeIndex + 1)?.takeIf { treeIndex >= 0 }?.let(::percentDecode)
    if (authority == EXTERNAL_STORAGE_AUTHORITY && treeId != null) {
        return externalStorageLabel(treeId)
    }
    return segments.lastOrNull()?.let(::percentDecode) ?: storedFolder
}

private fun externalStorageLabel(treeId: String): String {
    val volume = treeId.substringBefore(':')
    val path = treeId.substringAfter(':', "").trim('/')
    if (volume == PRIMARY_VOLUME) return path.ifEmpty { INTERNAL_STORAGE_LABEL }
    val volumeLabel = "$REMOVABLE_STORAGE_LABEL $volume"
    return if (path.isEmpty()) volumeLabel else "$volumeLabel/$path"
}

private fun percentDecode(text: String): String {
    val decoded = StringBuilder()
    val pendingBytes = ArrayList<Byte>()
    var index = 0
    while (index < text.length) {
        val escapedByte = text.escapedByteAt(index)
        if (escapedByte != null) {
            pendingBytes += escapedByte
            index += ESCAPE_LENGTH
        } else {
            decoded.flushBytes(pendingBytes)
            decoded.append(text[index])
            index++
        }
    }
    decoded.flushBytes(pendingBytes)
    return decoded.toString()
}

private fun String.escapedByteAt(index: Int): Byte? =
    if (this[index] == '%' && index + ESCAPE_LENGTH <= length) {
        substring(index + 1, index + ESCAPE_LENGTH).toIntOrNull(HEX_RADIX)?.toByte()
    } else {
        null
    }

private fun StringBuilder.flushBytes(pendingBytes: MutableList<Byte>) {
    if (pendingBytes.isEmpty()) return
    append(pendingBytes.toByteArray().decodeToString())
    pendingBytes.clear()
}
