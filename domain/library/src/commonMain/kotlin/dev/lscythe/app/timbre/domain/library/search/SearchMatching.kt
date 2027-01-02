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

import dev.lscythe.app.timbre.core.model.AlbumId
import dev.lscythe.app.timbre.core.model.ArtistId
import dev.lscythe.app.timbre.core.model.Playlist
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.model.TrackSource
import dev.lscythe.app.timbre.domain.library.curation.ListeningMood
import dev.lscythe.app.timbre.domain.library.curation.matchesListeningMood
import kotlin.math.max

private const val SCORE_EXACT = 100
private const val SCORE_PREFIX = 70
private const val SCORE_WORD_PREFIX = 55
private const val SCORE_SUBSTRING = 35
private const val SCORE_FILTER_MATCH = 20
private const val ARTIST_TOP_RESULT_BOOST = 12
private const val FAVORITE_TIEBREAKER_BOOST = 2

internal fun matchesTrack(
    track: Track,
    parsed: ParsedSearchQuery,
    sourceNames: Map<SourceId, String>,
): Boolean =
    matchesTrackScalarFilters(track, parsed) &&
        matchesTrackSourceFilters(track, parsed, sourceNames) &&
        matchesAllFreeTerms(track, parsed.freeTerms)

private fun matchesTrackScalarFilters(track: Track, parsed: ParsedSearchQuery): Boolean {
    val isLikedOk = !parsed.isLikedOnly || track.isFavorite
    val isYearOk = parsed.yearRange == null || track.releaseYear in parsed.yearRange
    val isArtistOk =
        parsed.artistFilter == null ||
            track.artistDisplayName.lowercase().contains(parsed.artistFilter.lowercase())
    val isAlbumOk =
        parsed.albumFilter == null ||
            track.albumTitle?.lowercase()?.contains(parsed.albumFilter.lowercase()) == true
    val isMoodOk = parsed.moodFilter == null || matchesSearchMood(track, parsed.moodFilter)
    return isLikedOk && isYearOk && isArtistOk && isAlbumOk && isMoodOk
}

private fun matchesTrackSourceFilters(
    track: Track,
    parsed: ParsedSearchQuery,
    sourceNames: Map<SourceId, String>,
): Boolean {
    val isFormatOk =
        parsed.formatFilter == null || track.sources.any { matchesFormat(it, parsed.formatFilter) }
    val isSourceOk =
        parsed.sourceFilter == null ||
            track.sources.any { matchesSource(it, parsed.sourceFilter, sourceNames) }
    return isFormatOk && isSourceOk
}

private fun matchesAllFreeTerms(track: Track, terms: List<String>): Boolean {
    if (terms.isEmpty()) return true
    val title = track.title.lowercase()
    val artist = track.artistDisplayName.lowercase()
    val album = track.albumTitle?.lowercase().orEmpty()
    val genres =
        track.genres
            .joinToString(" ") { tag ->
                listOfNotNull(tag.primaryGenre, tag.subgenre).joinToString(" ")
            }
            .lowercase()
    return terms.all { term ->
        val needle = term.lowercase()
        title.contains(needle) ||
            artist.contains(needle) ||
            album.contains(needle) ||
            genres.contains(needle)
    }
}

internal fun matchesFormat(source: TrackSource, formatFilter: String): Boolean {
    val needle = formatFilter.lowercase()
    val mimeNeedle = if (needle == "mp3") "mpeg" else needle
    val mimeType = source.mimeType?.lowercase().orEmpty()
    val isMimeMatch = needle in mimeType || mimeNeedle in mimeType
    val uriExtension =
        source.uri
            .substringBefore('?')
            .substringBefore('#')
            .substringAfterLast('.', missingDelimiterValue = "")
            .lowercase()
    return isMimeMatch || uriExtension == needle
}

private fun matchesSource(
    source: TrackSource,
    sourceFilter: String,
    sourceNames: Map<SourceId, String>,
): Boolean {
    val needle = sourceFilter.lowercase()
    val label = sourceNames[source.sourceId]?.lowercase().orEmpty()
    return source.sourceId.value.lowercase().contains(needle) || label.contains(needle)
}

