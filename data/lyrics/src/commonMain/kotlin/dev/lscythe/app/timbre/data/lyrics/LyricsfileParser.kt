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

package dev.lscythe.app.timbre.data.lyrics

import dev.lscythe.app.timbre.core.model.LyricsLine

private val Field = Regex("""^(- |  |  - |    )(text|start_ms|end_ms): (.*)$""")
private val WordsHeader = Regex("""^  words:( \[])?$""")
private val EscapedCharacter = Regex("""\\(.)""")

private class FileEntry {
    var text = ""
    var startMs: Long? = null
    var endMs: Long? = null
    val words = mutableListOf<FileEntry>()

    fun addWord(): FileEntry = FileEntry().also(words::add)
}

internal fun parseLyricsfile(text: String): List<LyricsLine> {
    val rows = text.lines().map(String::trimEnd)
    val start = rows.indexOf("lines:")
    if (start < 0) return emptyList()
    val section =
        rows
            .asSequence()
            .drop(start + 1)
            .takeWhile { row -> row.isEmpty() || row.startsWith(' ') || row.startsWith('-') }
            .filter(String::isNotEmpty)
    val entries = mutableListOf<FileEntry>()
    val isUnderstood = section.all { row -> WordsHeader.matches(row) || entries.read(row) }
    val isTimed = entries.all { line ->
        line.startMs != null && line.words.all { it.startMs != null }
    }
    return if (isUnderstood && isTimed) entries.toLines() else emptyList()
}

private fun MutableList<FileEntry>.read(row: String): Boolean {
    val [indent, key, raw] = Field.matchEntire(row)?.destructured ?: return false
    return entryAt(indent)?.set(key, raw) == true
}

private fun MutableList<FileEntry>.entryAt(indent: String): FileEntry? =
    when (indent) {
        "- " -> FileEntry().also(::add)
        "  - " -> lastOrNull()?.addWord()
        "  " -> lastOrNull()
        else -> lastOrNull()?.words?.lastOrNull()
    }

private fun FileEntry.set(key: String, raw: String): Boolean {
    when (key) {
        "text" -> text = scalar(raw) ?: return false
        "start_ms" -> startMs = raw.toLongOrNull() ?: return false
        else -> endMs = raw.toLongOrNull() ?: return false
    }
    return true
}

private fun List<FileEntry>.toLines(): List<LyricsLine> = mapIndexed { index, line ->
    val endMs = line.endMs ?: getOrNull(index + 1)?.startMs
    val words =
        line.words
            .map { word -> TimedText(word.text, word.startMs ?: 0L, word.endMs) }
            .toWords(endMs)
    LyricsLine(
        text = if (words.isEmpty()) line.text.trim() else words.joinedText(),
        startMs = line.startMs,
        endMs = endMs,
        words = words,
    )
}

private fun scalar(raw: String): String? {
    val quote = raw.firstOrNull()
    val isClosed = raw.length > 1 && raw.last() == quote
    val inner = if (isClosed) raw.substring(1, raw.length - 1) else ""
    return when (quote) {
        '\'' -> inner.replace("''", "'").takeIf { isClosed }
        '"' -> unescape(inner).takeIf { isClosed }
        '|',
        '>' -> null
        else -> raw.trim()
    }
}

private fun unescape(text: String): String =
    EscapedCharacter.replace(text) { match ->
        when (val escaped = match.groupValues[1]) {
            "n" -> "\n"
            "t" -> "\t"
            else -> escaped
        }
    }
