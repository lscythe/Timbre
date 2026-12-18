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

package dev.lscythe.app.timbre.feature.detail.playlist.helper

import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.detail_duration_min_upper
import dev.lscythe.app.timbre.core.i18n.detail_playlist_eyebrow_by_you
import dev.lscythe.app.timbre.core.i18n.detail_playlist_eyebrow_smart
import dev.lscythe.app.timbre.core.i18n.detail_song_count_upper
import dev.lscythe.app.timbre.core.model.Playlist
import dev.lscythe.app.timbre.core.model.PlaylistId
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.ui.model.toUi
import dev.lscythe.app.timbre.domain.library.curation.isDailyMixPlaylistId
import dev.lscythe.app.timbre.feature.detail.playlist.PlaylistDetailUiState
import dev.lscythe.app.timbre.feature.detail.playlist.PlaylistSortOrder
import dev.lscythe.app.timbre.feature.detail.playlist.PlaylistTrackRowUi
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableSet

private const val MS_PER_MINUTE = 60_000L

internal data class PlaylistCatalogSnapshot(
    val playlistId: PlaylistId,
    val allPlaylists: List<Playlist>,
    val allTracks: List<Track>,
    val selectedSubgenre: String?,
    val sortOrder: PlaylistSortOrder,
    val searchQuery: String,
    val currentlyPlayingTrackId: TrackId?,
    val localSourceId: SourceId,
)

internal fun resolvePlaylistTracks(
    playlist: Playlist,
    allTracks: List<Track>,
): List<Track> {
    if (playlist.trackIds.isEmpty()) return emptyList()
    val tracksById = allTracks.associateBy(Track::id)
    return playlist.trackIds.mapNotNull(tracksById::get)
}

internal fun filterAndSortPlaylistTracks(
    playlistTracks: List<Track>,
    selectedSubgenre: String?,
    searchQuery: String,
    sortOrder: PlaylistSortOrder,
): List<Track> {
    val trimmedQuery = searchQuery.trim()
    val filtered = playlistTracks.filter { track ->
        val isGenreMatch =
            selectedSubgenre == null ||
                trackGenreTags(track).any { tag ->
                    tag.equals(selectedSubgenre, ignoreCase = true)
                }
        val isQueryMatch =
            trimmedQuery.isEmpty() ||
                track.title.contains(trimmedQuery, ignoreCase = true) ||
                track.artistDisplayName.contains(trimmedQuery, ignoreCase = true) ||
                track.albumTitle?.contains(trimmedQuery, ignoreCase = true) == true ||
                trackGenreTags(track).any { it.contains(trimmedQuery, ignoreCase = true) }
        isGenreMatch && isQueryMatch
    }
    return when (sortOrder) {
        PlaylistSortOrder.CUSTOM_ORDER -> filtered
        PlaylistSortOrder.TITLE_AZ -> filtered.sortedBy { it.title.lowercase() }
        PlaylistSortOrder.ARTIST ->
            filtered.sortedWith(
                compareBy<Track> { it.artistDisplayName.lowercase() }
                    .thenBy { it.title.lowercase() },
            )
        PlaylistSortOrder.DURATION -> filtered.sortedByDescending(Track::durationMs)
    }
}

internal fun effectivePlaylistSubgenre(selectedSubgenre: String?, playlistTracks: List<Track>) =
    selectedSubgenre?.takeIf { selected ->
        extractAvailableSubgenres(playlistTracks).any { it.equals(selected, ignoreCase = true) }
    }

internal fun buildPlaylistDetailUiState(snapshot: PlaylistCatalogSnapshot): PlaylistDetailUiState {
    val playlist =
        snapshot.allPlaylists.firstOrNull { candidate -> candidate.id == snapshot.playlistId }
            ?: return PlaylistDetailUiState(
                playlistId = snapshot.playlistId,
                isFound = false,
                isLoading = false,
            )

    val orderedTracks = resolvePlaylistTracks(playlist, snapshot.allTracks)
    val availableSubgenres = extractAvailableSubgenres(orderedTracks)
    val effectiveSubgenre = effectivePlaylistSubgenre(snapshot.selectedSubgenre, orderedTracks)
    val visibleTracks =
        filterAndSortPlaylistTracks(
            playlistTracks = orderedTracks,
            selectedSubgenre = effectiveSubgenre,
            searchQuery = snapshot.searchQuery,
            sortOrder = snapshot.sortOrder,
        )
    val totalDurationMs = orderedTracks.sumOf(Track::durationMs)
    val isLocalOnly = isPlaylistLocalOnly(orderedTracks, snapshot.localSourceId)

    return PlaylistDetailUiState(
        playlistId = playlist.id,
        name = playlist.name,
        description = playlist.description,
        artworkUri = playlist.artworkUri,
        primaryGenre = playlist.primaryGenre,
        subgenre = playlist.subgenre,
        eyebrowLabel = playlistEyebrowLabel(playlist.isSmart),
        heroMetaLine = buildPlaylistHeroMetaLine(playlist, orderedTracks.size, totalDurationMs),
        collapsedSubtitle = buildPlaylistDurationSummary(orderedTracks.size, totalDurationMs),
        availableSubgenres = availableSubgenres,
        selectedSubgenre = effectiveSubgenre,
        sortOrder = snapshot.sortOrder,
        searchQuery = snapshot.searchQuery,
        currentlyPlayingTrackId = snapshot.currentlyPlayingTrackId,
        tracks = buildPlaylistTrackRows(visibleTracks),
        totalTrackCount = orderedTracks.size,
        libraryTracks =
            snapshot.allTracks.sortedBy { it.title.lowercase() }.map(Track::toUi).toImmutableList(),
        playlistTrackIds = playlist.trackIds.toImmutableSet(),
        isLocalOnly = isLocalOnly,
        isEditable = !playlist.isSmart && !isDailyMixPlaylistId(playlist.id),
        isFound = true,
        isLoading = false,
    )
}

