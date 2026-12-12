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

package dev.lscythe.app.timbre.feature.detail.artist.catalog.helper

import dev.lscythe.app.timbre.core.model.Album
import dev.lscythe.app.timbre.core.model.Artist
import dev.lscythe.app.timbre.core.model.ArtistId
import dev.lscythe.app.timbre.core.model.PlayEvent
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.ui.model.toUi
import dev.lscythe.app.timbre.feature.detail.artist.DiscographyFilter
import dev.lscythe.app.timbre.feature.detail.artist.catalog.ArtistAlbumSortOrder
import dev.lscythe.app.timbre.feature.detail.artist.catalog.ArtistCatalogSongUi
import dev.lscythe.app.timbre.feature.detail.artist.catalog.ArtistCatalogUiState
import dev.lscythe.app.timbre.feature.detail.artist.catalog.ArtistSongSortOrder
import dev.lscythe.app.timbre.feature.detail.artist.helper.sortPopularArtistTracks
import dev.lscythe.app.timbre.feature.detail.common.ArtistReleaseKind
import dev.lscythe.app.timbre.feature.detail.common.ArtistReleaseUi
import dev.lscythe.app.timbre.feature.detail.common.formatCompactCount
import dev.lscythe.app.timbre.feature.detail.common.formatDetailCountLabel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList

private const val MS_PER_MINUTE = 60_000L
private const val MINUTES_PER_HOUR = 60L
private const val SINGLE_MAX_TRACKS = 2
private const val EP_MAX_TRACKS = 5

internal data class ArtistCatalogDataSnapshot(
    val artistId: ArtistId,
    val artists: List<Artist>,
    val allTracks: List<Track>,
    val allAlbums: List<Album>,
    val playEvents: List<PlayEvent>,
    val songSortOrder: ArtistSongSortOrder,
    val isLikedOnly: Boolean,
    val searchQuery: String,
    val discographyFilter: DiscographyFilter,
    val albumSortOrder: ArtistAlbumSortOrder,
    val currentlyPlayingTrackId: TrackId?,
    val localSourceId: SourceId,
)

internal fun buildArtistCatalogUiState(
    snapshot: ArtistCatalogDataSnapshot,
): ArtistCatalogUiState {
    val artist =
        snapshot.artists.firstOrNull { candidate -> candidate.id == snapshot.artistId }
            ?: return ArtistCatalogUiState(
                artistId = snapshot.artistId,
                isFound = false,
                isLoading = false,
            )
    val artistTracks =
        snapshot.allTracks.filter { track ->
            snapshot.artistId in track.artistIds ||
                track.artistDisplayName.equals(artist.name, ignoreCase = true)
        }
    val playCounts = snapshot.playEvents.groupingBy(PlayEvent::trackId).eachCount()
    val filteredSongs =
        filterAndSortArtistSongs(
            tracks = artistTracks,
            playCounts = playCounts,
            sortOrder = snapshot.songSortOrder,
            isLikedOnly = snapshot.isLikedOnly,
            searchQuery = snapshot.searchQuery,
        )
    return buildFoundArtistCatalogUiState(
        artist = artist,
        artistTracks = artistTracks,
        filteredSongs = filteredSongs,
        playCounts = playCounts,
        snapshot = snapshot,
    )
}

private fun buildFoundArtistCatalogUiState(
    artist: Artist,
    artistTracks: List<Track>,
    filteredSongs: List<Track>,
    playCounts: Map<TrackId, Int>,
    snapshot: ArtistCatalogDataSnapshot,
): ArtistCatalogUiState {
    val allReleases = buildSortedArtistReleases(artist.id, artistTracks, snapshot.allAlbums)
    val albumCount = allReleases.count { it.kind == ArtistReleaseKind.ALBUM }
    val singlesCount = allReleases.size - albumCount
    return ArtistCatalogUiState(
        artistId = artist.id,
        artistName = artist.name,
        artworkUri = artist.artworkUri,
        songsMetaLine = buildSongsMetaLine(artistTracks, allReleases.size),
        albumsMetaLine = buildAlbumsMetaLine(albumCount, singlesCount),
        totalSongCount = artistTracks.size,
        likedSongCount = artistTracks.count(Track::isFavorite),
        totalReleaseCount = allReleases.size,
        albumReleaseCount = albumCount,
        singlesAndEpCount = singlesCount,
        latestReleaseId = allReleases.firstOrNull()?.id,
        songSortOrder = snapshot.songSortOrder,
        isLikedOnly = snapshot.isLikedOnly,
        searchQuery = snapshot.searchQuery,
        discographyFilter = snapshot.discographyFilter,
        albumSortOrder = snapshot.albumSortOrder,
        songs =
            buildCatalogSongRows(
                filteredSongs,
                playCounts,
                snapshot.songSortOrder,
                snapshot.localSourceId,
            ),
        releases =
            filterAndSortReleases(allReleases, snapshot.discographyFilter, snapshot.albumSortOrder),
        currentlyPlayingTrackId = snapshot.currentlyPlayingTrackId,
        isAllLocal = isArtistCatalogAllLocal(artistTracks, snapshot.localSourceId),
        isFound = true,
        isLoading = false,
    )
}

