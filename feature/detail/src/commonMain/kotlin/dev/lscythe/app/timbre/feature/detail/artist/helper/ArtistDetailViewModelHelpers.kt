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

package dev.lscythe.app.timbre.feature.detail.artist.helper

import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.detail_artist_genre_map_local_collection
import dev.lscythe.app.timbre.core.i18n.detail_in_your_library_upper
import dev.lscythe.app.timbre.core.i18n.detail_release_count_upper
import dev.lscythe.app.timbre.core.i18n.detail_release_single_title_case
import dev.lscythe.app.timbre.core.i18n.detail_song_count_upper
import dev.lscythe.app.timbre.core.model.Album
import dev.lscythe.app.timbre.core.model.Artist
import dev.lscythe.app.timbre.core.model.ArtistId
import dev.lscythe.app.timbre.core.model.PlayEvent
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.ui.model.ArtistUi
import dev.lscythe.app.timbre.core.ui.model.toUi
import dev.lscythe.app.timbre.feature.detail.artist.ArtistDetailUiState
import dev.lscythe.app.timbre.feature.detail.artist.ArtistPopularTrackUi
import dev.lscythe.app.timbre.feature.detail.artist.DiscographyFilter
import dev.lscythe.app.timbre.feature.detail.common.ArtistReleaseKind
import dev.lscythe.app.timbre.feature.detail.common.ArtistReleaseUi
import dev.lscythe.app.timbre.feature.detail.common.formatCompactCount
import dev.lscythe.app.timbre.feature.detail.common.labelRes
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList

private const val MAX_HERO_GENRES = 2
private const val POPULAR_PREVIEW_LIMIT = 5
private const val DISCOGRAPHY_PREVIEW_LIMIT = 6
private const val SINGLE_MAX_TRACKS = 2
private const val EP_MAX_TRACKS = 5
private const val RELATED_ARTISTS_LIMIT = 8

internal data class ArtistCatalogSnapshot(
    val artistId: ArtistId,
    val artists: List<Artist>,
    val allTracks: List<Track>,
    val allAlbums: List<Album>,
    val playEvents: List<PlayEvent>,
    val discographyFilter: DiscographyFilter,
    val isFollowing: Boolean,
    val currentlyPlayingTrackId: TrackId?,
    val isPlaybackActive: Boolean,
)

internal fun buildArtistDetailUiState(snapshot: ArtistCatalogSnapshot): ArtistDetailUiState {
    val artist =
        snapshot.artists.firstOrNull { item -> item.id == snapshot.artistId }
            ?: return ArtistDetailUiState(
                artistId = snapshot.artistId,
                isFound = false,
                isLoading = false,
            )

    val artistTracks =
        snapshot.allTracks.filter { track ->
            snapshot.artistId in track.artistIds ||
                track.artistDisplayName.equals(artist.name, ignoreCase = true)
        }
    val playCountByTrack = snapshot.playEvents.groupingBy(PlayEvent::trackId).eachCount()
    val sortedTracks = sortPopularArtistTracks(artistTracks, playCountByTrack)
    val releases = buildArtistReleases(artist.id, artistTracks, snapshot.allAlbums)
    val genres = extractArtistGenres(artistTracks)
    val totalPlays = artistTracks.sumOf { track -> playCountByTrack[track.id] ?: 0 }
    val isPlayingThisArtist =
        snapshot.isPlaybackActive &&
            snapshot.currentlyPlayingTrackId != null &&
            artistTracks.any { track -> track.id == snapshot.currentlyPlayingTrackId }

    val filteredReleases = filterDiscography(releases, snapshot.discographyFilter)

    return ArtistDetailUiState(
        artistId = artist.id,
        artistName = artist.name,
        artworkUri = artist.artworkUri,
        heroMetaLine = buildHeroMetaLine(genres, artistTracks.size, releases.size),
        collapsedSubtitle = buildCollapsedSubtitle(genres, artistTracks.size),
        isFollowing = snapshot.isFollowing,
        isPlayingThisArtist = isPlayingThisArtist,
        currentlyPlayingTrackId = snapshot.currentlyPlayingTrackId,
        popularTracks = buildPopularTracksUi(sortedTracks, playCountByTrack),
        hasMorePopularSongs = sortedTracks.size > POPULAR_PREVIEW_LIMIT,
        latestRelease = releases.firstOrNull(),
        discographyFilter = snapshot.discographyFilter,
        discography = filteredReleases.take(DISCOGRAPHY_PREVIEW_LIMIT).toImmutableList(),
        hasMoreReleases = filteredReleases.size > DISCOGRAPHY_PREVIEW_LIMIT,
        genreMapClusterLabel =
            genres.firstOrNull()?.uppercase()?.let(UiText::Dynamic)
                ?: UiText.Resource(I18nRes.string.detail_artist_genre_map_local_collection),
        relatedArtists =
            buildRelatedArtists(artist.id, genres, snapshot.artists, snapshot.allTracks),
        biography = buildArtistBiography(artist, artistTracks, releases, genres, totalPlays),
        isFound = true,
        isLoading = false,
    )
}

