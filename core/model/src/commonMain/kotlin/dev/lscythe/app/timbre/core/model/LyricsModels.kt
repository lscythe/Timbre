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

package dev.lscythe.app.timbre.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class LyricsSource(val isOnline: Boolean) {
    OWN(isOnline = false),
    UNISON(isOnline = true),
    LRCLIB(isOnline = true),
    BETTER_LYRICS(isOnline = true),
}

@Serializable
data class LyricsSettings(
    val isOnlineLookupEnabled: Boolean? = null,
    val sourceOrder: List<LyricsSource> = LyricsSource.entries,
    val disabledSources: Set<LyricsSource> = setOf(LyricsSource.BETTER_LYRICS),
) {
    fun orderedSources(available: Set<LyricsSource>): List<LyricsSource> =
        (sourceOrder + LyricsSource.entries).distinct().filter(available::contains)

    fun isUsable(source: LyricsSource): Boolean =
        source !in disabledSources && (!source.isOnline || isOnlineLookupEnabled == true)
}

enum class LyricsSync {
    WORD,
    LINE,
    NONE,
}

data class LyricsWord(val text: String, val startMs: Long, val endMs: Long)

data class LyricsLine(
    val text: String,
    val startMs: Long? = null,
    val endMs: Long? = null,
    val words: List<LyricsWord> = emptyList(),
    val isBackground: Boolean = false,
)

data class LyricsCredit(
    val pageUrl: String? = null,
    val submitterName: String? = null,
    val submitterUrl: String? = null,
)

data class Lyrics(
    val source: LyricsSource,
    val lines: List<LyricsLine>,
    val credit: LyricsCredit = LyricsCredit(),
) {
    val sync: LyricsSync =
        when {
            lines.any { line -> line.words.isNotEmpty() } -> LyricsSync.WORD
            lines.any { line -> line.startMs != null } -> LyricsSync.LINE
            else -> LyricsSync.NONE
        }
}
