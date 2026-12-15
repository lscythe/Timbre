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

package dev.lscythe.app.timbre.feature.detail.library.helper

import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.detail_album_count_upper
import dev.lscythe.app.timbre.core.i18n.detail_artist_count_upper
import dev.lscythe.app.timbre.core.i18n.detail_duration_hours_upper
import dev.lscythe.app.timbre.core.i18n.detail_duration_min_upper
import dev.lscythe.app.timbre.core.i18n.detail_no_releases_yet
import dev.lscythe.app.timbre.core.i18n.detail_release_kind_single
import dev.lscythe.app.timbre.core.i18n.detail_single_and_ep_count_upper
import dev.lscythe.app.timbre.core.i18n.detail_song_count_upper
import dev.lscythe.app.timbre.core.model.Album
import dev.lscythe.app.timbre.core.model.Artist
import dev.lscythe.app.timbre.core.model.ArtistId
import dev.lscythe.app.timbre.core.model.PlayEvent
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.ui.model.ArtistUi
import dev.lscythe.app.timbre.core.ui.model.toUi
import dev.lscythe.app.timbre.feature.detail.artist.DiscographyFilter
import dev.lscythe.app.timbre.feature.detail.common.ArtistReleaseKind
import dev.lscythe.app.timbre.feature.detail.common.ArtistReleaseUi
import dev.lscythe.app.timbre.feature.detail.common.classifyDetailReleaseKind
import dev.lscythe.app.timbre.feature.detail.common.formatCompactCount
import dev.lscythe.app.timbre.feature.detail.library.LibraryCatalogAlbumSort
import dev.lscythe.app.timbre.feature.detail.library.LibraryCatalogArtistSort
import dev.lscythe.app.timbre.feature.detail.library.LibraryCatalogSongSort
import dev.lscythe.app.timbre.feature.detail.library.LibraryCatalogSongUi
import dev.lscythe.app.timbre.feature.detail.library.LibraryCatalogUiState
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList

private const val MS_PER_MINUTE = 60_000L
private const val MINUTES_PER_HOUR = 60L

internal data class LibraryCatalogSnapshot(
    val allTracks: List<Track>,
    val allAlbums: List<Album>,
    val allArtists: List<Artist>,
    val playEvents: List<PlayEvent>,
    val songSort: LibraryCatalogSongSort,
    val isLikedOnly: Boolean,
    val songSearchQuery: String,
    val albumFilter: DiscographyFilter,
    val albumSort: LibraryCatalogAlbumSort,
    val albumSearchQuery: String,
    val artistSort: LibraryCatalogArtistSort,
    val artistSearchQuery: String,
    val currentlyPlayingTrackId: TrackId?,
    val localSourceId: SourceId,
)

internal fun buildLibraryCatalogUiState(snapshot: LibraryCatalogSnapshot): LibraryCatalogUiState {
    val playCounts = snapshot.playEvents.groupingBy(PlayEvent::trackId).eachCount()
    val allReleases = buildLibraryReleases(snapshot.allAlbums, snapshot.allTracks)
    val albumCount = allReleases.count { it.release.kind == ArtistReleaseKind.ALBUM }
    val singlesCount = allReleases.size - albumCount
    return LibraryCatalogUiState(
        songsMetaLine = buildDurationMetaLine(snapshot.allTracks),
        albumsMetaLine = buildAlbumsSummaryLine(albumCount, singlesCount),
        artistsMetaLine =
            UiText.Plural(
                I18nRes.plurals.detail_artist_count_upper,
                snapshot.allArtists.size,
                snapshot.allArtists.size,
            ),
        totalSongCount = snapshot.allTracks.size,
        likedSongCount = snapshot.allTracks.count(Track::isFavorite),
        totalReleaseCount = allReleases.size,
        albumReleaseCount = albumCount,
        singlesAndEpCount = singlesCount,
        totalArtistCount = snapshot.allArtists.size,
        songSort = snapshot.songSort,
        isLikedOnly = snapshot.isLikedOnly,
        songSearchQuery = snapshot.songSearchQuery,
        albumFilter = snapshot.albumFilter,
        albumSort = snapshot.albumSort,
        albumSearchQuery = snapshot.albumSearchQuery,
        artistSort = snapshot.artistSort,
        artistSearchQuery = snapshot.artistSearchQuery,
        songs = buildFilteredLibrarySongRows(snapshot, playCounts),
        releases = filterAndSortLibraryReleases(allReleases, snapshot),
        artists = filterAndSortLibraryArtists(snapshot, playCounts),
        currentlyPlayingTrackId = snapshot.currentlyPlayingTrackId,
        isAllLocal =
            snapshot.allTracks.isEmpty() ||
                snapshot.allTracks.all { track ->
                    track.sources.any { source -> source.sourceId == snapshot.localSourceId }
                },
        isLoading = false,
    )
}