private fun matchesSearchMood(track: Track, mood: SearchMood): Boolean {
    val mappedMoods =
        when (mood) {
            SearchMood.LATE_NIGHT -> listOf(ListeningMood.LATE_NIGHT)
            SearchMood.SUNNY -> listOf(ListeningMood.WARM, ListeningMood.ENERGY)
            SearchMood.FOCUS -> listOf(ListeningMood.FOCUS, ListeningMood.CALM)
            SearchMood.LOUD -> listOf(ListeningMood.ENERGY, ListeningMood.MOVE)
        }
    return mappedMoods.any { listeningMood -> matchesListeningMood(track, listeningMood) }
}

internal fun resolveTopResult(
    parsed: ParsedSearchQuery,
    tracks: List<Track>,
    artists: List<SearchArtistMatch>,
    albums: List<SearchAlbumMatch>,
    playlists: List<Playlist>,
): TopSearchResult? {
    val bestTrack = tracks.firstOrNull()
    val bestArtist = artists.firstOrNull()
    val bestAlbum = albums.firstOrNull()
    val bestPlaylist = playlists.firstOrNull()

    val candidates = buildList {
        if (bestTrack != null) {
            add(scoreTrack(bestTrack, parsed) to TopSearchResult.TrackResult(bestTrack))
        }
        if (bestArtist != null) {
            val boost = if (!parsed.hasActiveFilters) ARTIST_TOP_RESULT_BOOST else 0
            add(
                scoreText(bestArtist.artist.name, parsed) + boost to
                    TopSearchResult.ArtistResult(bestArtist.artist, bestArtist.songCount),
            )
        }
        if (bestAlbum != null) {
            add(
                scoreText(bestAlbum.album.title, parsed) to
                    TopSearchResult.AlbumResult(bestAlbum.album, bestAlbum.trackCount),
            )
        }
        if (bestPlaylist != null) {
            add(
                scoreText(bestPlaylist.name, parsed) to
                    TopSearchResult.PlaylistResult(bestPlaylist),
            )
        }
    }
    return candidates.maxByOrNull { (score, _) -> score }?.second
}

internal fun scoreTrack(track: Track, parsed: ParsedSearchQuery): Int {
    val titleScore = scoreText(track.title, parsed)
    val artistScore = scoreText(track.artistDisplayName, parsed)
    val favBoost = if (track.isFavorite) FAVORITE_TIEBREAKER_BOOST else 0
    return max(titleScore, artistScore / 2) + favBoost
}

internal fun scoreText(text: String, parsed: ParsedSearchQuery): Int {
    val terms = parsed.highlightTerms
    if (terms.isEmpty()) {
        return if (parsed.hasActiveFilters) SCORE_FILTER_MATCH else 0
    }
    val lower = text.lowercase()
    val joined = terms.joinToString(" ")
    if (lower == joined) return SCORE_EXACT
    if (lower.startsWith(joined)) return SCORE_PREFIX
    val words = lower.split(' ', '-', '_', '/')
    return terms.sumOf { term ->
        when {
            lower == term -> SCORE_EXACT
            lower.startsWith(term) -> SCORE_PREFIX
            words.any { word -> word.startsWith(term) } -> SCORE_WORD_PREFIX
            lower.contains(term) -> SCORE_SUBSTRING
            else -> 0
        }
    }
}

internal fun countSongsByArtist(tracks: List<Track>): Map<ArtistId, Int> {
    val counts = mutableMapOf<ArtistId, Int>()
    for (track in tracks) {
        for (artistId in track.artistIds) {
            counts[artistId] = (counts[artistId] ?: 0) + 1
        }
    }
    return counts
}

internal fun countTracksByAlbum(tracks: List<Track>): Map<AlbumId, Int> {
    val counts = mutableMapOf<AlbumId, Int>()
    for (track in tracks) {
        val albumId = track.albumId ?: continue
        counts[albumId] = (counts[albumId] ?: 0) + 1
    }
    return counts
}
