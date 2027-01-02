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
import dev.lscythe.app.timbre.core.model.AlbumId
import dev.lscythe.app.timbre.core.model.Artist
import dev.lscythe.app.timbre.core.model.ArtistId
import dev.lscythe.app.timbre.core.model.Playlist
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.model.Track

object LibrarySearchEngine {
    fun search(
        rawQuery: String,
        tracks: List<Track>,
        albums: List<Album>,
        artists: List<Artist>,
        playlists: List<Playlist>,
        sourceNames: Map<SourceId, String> = emptyMap(),
    ): SearchResults {
        val parsed = SearchQueryParser.parse(rawQuery)
        if (parsed.freeTerms.isEmpty() && !parsed.hasActiveFilters) {
            return SearchResults(
                parsedQuery = parsed,
                topResult = null,
                tracks = emptyList(),
                artists = emptyList(),
                albums = emptyList(),
                playlists = emptyList(),
            )
        }
        val matchingTracks =
            tracks
                .filter { track -> matchesTrack(track, parsed, sourceNames) }
                .sortedWith(
                    compareByDescending<Track> { scoreTrack(it, parsed) }
                        .thenByDescending(Track::isFavorite)
                        .thenBy { it.title.lowercase() },
                )
        val songCountsByArtist = countSongsByArtist(tracks)
        val trackCountsByAlbum = countTracksByAlbum(tracks)
        val matchingArtists = findMatchingArtists(artists, songCountsByArtist, parsed)
        val matchingAlbums = findMatchingAlbums(albums, trackCountsByAlbum, matchingTracks, parsed)
        val matchingPlaylists = findMatchingPlaylists(playlists, matchingTracks, parsed)
        val topResult =
            resolveTopResult(
                parsed = parsed,
                tracks = matchingTracks,
                artists = matchingArtists,
                albums = matchingAlbums,
                playlists = matchingPlaylists,
            )
        return SearchResults(
            parsedQuery = parsed,
            topResult = topResult,
            tracks = matchingTracks,
            artists = matchingArtists,
            albums = matchingAlbums,
            playlists = matchingPlaylists,
        )
    }

    fun examplesFrom(tracks: List<Track>): SearchExamples = searchExamplesFrom(tracks)

    fun suggest(
        rawQuery: String,
        recentQueries: List<String>,
        tracks: List<Track>,
        albums: List<Album>,
        artists: List<Artist>,
    ): SearchSuggestions {
        val trimmed = rawQuery.trim()
        if (trimmed.isEmpty()) {
            return SearchSuggestions(queryCompletions = emptyList(), instantMatches = emptyList())
        }
        val lower = trimmed.lowercase()
        val completions = collectCompletions(lower, recentQueries, tracks, albums, artists)
        val songCounts = countSongsByArtist(tracks)
        val instantMatches = collectInstantMatches(lower, tracks, albums, artists, songCounts)
        return SearchSuggestions(queryCompletions = completions, instantMatches = instantMatches)
    }

    fun findDidYouMean(
        rawQuery: String,
        tracks: List<Track>,
        albums: List<Album>,
        artists: List<Artist>,
    ): DidYouMeanCandidate? {
        val parsed = SearchQueryParser.parse(rawQuery)
        val candidateQuery =
            parsed.freeTerms.joinToString(" ").ifBlank { parsed.artistFilter ?: parsed.albumFilter }
                ?: return null
        val normalizedQuery = candidateQuery.trim().lowercase()
        if (normalizedQuery.length < 2) return null
        return findBestDidYouMean(normalizedQuery, tracks, albums, artists)
    }

    fun findMatchRanges(text: String, terms: List<String>): List<IntRange> {
        if (text.isEmpty() || terms.isEmpty()) return emptyList()
        val lowerText = text.lowercase()
        val rawRanges = mutableListOf<IntRange>()
        for (term in terms) {
            val needle = term.trim().lowercase()
            if (needle.isEmpty()) continue
            var start = 0
            while (start <= lowerText.length - needle.length) {
                val found = lowerText.indexOf(needle, startIndex = start)
                if (found < 0) break
                rawRanges.add(found until found + needle.length)
                start = found + needle.length
            }
        }
        if (rawRanges.isEmpty()) return emptyList()
        return mergeOverlappingRanges(rawRanges)
    }
}

