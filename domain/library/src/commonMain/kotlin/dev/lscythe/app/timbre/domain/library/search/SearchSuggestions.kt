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

import dev.lscythe.app.timbre.core.model.Album
import dev.lscythe.app.timbre.core.model.Artist
import dev.lscythe.app.timbre.core.model.ArtistId
import dev.lscythe.app.timbre.core.model.Track
import kotlin.math.max
import kotlin.math.min

private const val MAX_SUGGESTIONS = 4
private const val MAX_INSTANT_MATCHES = 4
private const val DID_YOU_MEAN_MIN_SIMILARITY = 0.48f

internal fun collectCompletions(
    lowerQuery: String,
    recentQueries: List<String>,
    tracks: List<Track>,
    albums: List<Album>,
    artists: List<Artist>,
): List<String> {
    val seen = mutableSetOf<String>()
    val results = mutableListOf<String>()
    fun addIfMatches(candidate: String) {
        if (results.size >= MAX_SUGGESTIONS) return
        val normalized = candidate.trim()
        val key = normalized.lowercase()
        if (normalized.isNotEmpty() && key.contains(lowerQuery) && seen.add(key)) {
            results.add(normalized)
        }
    }
    recentQueries.filter { it.lowercase().startsWith(lowerQuery) }.forEach(::addIfMatches)
    tracks.filter { it.title.lowercase().startsWith(lowerQuery) }.forEach { addIfMatches(it.title) }
    artists.filter { it.name.lowercase().startsWith(lowerQuery) }.forEach { addIfMatches(it.name) }
    albums.filter { it.title.lowercase().startsWith(lowerQuery) }.forEach { addIfMatches(it.title) }
    tracks.forEach { addIfMatches(it.title) }
    artists.forEach { addIfMatches(it.name) }
    albums.forEach { addIfMatches(it.title) }
    return results
}

internal fun collectInstantMatches(
    lowerQuery: String,
    tracks: List<Track>,
    albums: List<Album>,
    artists: List<Artist>,
    songCounts: Map<ArtistId, Int>,
): List<SearchSuggestionMatch> {
    val trackMatches =
        tracks
            .asSequence()
            .filter { track ->
                track.title.lowercase().contains(lowerQuery) ||
                    track.artistDisplayName.lowercase().contains(lowerQuery)
            }
            .sortedByDescending { track -> instantTrackRank(track.title.lowercase(), lowerQuery) }
            .map(SearchSuggestionMatch::TrackMatch)
            .toList()
    val artistMatches =
        artists
            .filter { artist -> artist.name.lowercase().contains(lowerQuery) }
            .map { artist ->
                SearchSuggestionMatch.ArtistMatch(
                    artist = artist,
                    songCount = songCounts[artist.id] ?: 0,
                )
            }
    val albumMatches =
        albums
            .filter { album -> album.title.lowercase().contains(lowerQuery) }
            .map(SearchSuggestionMatch::AlbumMatch)
    return (trackMatches + artistMatches + albumMatches).take(MAX_INSTANT_MATCHES)
}

private fun instantTrackRank(lowerTitle: String, lowerQuery: String): Int =
    when {
        lowerTitle.startsWith(lowerQuery) -> 2
        lowerTitle.contains(lowerQuery) -> 1
        else -> 0
    }

internal fun findBestDidYouMean(
    normalizedQuery: String,
    tracks: List<Track>,
    albums: List<Album>,
    artists: List<Artist>,
): DidYouMeanCandidate? {
    val songCounts = countSongsByArtist(tracks)
    val scoredCandidates = buildList {
        tracks.forEach { track ->
            add(
                similarity(normalizedQuery, track.title.lowercase()) to
                    DidYouMeanCandidate.TrackCandidate(track),
            )
        }
        artists.forEach { artist ->
            add(
                similarity(normalizedQuery, artist.name.lowercase()) to
                    DidYouMeanCandidate.ArtistCandidate(artist, songCounts[artist.id] ?: 0),
            )
        }
        albums.forEach { album ->
            add(
                similarity(normalizedQuery, album.title.lowercase()) to
                    DidYouMeanCandidate.AlbumCandidate(album),
            )
        }
    }
    return scoredCandidates
        .maxByOrNull { (score, _) -> score }
        ?.takeIf { (score, _) -> score > DID_YOU_MEAN_MIN_SIMILARITY }
        ?.second
}

internal fun mergeOverlappingRanges(rawRanges: List<IntRange>): List<IntRange> {
    val sorted = rawRanges.sortedWith(compareBy<IntRange> { it.first }.thenByDescending { it.last })
    val merged = mutableListOf<IntRange>()
    for (range in sorted) {
        val last = merged.lastOrNull()
        if (last == null || range.first > last.last + 1) {
            merged.add(range)
        } else if (range.last > last.last) {
            merged[merged.lastIndex] = last.first..range.last
        }
    }
    return merged
}

private fun similarity(left: String, right: String): Float {
    val maxLen = max(left.length, right.length)
    if (maxLen == 0) return 1f
    val distance = levenshteinDistance(left, right)
    return 1f - distance.toFloat() / maxLen.toFloat()
}

private fun levenshteinDistance(left: String, right: String): Int {
    if (left == right) return 0
    if (left.isEmpty()) return right.length
    if (right.isEmpty()) return left.length
    val previous = IntArray(right.length + 1) { index -> index }
    val current = IntArray(right.length + 1)
    for (i in left.indices) {
        current[0] = i + 1
        for (j in right.indices) {
            val substitutionCost = if (left[i] == right[j]) 0 else 1
            current[j + 1] =
                min(
                    min(current[j] + 1, previous[j + 1] + 1),
                    previous[j] + substitutionCost,
                )
        }
        current.copyInto(previous)
    }
    return previous[right.length]
}
