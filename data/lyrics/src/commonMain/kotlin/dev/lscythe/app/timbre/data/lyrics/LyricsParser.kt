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
import kotlin.math.roundToLong

private const val BYTE_ORDER_MARK = "\uFEFF"
private const val MILLIS_PER_SECOND = 1_000
private const val SECONDS_PER_STEP = 60
private const val MAX_CLOCK_PARTS = 3

private val TimedTag = Regex("""^\s*\[\d{1,3}:\d{2}""", RegexOption.MULTILINE)
private val ClockPart = Regex("""\d{1,9}(\.\d{1,9})?""")

enum class LyricsFormat {
    TTML,
    LRC,
    PLAIN,
    LYRICSFILE,
}

internal fun detectLyricsFormat(text: String): LyricsFormat {
    val content = text.removePrefix(BYTE_ORDER_MARK).trimStart()
    return when {
        content.startsWith("<tt") || content.startsWith("<?xml") -> LyricsFormat.TTML
        TimedTag.containsMatchIn(content) -> LyricsFormat.LRC
        else -> LyricsFormat.PLAIN
    }
}

internal fun parseLyrics(format: LyricsFormat, text: String): List<LyricsLine> {
    val content = text.removePrefix(BYTE_ORDER_MARK)
    return when (format) {
        LyricsFormat.TTML -> parseTtml(content)
        LyricsFormat.LRC -> parseLrc(content)
        LyricsFormat.PLAIN -> parsePlain(content)
        LyricsFormat.LYRICSFILE -> parseLyricsfile(content)
    }
}

internal fun parseClockMs(value: String): Long? {
    val clock = value.trim()
    val isMillis = clock.endsWith("ms")
    val parts = clock.removeSuffix("ms").removeSuffix("s").split(':')
    if (parts.size > MAX_CLOCK_PARTS || !parts.all(ClockPart::matches)) return null
    val total = parts.fold(0.0) { sum, part -> sum * SECONDS_PER_STEP + part.toDouble() }
    return if (isMillis) total.roundToLong() else (total * MILLIS_PER_SECOND).roundToLong()
}

private fun parsePlain(text: String): List<LyricsLine> {
    if (text.isBlank()) return emptyList()
    val rows = text.trim().lines().map(String::trim)
    return rows
        .filterIndexed { index, row -> row.isNotEmpty() || rows[index - 1].isNotEmpty() }
        .map { row -> LyricsLine(row) }
}