private fun buildFilteredLibrarySongRows(
    snapshot: LibraryCatalogSnapshot,
    playCounts: Map<TrackId, Int>,
): ImmutableList<LibraryCatalogSongUi> {
    val filtered =
        filterAndSortLibrarySongs(
            snapshot.allTracks,
            snapshot.songSort,
            snapshot.isLikedOnly,
            snapshot.songSearchQuery,
        )
    return buildLibrarySongRows(filtered, playCounts, snapshot.songSort)
}

internal fun filterAndSortLibrarySongs(
    tracks: List<Track>,
    sort: LibraryCatalogSongSort,
    isLikedOnly: Boolean,
    query: String,
): List<Track> {
    val trimmed = query.trim()
    val filtered = tracks.filter { track -> matchesLibrarySongFilter(track, isLikedOnly, trimmed) }
    return sortLibrarySongs(filtered, sort)
}

private fun matchesLibrarySongFilter(
    track: Track,
    isLikedOnly: Boolean,
    trimmedQuery: String,
): Boolean {
    if (isLikedOnly && !track.isFavorite) return false
    if (trimmedQuery.isEmpty()) return true
    return track.title.contains(trimmedQuery, ignoreCase = true) ||
        track.artistDisplayName.contains(trimmedQuery, ignoreCase = true) ||
        track.albumTitle?.contains(trimmedQuery, ignoreCase = true) == true
}

private fun sortLibrarySongs(tracks: List<Track>, sort: LibraryCatalogSongSort): List<Track> =
    when (sort) {
        LibraryCatalogSongSort.RECENT ->
            tracks.sortedWith(
                compareByDescending<Track>(Track::addedAtEpochMs).thenBy { it.title.lowercase() },
            )
        LibraryCatalogSongSort.TITLE_AZ -> tracks.sortedBy { it.title.lowercase() }
        LibraryCatalogSongSort.ARTIST ->
            tracks.sortedWith(
                compareBy<Track> { it.artistDisplayName.lowercase() }
                    .thenBy { it.title.lowercase() },
            )
        LibraryCatalogSongSort.ALBUM ->
            tracks.sortedWith(
                compareBy<Track> { it.albumTitle?.lowercase() ?: "\uFFFF" }
                    .thenBy { it.discNumber ?: 0 }
                    .thenBy { it.trackNumber ?: Int.MAX_VALUE }
                    .thenBy { it.title.lowercase() },
            )
    }

private fun buildLibrarySongRows(
    tracks: List<Track>,
    playCounts: Map<TrackId, Int>,
    sort: LibraryCatalogSongSort,
): ImmutableList<LibraryCatalogSongUi> =
    tracks
        .mapIndexed { index, track ->
            val plays = playCounts[track.id] ?: 0
            val group = resolveSongGroupHeader(track, sort)
            val prevGroup = if (index > 0) resolveSongGroupHeader(tracks[index - 1], sort) else null
            val subtitle = buildList {
                add(track.artistDisplayName)
                track.albumTitle?.takeIf(String::isNotBlank)?.let(::add)
            }
                .joinToString(separator = " · ")
            LibraryCatalogSongUi(
                rank = index + 1,
                track = track.toUi(),
                subtitle = subtitle,
                groupHeader = if (group != null && group != prevGroup) group else null,
                formattedPlayCount = if (plays > 0) formatCompactCount(plays) else null,
            )
        }
        .toImmutableList()

