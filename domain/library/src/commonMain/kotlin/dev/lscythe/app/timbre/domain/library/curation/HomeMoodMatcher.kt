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

package dev.lscythe.app.timbre.domain.library.curation

import dev.lscythe.app.timbre.core.model.Album
import dev.lscythe.app.timbre.core.model.AlbumId
import dev.lscythe.app.timbre.core.model.ArtistId
import dev.lscythe.app.timbre.core.model.Track

private const val MAX_MOOD_TRACKS = 20
private const val GENRE_AMBIENT = "ambient"
private const val GENRE_LOFI = "lo-fi"
private const val GENRE_LOFI_COMPACT = "lofi"
private const val GENRE_JAZZ = "jazz"
private const val GENRE_POP = "pop"
private const val GENRE_HIP_HOP = "hip-hop"

private val MoodKeywords: Map<ListeningMood, Set<String>> =
    mapOf(
        ListeningMood.WIND_DOWN to
            setOf(
                GENRE_AMBIENT,
                "chill",
                "acoustic",
                GENRE_LOFI,
                GENRE_LOFI_COMPACT,
                "downtempo",
                "folk",
                "singer-songwriter",
                "ballad",
                "soft",
            ),
        ListeningMood.CALM to
            setOf(
                "classical",
                "piano",
                GENRE_AMBIENT,
                "new age",
                "meditation",
                "instrumental",
                "soundtrack",
                "minimal",
            ),
        ListeningMood.FOCUS to
            setOf(
                "instrumental",
                GENRE_LOFI,
                GENRE_LOFI_COMPACT,
                "classical",
                "post-rock",
                "electronic",
                "study",
                "synth",
                GENRE_AMBIENT,
            ),
        ListeningMood.LATE_NIGHT to
            setOf(
                GENRE_JAZZ,
                "trip-hop",
                "r&b",
                "soul",
                "shoegaze",
                "dream pop",
                "noir",
                "downtempo",
                "deep house",
                "chill",
            ),
        ListeningMood.ENERGY to
            setOf(
                "rock",
                GENRE_POP,
                "electronic",
                "dance",
                "punk",
                "metal",
                GENRE_HIP_HOP,
                "hip hop",
                "rap",
                "upbeat",
                "indie",
            ),
        ListeningMood.WARM to
            setOf(
                "soul",
                "folk",
                "indie",
                GENRE_JAZZ,
                "bossa",
                "acoustic",
                "r&b",
                "blues",
                "americana",
                "country",
            ),
        ListeningMood.MOVE to
            setOf(
                "dance",
                "house",
                "techno",
                "edm",
                "funk",
                "disco",
                "drum and bass",
                GENRE_HIP_HOP,
                "workout",
                GENRE_POP,
            ),
    )

internal fun defaultMoodFor(bucket: TimeOfDayBucket): ListeningMood =
    when (bucket) {
        TimeOfDayBucket.MORNING -> ListeningMood.ENERGY
        TimeOfDayBucket.AFTERNOON -> ListeningMood.FOCUS
        TimeOfDayBucket.EVENING -> ListeningMood.WIND_DOWN
        TimeOfDayBucket.NIGHT -> ListeningMood.LATE_NIGHT
    }

internal fun buildSuggestedMood(
    tracks: List<Track>,
    stats: PlayHistoryStats,
    bucket: TimeOfDayBucket,
    moodOffset: Int,
): SuggestedMoodSet? {
    val uniqueTracks = tracks.distinctBy { it.id }
    if (uniqueTracks.isEmpty()) {
        return null
    }
    val mood = resolveMood(bucket, moodOffset)
    val keywords = MoodKeywords[mood].orEmpty()
    val comparator =
        compareByDescending<Track> { stats.bucketPlaysFor(it.id, bucket) }
            .thenByDescending { it.isFavorite }
            .thenByDescending { stats.totalPlaysByTrack[it.id] ?: 0 }
            .thenByDescending { it.addedAtEpochMs }
            .thenBy { it.id.value }

    val matching = uniqueTracks.filter { matchesMood(it, keywords) }.sortedWith(comparator)
    val selected = matching.ifEmpty { uniqueTracks.sortedWith(comparator) }.take(MAX_MOOD_TRACKS)
    return SuggestedMoodSet(
        bucket = bucket,
        mood = mood,
        trackIds = selected.map { it.id },
    )
}

internal fun buildAlbumRecommendations(
    albums: List<Album>,
    tracks: List<Track>,
    stats: PlayHistoryStats,
    followedArtistIds: Set<ArtistId>,
): List<AlbumRecommendation> {
    val uniqueAlbums = albums.distinctBy { it.id }
    if (uniqueAlbums.isEmpty()) {
        return emptyList()
    }
    val index = AlbumMetadataIndex.from(tracks)
    val results = mutableListOf<AlbumRecommendation>()

    val newFromArtist = pickNewFromArtist(uniqueAlbums, index, stats, followedArtistIds)
    if (newFromArtist != null) {
        results.add(newFromArtist)
    }

    val excludedIds = results.mapTo(mutableSetOf()) { it.album.id }
    val similarToAlbum = pickSimilarToAlbum(uniqueAlbums, index, stats, excludedIds)
    if (similarToAlbum != null) {
        results.add(similarToAlbum)
    }
    return results
}

private fun resolveMood(bucket: TimeOfDayBucket, moodOffset: Int): ListeningMood {
    val entries = ListeningMood.entries
    val baseIndex = entries.indexOf(defaultMoodFor(bucket))
    return entries[(baseIndex + moodOffset).mod(entries.size)]
}