private fun playlistEyebrowLabel(isSmart: Boolean): UiText =
    UiText.Resource(
        if (isSmart) {
            I18nRes.string.detail_playlist_eyebrow_smart
        } else {
            I18nRes.string.detail_playlist_eyebrow_by_you
        },
    )

private fun isPlaylistLocalOnly(
    tracks: List<Track>,
    localSourceId: SourceId,
): Boolean =
    tracks.isNotEmpty() &&
        tracks.all { track -> track.sources.any { source -> source.sourceId == localSourceId } }

private fun trackGenreTags(track: Track): List<String> = buildList {
    track.genres.forEach { genre ->
        val sub = genre.subgenre?.trim().orEmpty()
        val primary = genre.primaryGenre.trim()
        if (sub.isNotEmpty()) add(sub)
        if (primary.isNotEmpty()) add(primary)
    }
}

private fun extractAvailableSubgenres(tracks: List<Track>): ImmutableList<String> =
    tracks
        .asSequence()
        .flatMap { track -> trackGenreTags(track).asSequence() }
        .groupingBy { tag -> tag.lowercase() }
        .eachCount()
        .entries
        .sortedByDescending { entry -> entry.value }
        .map { entry -> entry.key.uppercase() }
        .toImmutableList()

private fun buildPlaylistHeroMetaLine(
    playlist: Playlist,
    trackCount: Int,
    totalDurationMs: Long,
): UiText {
    val genreBreadcrumb = buildGenreBreadcrumb(playlist.primaryGenre, playlist.subgenre)
    val countAndDuration = buildPlaylistDurationSummary(trackCount, totalDurationMs)
    return if (genreBreadcrumb != null) {
        UiText.Joined(UiText.Dynamic(genreBreadcrumb), countAndDuration)
    } else {
        countAndDuration
    }
}

private fun buildGenreBreadcrumb(
    primaryGenre: String?,
    subgenre: String?,
): String? {
    val primary = primaryGenre?.trim()?.takeIf(String::isNotEmpty)?.uppercase()
    val sub = subgenre?.trim()?.takeIf(String::isNotEmpty)?.uppercase()
    return when {
        primary != null && sub != null && primary != sub -> "$primary › $sub"
        primary != null -> primary
        sub != null -> sub
        else -> null
    }
}

private fun buildPlaylistDurationSummary(
    trackCount: Int,
    totalDurationMs: Long,
): UiText {
    val songLabel = UiText.Plural(I18nRes.plurals.detail_song_count_upper, trackCount, trackCount)
    val totalMinutes =
        (totalDurationMs / MS_PER_MINUTE).coerceAtLeast(if (trackCount > 0) 1L else 0L)
    return if (totalMinutes > 0L) {
        UiText.Joined(
            songLabel,
            UiText.Resource(I18nRes.string.detail_duration_min_upper, totalMinutes),
        )
    } else {
        songLabel
    }
}

private fun buildPlaylistTrackRows(tracks: List<Track>): ImmutableList<PlaylistTrackRowUi> =
    tracks
        .mapIndexed { index, track ->
            val trackUi = track.toUi()
            val genreTag =
                track.genres.firstOrNull()?.let { genre ->
                    genre.subgenre?.trim()?.takeIf(String::isNotEmpty)
                        ?: genre.primaryGenre.trim().takeIf(String::isNotEmpty)
                }
            val subtitle =
                if (genreTag != null) {
                    "${trackUi.artistDisplayName} · ${genreTag.lowercase()}"
                } else {
                    trackUi.artistDisplayName
                }
            PlaylistTrackRowUi(displayNumber = index + 1, track = trackUi, subtitle = subtitle)
        }
        .toImmutableList()
