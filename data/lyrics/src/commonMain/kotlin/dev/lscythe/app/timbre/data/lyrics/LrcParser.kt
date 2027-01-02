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

private const val CLOCK = """((?:\d{1,3}:)?\d{1,3}:\d{1,2}(?:\.\d{1,3})?)"""

private val LineStamp = Regex("""^\s*\[$CLOCK]""")
private val WordStamp = Regex("<$CLOCK>")
private val OffsetTag =
    Regex("""^\s*\[offset:\s*([+-]?\d{1,9})\s*]""", setOf(RegexOption.IGNORE_CASE))

private data class LrcEntry(val startMs: Long, val text: String, val words: List<TimedText>)

internal fun parseLrc(text: String): List<LyricsLine> {
    val rows = text.lines()
    val offsetMs =
        rows.firstNotNullOfOrNull { row -> OffsetTag.find(row) }?.groupValues?.get(1)?.toLong()
            ?: 0L
    val entries = rows.flatMap(::entriesOf).sortedBy(LrcEntry::startMs)
    fun shifted(timeMs: Long) = (timeMs - offsetMs).coerceAtLeast(0L)
    return entries.mapIndexed { index, entry ->
        val startMs = shifted(entry.startMs)
        val endMs = entries.getOrNull(index + 1)?.let { next -> shifted(next.startMs) }
        val words =
            entry.words
                .filter { word -> word.text.isNotBlank() }
                .map { word ->
                    word.copy(startMs = shifted(word.startMs), endMs = word.endMs?.let(::shifted))
                }
                .toWords(endMs)
        LyricsLine(
            text = if (words.isEmpty()) entry.text else words.joinedText(),
            startMs = startMs,
            endMs = endMs,
            words = words,
        )
    }
}

private fun entriesOf(row: String): List<LrcEntry> {
    var rest = row
    val stamps = mutableListOf<Long>()
    while (true) {
        val match = LineStamp.find(rest) ?: break
        parseClockMs(match.groupValues[1])?.let(stamps::add)
        rest = rest.substring(match.range.last + 1)
    }
    val firstStamp = stamps.firstOrNull() ?: return emptyList()
    val words = wordsOf(rest, firstStamp)
    val plainText = rest.replace(WordStamp, "").trim()
    return stamps.map { stamp ->
        val shift = stamp - firstStamp
        LrcEntry(
            startMs = stamp,
            text = plainText,
            words =
                words.map { word ->
                    word.copy(startMs = word.startMs + shift, endMs = word.endMs?.plus(shift))
                },
        )
    }
}

private fun wordsOf(text: String, lineStartMs: Long): List<TimedText> {
    val tags = WordStamp.findAll(text).toList()
    if (tags.isEmpty()) return emptyList()
    val times = tags.map { tag -> parseClockMs(tag.groupValues[1]) ?: lineStartMs }
    val leading = TimedText(text.substring(0, tags.first().range.first), lineStartMs, times.first())
    val tagged = tags.mapIndexed { index, tag ->
        val end = tags.getOrNull(index + 1)?.range?.first ?: text.length
        TimedText(
            text = text.substring(tag.range.last + 1, end),
            startMs = times[index],
            endMs = times.getOrNull(index + 1),
        )
    }
    return listOf(leading) + tagged
}
