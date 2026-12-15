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

package dev.lscythe.app.timbre.feature.detail.album.helper

import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.detail_album_released_year
import dev.lscythe.app.timbre.core.i18n.detail_duration_min_upper
import dev.lscythe.app.timbre.core.i18n.detail_local_library_upper
import dev.lscythe.app.timbre.core.i18n.detail_song_count_upper
import dev.lscythe.app.timbre.core.model.Album
import dev.lscythe.app.timbre.core.model.AlbumId
import dev.lscythe.app.timbre.core.model.Artist
import dev.lscythe.app.timbre.core.model.ArtistId
import dev.lscythe.app.timbre.core.model.Playlist
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.ui.model.toUi
import dev.lscythe.app.timbre.feature.detail.album.AlbumDetailUiState
import dev.lscythe.app.timbre.feature.detail.album.AlbumTrackRowUi
import dev.lscythe.app.timbre.feature.detail.common.ArtistReleaseKind
import dev.lscythe.app.timbre.feature.detail.common.ArtistReleaseUi
import dev.lscythe.app.timbre.feature.detail.common.labelRes
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList

private const val MS_PER_MINUTE = 60_000L
private const val SINGLE_TRACK_LIMIT = 2
private const val EP_TRACK_LIMIT = 5
private const val MORE_BY_ARTIST_LIMIT = 8

internal data class AlbumCatalogSnapshot(
    val albumId: AlbumId,
    val allAlbums: List<Album>,
    val allArtists: List<Artist>,
    val allTracks: List<Track>,
    val allPlaylists: List<Playlist>,
    val isBookmarked: Boolean,
    val currentlyPlayingTrackId: TrackId?,
    val localSourceId: SourceId,
)

internal fun buildAlbumDetailUiState(snapshot: AlbumCatalogSnapshot): AlbumDetailUiState {
    val album =
        snapshot.allAlbums.firstOrNull { candidate -> candidate.id == snapshot.albumId }
            ?: return AlbumDetailUiState(
                albumId = snapshot.albumId,
                isFound = false,
                isLoading = false,
            )

    val sortedTracks = sortAlbumTracks(snapshot.allTracks.filter { it.albumId == album.id })
    val resolvedArtist = resolveAlbumArtist(album, sortedTracks, snapshot.allArtists)
    val artistName = resolvedArtist?.name ?: album.artistName
    val releaseYear = album.releaseYear ?: sortedTracks.mapNotNull(Track::releaseYear).maxOrNull()
    val releaseKind = classifyAlbumKind(sortedTracks.size)
    val totalDurationMs = sortedTracks.sumOf(Track::durationMs)
    val primaryGenre = findPrimaryAlbumGenre(sortedTracks)
    val isLocalAlbum = sortedTracks.any { track ->
        track.sources.any { source -> source.sourceId == snapshot.localSourceId }
    }

    return AlbumDetailUiState(
        albumId = album.id,
        title = album.title,
        artworkUri = album.artworkUri,
        artistId = resolvedArtist?.id ?: album.artistId,
        artistName = artistName,
        artistArtworkUri = resolvedArtist?.artworkUri,
        releaseEyebrow = buildReleaseEyebrow(releaseKind, releaseYear),
        heroMetaLine = buildAlbumHeroMetaLine(primaryGenre, sortedTracks.size, totalDurationMs),
        collapsedSubtitle = buildAlbumCollapsedSubtitle(artistName, releaseYear),
        releaseFooterPrimary =
            buildReleaseFooterPrimary(releaseYear, sortedTracks.size, totalDurationMs),
        releaseFooterSecondary = formatReleaseFooterSecondary(isLocalAlbum, artistName),
        isBookmarked = snapshot.isBookmarked,
        isLocalAlbum = isLocalAlbum,
        currentlyPlayingTrackId = snapshot.currentlyPlayingTrackId,
        tracks = buildAlbumTrackRows(sortedTracks),
        moreByArtist =
            buildMoreByArtistReleases(
                currentAlbumId = album.id,
                artistId = resolvedArtist?.id ?: album.artistId,
                artistName = artistName,
                allAlbums = snapshot.allAlbums,
                allTracks = snapshot.allTracks,
            ),
        playlists = snapshot.allPlaylists.map(Playlist::toUi).toImmutableList(),
        isFound = true,
        isLoading = false,
    )
}

internal fun sortAlbumTracks(tracks: List<Track>): List<Track> =
    tracks.sortedWith(
        compareBy<Track> { track -> track.discNumber ?: 0 }
            .thenBy { track -> track.trackNumber ?: Int.MAX_VALUE }
            .thenBy { track -> track.title.lowercase() },
    )

private fun resolveAlbumArtist(
    album: Album,
    tracks: List<Track>,
    allArtists: List<Artist>,
): Artist? {
    val targetArtistId = album.artistId ?: tracks.firstOrNull()?.artistIds?.firstOrNull()
    return allArtists.firstOrNull { artist -> artist.id == targetArtistId }
        ?: allArtists.firstOrNull { artist ->
            artist.name.equals(album.artistName, ignoreCase = true)
        }
}