private fun isArtistCatalogAllLocal(tracks: List<Track>, localSourceId: SourceId): Boolean =
    tracks.isNotEmpty() &&
        tracks.all { track -> track.sources.any { source -> source.sourceId == localSourceId } }

internal fun filterAndSortArtistSongs(
    tracks: List<Track>,
    playCounts: Map<TrackId, Int>,
    sortOrder: ArtistSongSortOrder,
    isLikedOnly: Boolean,
    searchQuery: String,
): List<Track> =
    sortArtistSongs(filterArtistSongs(tracks, isLikedOnly, searchQuery), playCounts, sortOrder)

private fun filterArtistSongs(
    tracks: List<Track>,
    isLikedOnly: Boolean,
    searchQuery: String,
): List<Track> {
    val trimmed = searchQuery.trim()
    return tracks.filter { track ->
        val isLikedMatch = !isLikedOnly || track.isFavorite
        val isQueryMatch =
            trimmed.isEmpty() ||
                track.title.contains(trimmed, ignoreCase = true) ||
                track.albumTitle?.contains(trimmed, ignoreCase = true) == true
        isLikedMatch && isQueryMatch
    }
}

private fun sortArtistSongs(
    tracks: List<Track>,
    playCounts: Map<TrackId, Int>,
    sortOrder: ArtistSongSortOrder,
): List<Track> =
    when (sortOrder) {
        ArtistSongSortOrder.POPULAR -> sortPopularArtistTracks(tracks, playCounts)
        ArtistSongSortOrder.TITLE_AZ -> tracks.sortedBy { it.title.lowercase() }
        ArtistSongSortOrder.NEWEST ->
            tracks.sortedWith(
                compareByDescending<Track> { it.releaseYear ?: Int.MIN_VALUE }
                    .thenByDescending(Track::addedAtEpochMs)
                    .thenBy { it.title.lowercase() },
            )
        ArtistSongSortOrder.BY_ALBUM ->
            tracks.sortedWith(
                compareBy<Track> { it.albumTitle?.lowercase() ?: "\uFFFF" }
                    .thenBy { it.discNumber ?: 0 }
                    .thenBy { it.trackNumber ?: Int.MAX_VALUE }
                    .thenBy { it.title.lowercase() },
            )
    }

private fun buildCatalogSongRows(
    tracks: List<Track>,
    playCounts: Map<TrackId, Int>,
    sortOrder: ArtistSongSortOrder,
    localSourceId: SourceId,
): ImmutableList<ArtistCatalogSongUi> =
    tracks
        .mapIndexed { index, track ->
            val albumName = track.albumTitle?.takeIf(String::isNotBlank) ?: "Single"
            val yearSuffix = track.releaseYear?.let { year -> " · $year" }.orEmpty()
            val plays = playCounts[track.id] ?: 0
            val previousAlbum =
                if (index > 0) {
                    tracks[index - 1].albumTitle?.takeIf(String::isNotBlank) ?: "Single"
                } else {
                    null
                }
            val groupHeader =
                if (sortOrder == ArtistSongSortOrder.BY_ALBUM && albumName != previousAlbum) {
                    albumName.uppercase()
                } else {
                    null
                }
            ArtistCatalogSongUi(
                rank = index + 1,
                track = track.toUi(),
                albumSubtitle = "$albumName$yearSuffix",
                albumGroupHeader = groupHeader,
                formattedPlayCount = if (plays > 0) formatCompactCount(plays) else null,
                isLocalTrack = track.sources.any { it.sourceId == localSourceId },
            )
        }
        .toImmutableList()

