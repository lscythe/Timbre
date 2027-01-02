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

import dev.lscythe.app.timbre.core.model.LyricsWord

internal data class TimedText(val text: String, val startMs: Long, val endMs: Long? = null)

internal fun List<TimedText>.toWords(lineEndMs: Long?): List<LyricsWord> =
    mapIndexed { index, word ->
        var text = word.text
        if (index == 0) text = text.trimStart()
        if (index == lastIndex) text = text.trimEnd()
        LyricsWord(
            text = text,
            startMs = word.startMs,
            endMs = word.endMs ?: getOrNull(index + 1)?.startMs ?: lineEndMs ?: word.startMs,
        )
    }

internal fun List<LyricsWord>.joinedText(): String = joinToString("") { word -> word.text }