private fun classifyAlbumKind(trackCount: Int): ArtistReleaseKind =
    when {
        trackCount <= SINGLE_TRACK_LIMIT -> ArtistReleaseKind.SINGLE
        trackCount <= EP_TRACK_LIMIT -> ArtistReleaseKind.EP
        else -> ArtistReleaseKind.ALBUM
    }

private fun findPrimaryAlbumGenre(tracks: List<Track>): String? =
    tracks
        .asSequence()
        .flatMap { track -> track.genres.asSequence() }
        .map { genre -> genre.primaryGenre.trim() }
        .filter(String::isNotEmpty)
        .groupingBy { genre -> genre.lowercase() }
        .eachCount()
        .maxByOrNull { entry -> entry.value }
        ?.key
        ?.uppercase()

private fun buildReleaseEyebrow(
    kind: ArtistReleaseKind,
    releaseYear: Int?,
): UiText =
    if (releaseYear != null) {
        UiText.Joined(UiText.Resource(kind.labelRes()), UiText.Dynamic(releaseYear.toString()))
    } else {
        UiText.Resource(kind.labelRes())
    }

private fun buildAlbumHeroMetaLine(
    primaryGenre: String?,
    trackCount: Int,
    totalDurationMs: Long,
): UiText {
    val totalMinutes =
        (totalDurationMs / MS_PER_MINUTE).coerceAtLeast(if (trackCount > 0) 1L else 0L)
    val parts = buildList {
        if (primaryGenre != null) add(UiText.Dynamic(primaryGenre))
        add(UiText.Plural(I18nRes.plurals.detail_song_count_upper, trackCount, trackCount))
        if (totalMinutes > 0L) {
            add(UiText.Resource(I18nRes.string.detail_duration_min_upper, totalMinutes))
        }
    }
    return UiText.Joined(parts.toImmutableList())
}

private fun buildAlbumCollapsedSubtitle(
    artistName: String,
    releaseYear: Int?,
): String =
    if (releaseYear != null) {
        "${artistName.uppercase()} · $releaseYear"
    } else {
        artistName.uppercase()
    }

private fun buildReleaseFooterPrimary(
    releaseYear: Int?,
    trackCount: Int,
    totalDurationMs: Long,
): UiText {
    val totalMinutes =
        (totalDurationMs / MS_PER_MINUTE).coerceAtLeast(if (trackCount > 0) 1L else 0L)
    val parts = buildList {
        if (releaseYear != null) {
            add(UiText.Resource(I18nRes.string.detail_album_released_year, releaseYear))
        }
        add(UiText.Plural(I18nRes.plurals.detail_song_count_upper, trackCount, trackCount))
        add(UiText.Resource(I18nRes.string.detail_duration_min_upper, totalMinutes))
    }
    return UiText.Joined(parts.toImmutableList())
}

private fun formatReleaseFooterSecondary(
    isLocalAlbum: Boolean,
    artistName: String,
): UiText =
    if (isLocalAlbum) {
        UiText.Joined(
            UiText.Resource(I18nRes.string.detail_local_library_upper),
            UiText.Dynamic(artistName.uppercase()),
        )
    } else {
        UiText.Dynamic(artistName.uppercase())
    }

private fun buildAlbumTrackRows(tracks: List<Track>): ImmutableList<AlbumTrackRowUi> =
    tracks
        .mapIndexed { index, track ->
            val fallbackNumber = index + 1
            AlbumTrackRowUi(
                displayNumber = track.trackNumber?.takeIf { it > 0 } ?: fallbackNumber,
                track = track.toUi(),
            )
        }
        .toImmutableList()

private fun buildMoreByArtistReleases(
    currentAlbumId: AlbumId,
    artistId: ArtistId?,
    artistName: String,
    allAlbums: List<Album>,
    allTracks: List<Track>,
): ImmutableList<ArtistReleaseUi> {
    val tracksByAlbum = allTracks.filter { it.albumId != null }.groupBy(Track::albumId)
    return allAlbums
        .asSequence()
        .filter { album ->
            val isSameArtist =
                artistId != null && album.artistId == artistId ||
                    album.artistName.equals(artistName, ignoreCase = true)
            album.id != currentAlbumId && isSameArtist
        }
        .map { album ->
            val albumTracks = tracksByAlbum[album.id].orEmpty()
            val kind = classifyAlbumKind(albumTracks.size)
            val year = album.releaseYear ?: albumTracks.mapNotNull(Track::releaseYear).maxOrNull()
            val metaLine =
                if (year != null) {
                    UiText.Joined(
                        UiText.Resource(kind.labelRes()),
                        UiText.Dynamic(year.toString()),
                    )
                } else {
                    UiText.Joined(
                        UiText.Resource(kind.labelRes()),
                        UiText.Plural(
                            I18nRes.plurals.detail_song_count_upper,
                            albumTracks.size,
                            albumTracks.size,
                        ),
                    )
                }
            ArtistReleaseUi(
                id = album.id,
                title = album.title,
                kind = kind,
                releaseYear = year,
                metaLine = metaLine,
                artworkUri = album.artworkUri,
                trackCount = albumTracks.size,
            )
        }
        .sortedWith(
            compareByDescending<ArtistReleaseUi> { release -> release.releaseYear ?: Int.MIN_VALUE }
                .thenBy { release -> release.title.lowercase() },
        )
        .take(MORE_BY_ARTIST_LIMIT)
        .toImmutableList()
}
