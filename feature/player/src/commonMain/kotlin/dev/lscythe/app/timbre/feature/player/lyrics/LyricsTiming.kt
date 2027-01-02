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

package dev.lscythe.app.timbre.feature.player.lyrics

import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.lyrics_timing_earlier
import dev.lscythe.app.timbre.core.i18n.lyrics_timing_later
import dev.lscythe.app.timbre.core.i18n.lyrics_timing_on_time
import dev.lscythe.app.timbre.core.model.LyricsLine
import dev.lscythe.app.timbre.core.model.LyricsWord
import kotlin.math.abs

private const val OFFSET_STEP_MS = 100L
private const val MAX_OFFSET_MS = 10_000L
private const val TENTHS_PER_SECOND = 10
private const val SHORTEST_INTRO_MS = 5_000L
private const val SHORTEST_MARKED_BREAK_MS = 3_000L
private const val SHORTEST_SILENCE_MS = 7_000L

internal fun lyricsTimeMs(positionMs: Long, offsetMs: Long): Long = positionMs - offsetMs

internal fun seekPositionMs(line: LyricsLine, offsetMs: Long): Long =
    ((line.startMs ?: 0L) + offsetMs).coerceAtLeast(0L)

internal fun activeLineIndex(lines: List<LyricsLine>, timeMs: Long): Int {
    var low = 0
    var high = lines.lastIndex
    var found = -1
    while (low <= high) {
        val middle = (low + high) / 2
        if (lines[middle].startMs ?: 0L <= timeMs) {
            found = middle
            low = middle + 1
        } else {
            high = middle - 1
        }
    }
    while (found >= 0 && lines[found].isBackground) found--
    return found
}

internal fun isLineLit(
    lines: List<LyricsLine>,
    index: Int,
    activeIndex: Int,
    timeMs: Long,
): Boolean {
    val line = lines[index]
    if (!line.isBackground) return index == activeIndex
    val start = line.startMs ?: return false
    val end = line.endMs ?: return index > activeIndex && timeMs >= start
    return timeMs in start until end
}

internal fun sungWords(words: List<LyricsWord>, timeMs: Long): Float {
    val current = words.indexOfFirst { word -> timeMs < word.endMs }
    if (current < 0) return words.size.toFloat()
    val word = words[current]
    if (timeMs <= word.startMs) return current.toFloat()
    return current + (timeMs - word.startMs).toFloat() / (word.endMs - word.startMs)
}

internal fun LyricsLine.displayText(): String = text.ifBlank {
    words.joinToString(" ") { word -> word.text.trim() }
}

internal fun wordRanges(text: String, words: List<LyricsWord>): List<IntRange> {
    var cursor = 0
    return words.map { word ->
        val token = word.text.trim()
        val start = if (token.isEmpty()) -1 else text.indexOf(token, cursor)
        if (start < 0) {
            IntRange.EMPTY
        } else {
            cursor = start + token.length
            start until cursor
        }
    }
}

internal fun sungCharacters(ranges: List<IntRange>, sung: Float): Float {
    val current = ranges.getOrNull(sung.toInt()) ?: IntRange.EMPTY
    val progress = sung - sung.toInt()
    if (progress > 0f && !current.isEmpty()) {
        return current.first + progress * (current.last + 1 - current.first)
    }
    val lastSung = ranges.take(sung.toInt()).lastOrNull { range -> !range.isEmpty() }
    return if (lastSung == null) 0f else lastSung.last + 1f
}

internal val LyricsLine.isBreak: Boolean
    get() = displayText().isBlank()

internal fun withBreaks(sortedLines: List<LyricsLine>): List<LyricsLine> {
    val (blanks, sung) = sortedLines.partition { line -> line.isBreak }
    var previousStartMs = 0L
    var quietFromMs = 0L
    return buildList {
        sung.forEachIndexed { index, line ->
            val startMs = line.startMs ?: 0L
            val blankStartMs = blanks.firstNotNullOfOrNull { blank ->
                blank.startMs?.takeIf { it in previousStartMs until startMs }
            }
            val isMarked = index > 0 && blankStartMs != null
            val breakStartMs = if (isMarked) blankStartMs else quietFromMs
            val shortestMs =
                when {
                    index == 0 -> SHORTEST_INTRO_MS
                    isMarked -> SHORTEST_MARKED_BREAK_MS
                    else -> SHORTEST_SILENCE_MS
                }
            if (startMs - breakStartMs >= shortestMs) {
                add(LyricsLine(text = "", startMs = breakStartMs, endMs = startMs))
            }
            add(line)
            previousStartMs = startMs
            quietFromMs = maxOf(quietFromMs, line.endMs ?: Long.MAX_VALUE)
        }
    }
}

internal fun offsetLabel(offsetMs: Long): UiText {
    if (offsetMs == 0L) return UiText.Resource(I18nRes.string.lyrics_timing_on_time)
    val tenths = abs(offsetMs) / OFFSET_STEP_MS
    val seconds = "${tenths / TENTHS_PER_SECOND}.${tenths % TENTHS_PER_SECOND}"
    return UiText.Resource(
        if (offsetMs > 0) {
            I18nRes.string.lyrics_timing_later
        } else {
            I18nRes.string.lyrics_timing_earlier
        },
        seconds,
    )
}

internal fun stepOffset(offsetMs: Long, direction: Int): Long =
    (offsetMs + direction * OFFSET_STEP_MS).coerceIn(-MAX_OFFSET_MS, MAX_OFFSET_MS)
