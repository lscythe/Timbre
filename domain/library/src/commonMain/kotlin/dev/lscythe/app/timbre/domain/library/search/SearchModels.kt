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
import dev.lscythe.app.timbre.core.model.Playlist
import dev.lscythe.app.timbre.core.model.Track

enum class SearchMood(val queryToken: String) {
    LATE_NIGHT("late-night"),
    SUNNY("sunny"),
    FOCUS("focus"),
    LOUD("loud"),
}

enum class SearchCategory {
    ALL,
    SONGS,
    ARTISTS,
    ALBUMS,
    RADIO,
}

data class ParsedSearchQuery(
    val rawQuery: String,
    val freeTerms: List<String>,
    val artistFilter: String? = null,
    val albumFilter: String? = null,
    val yearRange: IntRange? = null,
    val formatFilter: String? = null,
    val isLikedOnly: Boolean = false,
    val sourceFilter: String? = null,
    val moodFilter: SearchMood? = null,
) {
    val hasActiveFilters: Boolean
        get() =
            artistFilter != null ||
                albumFilter != null ||
                yearRange != null ||
                formatFilter != null ||
                isLikedOnly ||
                sourceFilter != null ||
                moodFilter != null

    val highlightTerms: List<String>
        get() = buildList {
            addAll(freeTerms)
            artistFilter?.let(::add)
            albumFilter?.let(::add)
        }
            .asSequence()
            .map { term -> term.trim().lowercase() }
            .filter(String::isNotEmpty)
            .distinct()
            .toList()
}

sealed interface TopSearchResult {
    data class TrackResult(val track: Track) : TopSearchResult

    data class ArtistResult(val artist: Artist, val songCount: Int) : TopSearchResult

    data class AlbumResult(val album: Album, val trackCount: Int) : TopSearchResult

    data class PlaylistResult(val playlist: Playlist) : TopSearchResult
}

data class SearchArtistMatch(val artist: Artist, val songCount: Int)

data class SearchAlbumMatch(val album: Album, val trackCount: Int)

data class SearchResults(
    val parsedQuery: ParsedSearchQuery,
    val topResult: TopSearchResult?,
    val tracks: List<Track>,
    val artists: List<SearchArtistMatch>,
    val albums: List<SearchAlbumMatch>,
    val playlists: List<Playlist>,
) {
    val totalCount: Int
        get() = tracks.size + artists.size + albums.size + playlists.size
}

sealed interface SearchSuggestionMatch {
    data class TrackMatch(val track: Track) : SearchSuggestionMatch

    data class ArtistMatch(val artist: Artist, val songCount: Int) : SearchSuggestionMatch

    data class AlbumMatch(val album: Album) : SearchSuggestionMatch
}

data class SearchSuggestions(
    val queryCompletions: List<String>,
    val instantMatches: List<SearchSuggestionMatch>,
)

sealed interface DidYouMeanCandidate {
    val queryText: String

    data class TrackCandidate(val track: Track) : DidYouMeanCandidate {
        override val queryText: String
            get() = track.title
    }

    data class ArtistCandidate(val artist: Artist, val songCount: Int) : DidYouMeanCandidate {
        override val queryText: String
            get() = artist.name
    }

    data class AlbumCandidate(val album: Album) : DidYouMeanCandidate {
        override val queryText: String
            get() = album.title
    }
}