private fun buildSortedArtistReleases(
    artistId: ArtistId,
    artistTracks: List<Track>,
    allAlbums: List<Album>,
): List<ArtistReleaseUi> {
    val albumIds = artistTracks.mapNotNull(Track::albumId).toSet()
    val artistAlbums = allAlbums.filter { it.artistId == artistId || it.id in albumIds }
    val tracksByAlbum = artistTracks.filter { it.albumId != null }.groupBy(Track::albumId)

    return artistAlbums
        .map { album ->
            val albumTracks = tracksByAlbum[album.id].orEmpty()
            val count = albumTracks.size
            val kind =
                when {
                    count <= SINGLE_MAX_TRACKS -> ArtistReleaseKind.SINGLE
                    count <= EP_MAX_TRACKS -> ArtistReleaseKind.EP
                    else -> ArtistReleaseKind.ALBUM
                }
            val year = album.releaseYear ?: albumTracks.mapNotNull(Track::releaseYear).maxOrNull()
            val metaLine =
                if (year != null) {
                    "${kind.label} · $year"
                } else {
                    "${kind.label} · ${formatDetailCountLabel(count, "SONG", "SONGS")}"
                }
            ArtistReleaseUi(
                id = album.id,
                title = album.title,
                kind = kind,
                releaseYear = year,
                metaLine = metaLine,
                artworkUri = album.artworkUri ?: albumTracks.firstOrNull()?.artworkUri,
                trackCount = count,
            )
        }
        .sortedWith(
            compareByDescending<ArtistReleaseUi> { it.releaseYear ?: Int.MIN_VALUE }
                .thenBy { it.title.lowercase() },
        )
}

private fun filterAndSortReleases(
    releases: List<ArtistReleaseUi>,
    filter: DiscographyFilter,
    sortOrder: ArtistAlbumSortOrder,
): ImmutableList<ArtistReleaseUi> {
    val filtered =
        when (filter) {
            DiscographyFilter.ALL -> releases
            DiscographyFilter.ALBUMS -> releases.filter { it.kind == ArtistReleaseKind.ALBUM }
            DiscographyFilter.SINGLES_AND_EPS ->
                releases.filter { it.kind != ArtistReleaseKind.ALBUM }
        }
    return when (sortOrder) {
        ArtistAlbumSortOrder.NEWEST ->
            filtered.sortedWith(
                compareByDescending<ArtistReleaseUi> { it.releaseYear ?: Int.MIN_VALUE }
                    .thenBy { it.title.lowercase() },
            )
        ArtistAlbumSortOrder.OLDEST ->
            filtered.sortedWith(
                compareBy<ArtistReleaseUi> { it.releaseYear ?: Int.MAX_VALUE }
                    .thenBy { it.title.lowercase() },
            )
        ArtistAlbumSortOrder.TITLE_AZ -> filtered.sortedBy { it.title.lowercase() }
    }.toImmutableList()
}

private fun buildSongsMetaLine(
    tracks: List<Track>,
    releaseCount: Int,
): String {
    val totalMinutes = (tracks.sumOf(Track::durationMs) / MS_PER_MINUTE).coerceAtLeast(0L)
    val durationPart =
        when {
            totalMinutes >= MINUTES_PER_HOUR -> "${totalMinutes / MINUTES_PER_HOUR} H"
            totalMinutes > 0L -> "$totalMinutes MIN"
            else -> null
        }
    return buildList {
            add(formatDetailCountLabel(tracks.size, "SONG", "SONGS"))
            if (releaseCount > 0) add(formatDetailCountLabel(releaseCount, "RELEASE", "RELEASES"))
            if (durationPart != null) add(durationPart)
        }
        .joinToString(separator = " · ")
}

private fun buildAlbumsMetaLine(
    albumCount: Int,
    singlesCount: Int,
): String = buildList {
    if (albumCount > 0) add(formatDetailCountLabel(albumCount, "ALBUM", "ALBUMS"))
    if (singlesCount > 0) {
        add(formatDetailCountLabel(singlesCount, "SINGLE & EP", "SINGLES & EPS"))
    }
}
    .joinToString(separator = " · ")
    .ifEmpty { "NO RELEASES YET" }
