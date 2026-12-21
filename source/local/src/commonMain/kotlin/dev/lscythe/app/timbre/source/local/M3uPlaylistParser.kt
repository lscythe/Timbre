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

data class ParsedM3uPlaylist(
    val name: String,
    val entries: List<String>,
)

object M3uPlaylistParser {
    private const val PLAYLIST_DIRECTIVE = "#PLAYLIST:"
    private const val FILE_URI_SCHEME = "file://"
    private const val WINDOWS_DRIVE_PREFIX_LEN = 3

    fun parse(
        content: String,
        fallbackName: String,
        parentDir: String?,
    ): ParsedM3uPlaylist {
        var title = fallbackName.trim()
        val entries = mutableListOf<String>()
        content
            .removePrefix("\uFEFF")
            .lineSequence()
            .map(String::trim)
            .filter(String::isNotEmpty)
            .forEach { line ->
                when {
                    line.startsWith(PLAYLIST_DIRECTIVE, ignoreCase = true) -> {
                        val candidate = line.substring(PLAYLIST_DIRECTIVE.length).trim()
                        if (candidate.isNotEmpty()) {
                            title = candidate
                        }
                    }
                    line.startsWith('#') -> {}
                    else -> {
                        entries += normalizeEntry(line, parentDir)
                    }
                }
            }
        return ParsedM3uPlaylist(name = title, entries = entries)
    }

    private fun normalizeEntry(rawEntry: String, parentDir: String?): String {
        val unescaped =
            if (rawEntry.startsWith(FILE_URI_SCHEME, ignoreCase = true)) {
                decodePercent(rawEntry.substring(FILE_URI_SCHEME.length))
            } else {
                decodePercent(rawEntry)
            }
        val slashed = unescaped.replace('\\', '/')
        if (isAbsoluteEntry(slashed) || parentDir.isNullOrBlank()) {
            return collapseRelativeSegments(slashed)
        }
        val base = parentDir.replace('\\', '/').trimEnd('/')
        return collapseRelativeSegments("$base/$slashed")
    }

    private fun isAbsoluteEntry(path: String): Boolean =
        path.startsWith('/') ||
            path.contains("://") ||
            path.length >= WINDOWS_DRIVE_PREFIX_LEN && path[1] == ':' && path[2] == '/'

    private fun collapseRelativeSegments(path: String): String {
        if (path.contains("://")) {
            return path
        }
        val isAbsolute = path.startsWith('/')
        val parts = ArrayDeque<String>()
        path.split('/').forEach { segment ->
            when {
                segment.isEmpty() || segment == "." -> Unit
                segment == ".." -> if (parts.isNotEmpty()) parts.removeLast()
                else -> parts.addLast(segment)
            }
        }
        val joined = parts.joinToString("/")
        return if (isAbsolute) "/$joined" else joined
    }
}

private const val PERCENT_ESCAPE_LENGTH = 3
private const val HEX_RADIX = 16
private const val HEX_DIGIT_BITS = 4
private const val MAX_ASCII = 127

internal fun decodePercent(input: String): String {
    if (!input.contains('%')) {
        return input
    }
    val decoded = StringBuilder()
    val pendingBytes = ArrayList<Byte>()
    var index = 0
    while (index < input.length) {
        val escapedByte = input.escapedByteAt(index)
        if (escapedByte != null) {
            pendingBytes += escapedByte
            index += PERCENT_ESCAPE_LENGTH
        } else {
            if (pendingBytes.isNotEmpty()) {
                decoded.append(pendingBytes.toByteArray().decodeToString())
                pendingBytes.clear()
            }
            decoded.append(input[index])
            index++
        }
    }
    if (pendingBytes.isNotEmpty()) {
        decoded.append(pendingBytes.toByteArray().decodeToString())
    }
    return decoded.toString()
}

private fun String.escapedByteAt(index: Int): Byte? {
    if (this[index] != '%' || index + PERCENT_ESCAPE_LENGTH > length) {
        return null
    }
    val high = this[index + 1].hexValue() ?: return null
    val low = this[index + 2].hexValue() ?: return null
    return (high shl HEX_DIGIT_BITS or low).toByte()
}

private fun Char.hexValue(): Int? = if (code <= MAX_ASCII) digitToIntOrNull(HEX_RADIX) else null