private fun findMatchingArtists(
    artists: List<Artist>,
    songCountsByArtist: Map<ArtistId, Int>,
    parsed: ParsedSearchQuery,
): List<SearchArtistMatch> {
    val hasTrackOnlyFilter =
        parsed.yearRange != null ||
            parsed.formatFilter != null ||
            parsed.isLikedOnly ||
            parsed.moodFilter != null ||
            parsed.albumFilter != null ||
            parsed.sourceFilter != null
    if (hasTrackOnlyFilter) return emptyList()
    return artists
        .asSequence()
        .filter { artist ->
            val lowerName = artist.name.lowercase()
            val isFilterOk =
                parsed.artistFilter == null || lowerName.contains(parsed.artistFilter.lowercase())
            val isTermsOk = parsed.freeTerms.all { term -> lowerName.contains(term.lowercase()) }
            isFilterOk && isTermsOk
        }
        .map { artist ->
            SearchArtistMatch(artist = artist, songCount = songCountsByArtist[artist.id] ?: 0)
        }
        .sortedWith(
            compareByDescending<SearchArtistMatch> { scoreText(it.artist.name, parsed) }
                .thenByDescending(SearchArtistMatch::songCount)
                .thenBy { it.artist.name.lowercase() },
        )
        .toList()
}

private fun findMatchingAlbums(
    albums: List<Album>,
    trackCountsByAlbum: Map<AlbumId, Int>,
    matchingTracks: List<Track>,
    parsed: ParsedSearchQuery,
): List<SearchAlbumMatch> {
    val hasTrackLevelFilter =
        parsed.formatFilter != null ||
            parsed.isLikedOnly ||
            parsed.moodFilter != null ||
            parsed.sourceFilter != null
    val albumIdsFromTracks = matchingTracks.mapNotNullTo(mutableSetOf(), Track::albumId)
    return albums
        .asSequence()
        .filter { album ->
            val isInMatchingTracks = album.id in albumIdsFromTracks
            if (hasTrackLevelFilter) {
                isInMatchingTracks
            } else {
                matchesAlbumMetadata(album, parsed) || isInMatchingTracks
            }
        }
        .map { album ->
            SearchAlbumMatch(album = album, trackCount = trackCountsByAlbum[album.id] ?: 0)
        }
        .sortedWith(
            compareByDescending<SearchAlbumMatch> { scoreText(it.album.title, parsed) }
                .thenByDescending { it.album.releaseYear ?: Int.MIN_VALUE }
                .thenBy { it.album.title.lowercase() },
        )
        .toList()
}

private fun matchesAlbumMetadata(album: Album, parsed: ParsedSearchQuery): Boolean {
    if (parsed.yearRange != null && album.releaseYear !in parsed.yearRange) return false
    val title = album.title.lowercase()
    val artist = album.artistName.lowercase()
    if (parsed.artistFilter != null && !artist.contains(parsed.artistFilter.lowercase())) {
        return false
    }
    if (parsed.albumFilter != null && !title.contains(parsed.albumFilter.lowercase())) {
        return false
    }
    return parsed.freeTerms.all { term ->
        val needle = term.lowercase()
        title.contains(needle) || artist.contains(needle)
    }
}

private fun findMatchingPlaylists(
    playlists: List<Playlist>,
    matchingTracks: List<Track>,
    parsed: ParsedSearchQuery,
): List<Playlist> {
    val matchingTrackIds = matchingTracks.mapTo(mutableSetOf(), Track::id)
    val hasIncompatibleFilter = parsed.yearRange != null || parsed.formatFilter != null
    return playlists
        .filter { playlist ->
            val hasMatchingTrack = playlist.trackIds.any { id -> id in matchingTrackIds }
            if (hasIncompatibleFilter || parsed.isLikedOnly || parsed.moodFilter != null) {
                hasMatchingTrack
            } else {
                matchesPlaylistText(playlist, parsed) || hasMatchingTrack
            }
        }
        .sortedWith(
            compareByDescending<Playlist> { scoreText(it.name, parsed) }
                .thenBy { it.name.lowercase() },
        )
}

private fun matchesPlaylistText(playlist: Playlist, parsed: ParsedSearchQuery): Boolean {
    if (parsed.artistFilter != null || parsed.albumFilter != null || parsed.sourceFilter != null) {
        return false
    }
    if (parsed.freeTerms.isEmpty()) return false
    val haystack =
        listOfNotNull(
                playlist.name,
                playlist.description,
                playlist.primaryGenre,
                playlist.subgenre,
            )
            .joinToString(" ")
            .lowercase()
    return parsed.freeTerms.all { term -> haystack.contains(term.lowercase()) }
}