private fun resolveSongGroupHeader(track: Track, sort: LibraryCatalogSongSort): UiText? =
    when (sort) {
        LibraryCatalogSongSort.ALBUM ->
            track.albumTitle?.takeIf(String::isNotBlank)?.let { UiText.Dynamic(it.uppercase()) }
                ?: UiText.Resource(I18nRes.string.detail_release_kind_single)
        LibraryCatalogSongSort.ARTIST ->
            track.artistDisplayName.takeIf(String::isNotBlank)?.let {
                UiText.Dynamic(it.uppercase())
            }
        LibraryCatalogSongSort.RECENT,
        LibraryCatalogSongSort.TITLE_AZ -> null
    }

private data class LibraryReleaseEntry(
    val release: ArtistReleaseUi,
    val artistName: String,
    val latestAddedMs: Long,
)

private fun buildLibraryReleases(
    albums: List<Album>,
    tracks: List<Track>,
): List<LibraryReleaseEntry> {
    val tracksByAlbum = tracks.filter { it.albumId != null }.groupBy(Track::albumId)
    return albums.map { album ->
        val albumTracks = tracksByAlbum[album.id].orEmpty()
        val count = albumTracks.size
        val kind = classifyDetailReleaseKind(count)
        val year = album.releaseYear ?: albumTracks.mapNotNull(Track::releaseYear).maxOrNull()
        val metaLine =
            UiText.Joined(
                buildList {
                    if (album.artistName.isNotBlank()) {
                        add(UiText.Dynamic(album.artistName.uppercase()))
                    }
                    if (year != null) {
                        add(UiText.Dynamic(year.toString()))
                    } else {
                        add(
                            UiText.Plural(
                                I18nRes.plurals.detail_song_count_upper,
                                count,
                                count,
                            ),
                        )
                    }
                }
                    .toImmutableList(),
            )
        LibraryReleaseEntry(
            release =
                ArtistReleaseUi(
                    id = album.id,
                    title = album.title,
                    kind = kind,
                    releaseYear = year,
                    trackCount = count,
                    artworkUri = album.artworkUri ?: albumTracks.firstOrNull()?.artworkUri,
                    metaLine = metaLine,
                ),
            artistName = album.artistName,
            latestAddedMs = albumTracks.maxOfOrNull(Track::addedAtEpochMs) ?: 0L,
        )
    }
}

private fun filterAndSortLibraryReleases(
    entries: List<LibraryReleaseEntry>,
    snapshot: LibraryCatalogSnapshot,
): ImmutableList<ArtistReleaseUi> {
    val filter = snapshot.albumFilter
    val sort = snapshot.albumSort
    val trimmed = snapshot.albumSearchQuery.trim()
    val filtered = entries.filter { entry ->
        val isMatchingKind =
            when (filter) {
                DiscographyFilter.ALL -> true
                DiscographyFilter.ALBUMS -> entry.release.kind == ArtistReleaseKind.ALBUM
                DiscographyFilter.SINGLES_AND_EPS -> entry.release.kind != ArtistReleaseKind.ALBUM
            }
        val isMatchingQuery =
            trimmed.isEmpty() ||
                entry.release.title.contains(trimmed, ignoreCase = true) ||
                entry.artistName.contains(trimmed, ignoreCase = true)
        isMatchingKind && isMatchingQuery
    }
    val sorted =
        when (sort) {
            LibraryCatalogAlbumSort.RECENT ->
                filtered.sortedWith(
                    compareByDescending<LibraryReleaseEntry> { it.latestAddedMs }
                        .thenBy { it.release.title.lowercase() },
                )
            LibraryCatalogAlbumSort.TITLE_AZ -> filtered.sortedBy { it.release.title.lowercase() }
            LibraryCatalogAlbumSort.YEAR ->
                filtered.sortedWith(
                    compareByDescending<LibraryReleaseEntry> {
                            it.release.releaseYear ?: Int.MIN_VALUE
                        }
                        .thenBy { it.release.title.lowercase() },
                )
        }
    return sorted.map(LibraryReleaseEntry::release).toImmutableList()
}