private fun buildPopularTracksUi(
    sortedTracks: List<Track>,
    playCountByTrack: Map<TrackId, Int>,
): ImmutableList<ArtistPopularTrackUi> =
    sortedTracks
        .take(POPULAR_PREVIEW_LIMIT)
        .mapIndexed { index, track ->
            val plays = playCountByTrack[track.id] ?: 0
            ArtistPopularTrackUi(
                rank = index + 1,
                track = track.toUi(),
                albumSubtitle =
                    track.albumTitle?.takeIf(String::isNotBlank)?.let(UiText::Dynamic)
                        ?: UiText.Resource(I18nRes.string.detail_release_single_title_case),
                formattedPlayCount = if (plays > 0) formatCompactCount(plays) else null,
            )
        }
        .toImmutableList()

internal fun sortPopularArtistTracks(
    tracks: List<Track>,
    playCountByTrack: Map<TrackId, Int>,
): List<Track> =
    tracks.sortedWith(
        compareByDescending<Track> { track -> playCountByTrack[track.id] ?: 0 }
            .thenByDescending(Track::isFavorite)
            .thenByDescending(Track::addedAtEpochMs)
            .thenBy { track -> track.title.lowercase() },
    )

private fun buildArtistReleases(
    artistId: ArtistId,
    artistTracks: List<Track>,
    allAlbums: List<Album>,
): List<ArtistReleaseUi> {
    val albumIdsFromTracks = artistTracks.mapNotNull(Track::albumId).toSet()
    val artistAlbums = allAlbums.filter { album ->
        album.artistId == artistId || album.id in albumIdsFromTracks
    }
    val tracksByAlbum = artistTracks.filter { it.albumId != null }.groupBy(Track::albumId)

    return artistAlbums
        .asSequence()
        .map { album ->
            val albumTracks = tracksByAlbum[album.id].orEmpty()
            val trackCount = albumTracks.size
            val kind = classifyReleaseKind(trackCount)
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
                            trackCount,
                            trackCount,
                        ),
                    )
                }
            val latestAdded = albumTracks.maxOfOrNull(Track::addedAtEpochMs) ?: 0L
            ArtistReleaseUi(
                id = album.id,
                title = album.title,
                kind = kind,
                releaseYear = year,
                metaLine = metaLine,
                artworkUri = album.artworkUri ?: albumTracks.firstOrNull()?.artworkUri,
                trackCount = trackCount,
            ) to latestAdded
        }
        .sortedWith(
            compareByDescending<Pair<ArtistReleaseUi, Long>> { pair ->
                    pair.first.releaseYear ?: Int.MIN_VALUE
                }
                .thenByDescending { pair -> pair.second }
                .thenBy { pair -> pair.first.title.lowercase() },
        )
        .map { pair -> pair.first }
        .toList()
}

