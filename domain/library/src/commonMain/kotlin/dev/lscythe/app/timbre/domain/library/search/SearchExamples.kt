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

import dev.lscythe.app.timbre.core.model.Track

private const val UNKNOWN_ARTIST = "Unknown Artist"
private const val LIKED = "liked"

data class SearchExamples(val filters: List<String> = emptyList(), val mix: String? = null)

internal fun searchExamplesFrom(tracks: List<Track>): SearchExamples {
    val artist = tracks.mostCommon { track -> track.artistDisplayName.takeIf(::isSearchableArtist) }
    val filters =
        listOfNotNull(
            artist?.let(::artistQuery),
            tracks.mostCommon(::yearQuery),
            tracks.mostCommon(::formatQuery),
            LIKED.takeIf { tracks.any(Track::isFavorite) },
        )
    return SearchExamples(filters = filters, mix = artist?.let { tracks.mixFor(it) })
}

private fun List<Track>.mixFor(artist: String): String? =
    asSequence()
        .filter { track -> track.artistDisplayName == artist }
        .map { track -> listOfNotNull(artistQuery(artist), yearQuery(track), formatQuery(track)) }
        .maxByOrNull(List<String>::size)
        ?.takeIf { parts -> parts.size > 1 }
        ?.joinToString(" ")

private fun isSearchableArtist(name: String): Boolean =
    name.isNotBlank() && '"' !in name && !name.equals(UNKNOWN_ARTIST, ignoreCase = true)

private fun artistQuery(name: String): String =
    if (name.any(Char::isWhitespace)) "artist:\"$name\"" else "artist:$name"

private fun yearQuery(track: Track): String? =
    track.releaseYear?.takeIf { year -> year > 0 }?.let { year -> "year:$year" }

private fun formatQuery(track: Track): String? = AudioFormatKeywords.firstOrNull { format ->
    track.sources.any { source -> matchesFormat(source, format) }
}

private fun <T : Any> List<Track>.mostCommon(valueOf: (Track) -> T?): T? =
    mapNotNull(valueOf).groupingBy { it }.eachCount().maxByOrNull { (_, count) -> count }?.key