private fun filterAndSortLibraryArtists(
    snapshot: LibraryCatalogSnapshot,
    playCounts: Map<TrackId, Int>,
): ImmutableList<ArtistUi> {
    val artists = snapshot.allArtists
    val tracks = snapshot.allTracks
    val sort = snapshot.artistSort
    val trimmed = snapshot.artistSearchQuery.trim()
    val tracksByArtist = mutableMapOf<ArtistId, MutableList<Track>>()
    tracks.forEach { track ->
        track.artistIds.forEach { id -> tracksByArtist.getOrPut(id) { mutableListOf() }.add(track) }
    }
    val filtered = artists.filter { artist ->
        trimmed.isEmpty() || artist.name.contains(trimmed, ignoreCase = true)
    }
    val sorted =
        when (sort) {
            LibraryCatalogArtistSort.MOST_PLAYED ->
                filtered.sortedWith(
                    compareByDescending<Artist> { artist ->
                            tracksByArtist[artist.id].orEmpty().sumOf { playCounts[it.id] ?: 0 }
                        }
                        .thenByDescending { artist -> tracksByArtist[artist.id]?.size ?: 0 }
                        .thenBy { it.name.lowercase() },
                )
            LibraryCatalogArtistSort.NAME_AZ -> filtered.sortedBy { it.name.lowercase() }
            LibraryCatalogArtistSort.RECENT ->
                filtered.sortedWith(
                    compareByDescending<Artist> { artist ->
                            tracksByArtist[artist.id]?.maxOfOrNull(Track::addedAtEpochMs) ?: 0L
                        }
                        .thenBy { it.name.lowercase() },
                )
        }
    return sorted
        .map { artist -> artist.toUi(trackCount = tracksByArtist[artist.id]?.size ?: 0) }
        .toImmutableList()
}

private fun buildDurationMetaLine(tracks: List<Track>): UiText {
    val totalMinutes = (tracks.sumOf(Track::durationMs) / MS_PER_MINUTE).coerceAtLeast(0L)
    val durationPart: UiText? =
        when {
            totalMinutes >= MINUTES_PER_HOUR ->
                UiText.Resource(
                    I18nRes.string.detail_duration_hours_upper,
                    totalMinutes / MINUTES_PER_HOUR,
                )
            totalMinutes > 0L ->
                UiText.Resource(I18nRes.string.detail_duration_min_upper, totalMinutes)
            else -> null
        }
    return UiText.Joined(
        buildList {
            add(
                UiText.Plural(
                    I18nRes.plurals.detail_song_count_upper,
                    tracks.size,
                    tracks.size,
                ),
            )
            if (durationPart != null) add(durationPart)
        }
            .toImmutableList(),
    )
}

private fun buildAlbumsSummaryLine(albumCount: Int, singlesCount: Int): UiText {
    val parts = buildList {
        if (albumCount > 0) {
            add(UiText.Plural(I18nRes.plurals.detail_album_count_upper, albumCount, albumCount))
        }
        if (singlesCount > 0) {
            add(
                UiText.Plural(
                    I18nRes.plurals.detail_single_and_ep_count_upper,
                    singlesCount,
                    singlesCount,
                ),
            )
        }
    }
    return if (parts.isEmpty()) {
        UiText.Resource(I18nRes.string.detail_no_releases_yet)
    } else {
        UiText.Joined(parts.toImmutableList())
    }
}