private fun classifyReleaseKind(trackCount: Int): ArtistReleaseKind =
    when {
        trackCount <= SINGLE_MAX_TRACKS -> ArtistReleaseKind.SINGLE
        trackCount <= EP_MAX_TRACKS -> ArtistReleaseKind.EP
        else -> ArtistReleaseKind.ALBUM
    }

private fun filterDiscography(
    releases: List<ArtistReleaseUi>,
    filter: DiscographyFilter,
): ImmutableList<ArtistReleaseUi> =
    when (filter) {
        DiscographyFilter.ALL -> releases
        DiscographyFilter.ALBUMS ->
            releases.filter { release -> release.kind == ArtistReleaseKind.ALBUM }
        DiscographyFilter.SINGLES_AND_EPS ->
            releases.filter { release -> release.kind != ArtistReleaseKind.ALBUM }
    }.toImmutableList()

private fun extractArtistGenres(tracks: List<Track>): List<String> =
    tracks
        .asSequence()
        .flatMap { track -> track.genres.asSequence() }
        .map { genre -> genre.primaryGenre.trim() }
        .filter(String::isNotEmpty)
        .groupingBy { genre -> genre.lowercase() }
        .eachCount()
        .entries
        .sortedByDescending { entry -> entry.value }
        .map { entry ->
            tracks
                .flatMap(Track::genres)
                .first { genre -> genre.primaryGenre.trim().equals(entry.key, ignoreCase = true) }
                .primaryGenre
                .trim()
        }

private fun buildHeroMetaLine(
    genres: List<String>,
    songCount: Int,
    releaseCount: Int,
): UiText {
    val parts = buildList {
        genres.take(MAX_HERO_GENRES).forEach { genre -> add(UiText.Dynamic(genre.uppercase())) }
        add(UiText.Plural(I18nRes.plurals.detail_song_count_upper, songCount, songCount))
        if (releaseCount > 0 && size < MAX_HERO_GENRES + 1) {
            add(
                UiText.Plural(
                    I18nRes.plurals.detail_release_count_upper,
                    releaseCount,
                    releaseCount,
                ),
            )
        }
    }
    return UiText.Joined(parts.toImmutableList())
}

private fun buildCollapsedSubtitle(
    genres: List<String>,
    songCount: Int,
): UiText {
    val primaryGenre =
        genres.firstOrNull()?.uppercase()?.let(UiText::Dynamic)
            ?: UiText.Resource(I18nRes.string.detail_in_your_library_upper)
    return UiText.Joined(
        primaryGenre,
        UiText.Plural(I18nRes.plurals.detail_song_count_upper, songCount, songCount),
    )
}

private fun buildRelatedArtists(
    currentArtistId: ArtistId,
    currentGenres: List<String>,
    allArtists: List<Artist>,
    allTracks: List<Track>,
): ImmutableList<ArtistUi> {
    val currentGenreKeys = currentGenres.map { it.lowercase() }.toSet()
    val tracksByArtist =
        buildMap<ArtistId, MutableList<Track>> {
            allTracks.forEach { track ->
                track.artistIds.forEach { artistId ->
                    getOrPut(artistId) { mutableListOf() } += track
                }
            }
        }

    return allArtists
        .asSequence()
        .filter { candidate -> candidate.id != currentArtistId }
        .map { candidate ->
            val candidateTracks = tracksByArtist[candidate.id].orEmpty()
            val overlap =
                candidateTracks
                    .flatMap(Track::genres)
                    .map { genre -> genre.primaryGenre.trim().lowercase() }
                    .count { genreKey -> genreKey in currentGenreKeys }
            val ui = candidate.toUi(trackCount = candidateTracks.size)
            Triple(ui, overlap, candidateTracks.size)
        }
        .sortedWith(
            compareByDescending<Triple<ArtistUi, Int, Int>> { triple -> triple.second }
                .thenByDescending { triple -> triple.third }
                .thenBy { triple -> triple.first.name.lowercase() },
        )
        .take(RELATED_ARTISTS_LIMIT)
        .map { triple -> triple.first }
        .toImmutableList()
}