internal fun matchesListeningMood(track: Track, mood: ListeningMood): Boolean =
    matchesMood(track, MoodKeywords[mood].orEmpty())

private fun matchesMood(track: Track, keywords: Set<String>): Boolean {
    if (keywords.isEmpty() || track.genres.isEmpty()) {
        return false
    }
    return track.genres.any { (val primaryGenre, val subgenre) ->
        val primary = primaryGenre.lowercase()
        val sub = subgenre?.lowercase().orEmpty()
        keywords.any { keyword ->
            containsWholeKeyword(primary, keyword) || containsWholeKeyword(sub, keyword)
        }
    }
}

private fun containsWholeKeyword(text: String, keyword: String): Boolean {
    if (text.isEmpty() || keyword.isEmpty()) return false
    var searchStart = 0
    while (searchStart <= text.length - keyword.length) {
        val index = text.indexOf(keyword, startIndex = searchStart)
        if (index < 0) return false
        val end = index + keyword.length
        val isLeadingBoundary = index == 0 || !text[index - 1].isLetterOrDigit()
        val isTrailingBoundary = end == text.length || !text[end].isLetterOrDigit()
        if (isLeadingBoundary && isTrailingBoundary) return true
        searchStart = index + 1
    }
    return false
}

private fun pickNewFromArtist(
    albums: List<Album>,
    index: AlbumMetadataIndex,
    stats: PlayHistoryStats,
    followedArtistIds: Set<ArtistId>,
): AlbumRecommendation? {
    val prioritizedArtists =
        followedArtistIds.sortedWith(
            compareByDescending<ArtistId> { stats.playsByArtist[it] ?: 0 }.thenBy { it.value },
        ) +
            stats.playsByArtist.entries
                .asSequence()
                .filter { [artistId, plays] -> plays > 0 && artistId !in followedArtistIds }
                .sortedWith(
                    compareByDescending<Map.Entry<ArtistId, Int>> { it.value }
                        .thenBy { it.key.value },
                )
                .map { it.key }
                .toList()

    val candidatePool =
        prioritizedArtists.firstNotNullOfOrNull { artistId ->
            albums.filter { it.artistId == artistId }.takeIf { it.isNotEmpty() }
        } ?: albums

    val chosen =
        candidatePool.minWithOrNull(
            compareByDescending<Album> { it.releaseYear ?: Int.MIN_VALUE }
                .thenByDescending { index.latestAddedAt(it.id) }
                .thenBy { stats.playsByAlbum[it.id] ?: 0 }
                .thenBy { it.id.value },
        ) ?: return null

    return AlbumRecommendation(
        album = chosen,
        reason = AlbumRecommendationReason.NEW_FROM_ARTIST,
        referenceLabel = chosen.artistName,
    )
}

private fun pickSimilarToAlbum(
    albums: List<Album>,
    index: AlbumMetadataIndex,
    stats: PlayHistoryStats,
    excludedIds: Set<AlbumId>,
): AlbumRecommendation? {
    val anchor =
        albums.minWithOrNull(
            compareByDescending<Album> { stats.playsByAlbum[it.id] ?: 0 }
                .thenByDescending { index.favoriteCount(it.id) }
                .thenByDescending { index.latestAddedAt(it.id) }
                .thenBy { it.id.value },
        ) ?: return null

    val anchorGenres = index.genresFor(anchor.id)
    val candidate =
        albums
            .filter { it.id != anchor.id && it.id !in excludedIds }
            .minWithOrNull(
                compareByDescending<Album> { album ->
                        index.genresFor(album.id).count { it in anchorGenres }
                    }
                    .thenByDescending { album ->
                        album.artistId != null && album.artistId == anchor.artistId
                    }
                    .thenByDescending { it.releaseYear ?: Int.MIN_VALUE }
                    .thenByDescending { index.latestAddedAt(it.id) }
                    .thenBy { it.id.value },
            ) ?: return null

    return AlbumRecommendation(
        album = candidate,
        reason = AlbumRecommendationReason.SIMILAR_TO_ALBUM,
        referenceLabel = anchor.title,
    )
}

private class AlbumMetadataIndex(
    private val genresByAlbum: Map<AlbumId, Set<String>>,
    private val latestAddedAtByAlbum: Map<AlbumId, Long>,
    private val favoriteCountByAlbum: Map<AlbumId, Int>,
) {
    fun genresFor(albumId: AlbumId): Set<String> = genresByAlbum[albumId].orEmpty()

    fun latestAddedAt(albumId: AlbumId): Long = latestAddedAtByAlbum[albumId] ?: 0L

    fun favoriteCount(albumId: AlbumId): Int = favoriteCountByAlbum[albumId] ?: 0

    companion object {
        fun from(tracks: List<Track>): AlbumMetadataIndex {
            val genres = mutableMapOf<AlbumId, MutableSet<String>>()
            val addedAt = mutableMapOf<AlbumId, Long>()
            val favorites = mutableMapOf<AlbumId, Int>()
            for (track in tracks) {
                val albumId = track.albumId ?: continue
                val existingAdded = addedAt[albumId]
                if (existingAdded == null || track.addedAtEpochMs > existingAdded) {
                    addedAt[albumId] = track.addedAtEpochMs
                }
                if (track.isFavorite) {
                    favorites[albumId] = (favorites[albumId] ?: 0) + 1
                }
                val albumGenreSet = genres.getOrPut(albumId) { mutableSetOf() }
                for (tag in track.genres) {
                    val primary = tag.primaryGenre.trim().lowercase()
                    if (primary.isNotEmpty()) {
                        albumGenreSet.add(primary)
                    }
                }
            }
            return AlbumMetadataIndex(genres, addedAt, favorites)
        }
    }
}
