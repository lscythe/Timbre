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

package dev.lscythe.app.timbre.domain.library.search

internal val AudioFormatKeywords: Set<String> =
    setOf("flac", "opus", "mp3", "wav", "aac", "alac", "ogg", "m4a", "dsd", "aiff")

private val LikedKeywords: Set<String> = setOf("liked", "favorite", "favourite")

private const val PREFIX_ARTIST = "artist:"
private const val PREFIX_ALBUM = "album:"
private const val PREFIX_YEAR = "year:"
private const val PREFIX_FORMAT = "format:"
private const val PREFIX_SOURCE = "source:"
private const val PREFIX_MOOD = "mood:"
private const val PREFIX_IS = "is:"

object SearchQueryParser {
    fun parse(rawQuery: String): ParsedSearchQuery {
        val tokens = tokenize(rawQuery)
        val state = MutableQueryAccumulator()
        for (token in tokens) {
            state.consume(token)
        }
        return state.toParsedQuery(rawQuery)
    }

    private fun tokenize(input: String): List<String> {
        val tokens = mutableListOf<String>()
        var index = 0
        while (index < input.length) {
            while (index < input.length && input[index].isWhitespace()) index++
            if (index >= input.length) break
            val (token, nextIndex) = readToken(input, index)
            if (token.isNotEmpty()) {
                tokens.add(token)
            }
            index = nextIndex
        }
        return tokens
    }

    private fun readToken(input: String, startIndex: Int): Pair<String, Int> {
        val token = StringBuilder()
        var index = startIndex
        var isInQuotes = false
        while (index < input.length) {
            val ch = input[index]
            if (ch == '"') {
                isInQuotes = !isInQuotes
            } else if (ch.isWhitespace() && !isInQuotes) {
                break
            } else {
                token.append(ch)
            }
            index++
        }
        return token.toString().trim() to index
    }
}

private class MutableQueryAccumulator {
    val freeTerms = mutableListOf<String>()
    var artistFilter: String? = null
    var albumFilter: String? = null
    var yearRange: IntRange? = null
    var formatFilter: String? = null
    var isLikedOnly: Boolean = false
    var sourceFilter: String? = null
    var moodFilter: SearchMood? = null

    fun consume(token: String) {
        val lower = token.lowercase()
        when {
            lower in LikedKeywords -> isLikedOnly = true
            lower in AudioFormatKeywords -> formatFilter = lower
            lower.startsWith(PREFIX_IS) -> consumeIsToken(token, lower)
            lower.startsWith(PREFIX_ARTIST) -> consumeArtist(token)
            lower.startsWith(PREFIX_ALBUM) -> consumeAlbum(token)
            lower.startsWith(PREFIX_YEAR) -> consumeYear(token)
            lower.startsWith(PREFIX_FORMAT) -> consumeFormat(token)
            lower.startsWith(PREFIX_SOURCE) -> consumeSource(token)
            lower.startsWith(PREFIX_MOOD) -> consumeMood(token)
            else -> freeTerms.add(token)
        }
    }

    fun toParsedQuery(rawQuery: String): ParsedSearchQuery =
        ParsedSearchQuery(
            rawQuery = rawQuery,
            freeTerms = freeTerms.toList(),
            artistFilter = artistFilter,
            albumFilter = albumFilter,
            yearRange = yearRange,
            formatFilter = formatFilter,
            isLikedOnly = isLikedOnly,
            sourceFilter = sourceFilter,
            moodFilter = moodFilter,
        )

    private fun consumeIsToken(token: String, lower: String) {
        val value = lower.removePrefix(PREFIX_IS).trim()
        if (value in LikedKeywords) {
            isLikedOnly = true
        } else {
            freeTerms.add(token)
        }
    }

    private fun consumeArtist(token: String) {
        val value = extractValue(token, PREFIX_ARTIST)
        if (value != null) artistFilter = value else freeTerms.add(token)
    }

    private fun consumeAlbum(token: String) {
        val value = extractValue(token, PREFIX_ALBUM)
        if (value != null) albumFilter = value else freeTerms.add(token)
    }

    private fun consumeYear(token: String) {
        val parsed = extractValue(token, PREFIX_YEAR)?.let(::parseYearRange)
        if (parsed != null) yearRange = parsed else freeTerms.add(token)
    }

    private fun consumeFormat(token: String) {
        val value = extractValue(token, PREFIX_FORMAT)?.lowercase()
        if (value != null) formatFilter = value else freeTerms.add(token)
    }

    private fun consumeSource(token: String) {
        val value = extractValue(token, PREFIX_SOURCE)
        if (value != null) sourceFilter = value else freeTerms.add(token)
    }

    private fun consumeMood(token: String) {
        val value = extractValue(token, PREFIX_MOOD)?.lowercase()
        val mood = value?.let(::parseMood)
        if (mood != null) moodFilter = mood else freeTerms.add(token)
    }

    private fun extractValue(token: String, prefix: String): String? =
        token.substring(prefix.length).trim().takeIf(String::isNotEmpty)
}

private fun parseYearRange(value: String): IntRange? {
    val dashIndex = value.indexOf('-')
    return if (dashIndex > 0) {
        val start = value.substring(0, dashIndex).trim().toIntOrNull()
        val end = value.substring(dashIndex + 1).trim().toIntOrNull()
        if (start != null && end != null && start <= end) start..end else null
    } else {
        value.toIntOrNull()?.let { year -> year..year }
    }
}

private fun parseMood(value: String): SearchMood? {
    val normalized = value.replace('_', '-').replace(' ', '-')
    return SearchMood.entries.firstOrNull { mood -> mood.queryToken == normalized }
}
