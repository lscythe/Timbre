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

package dev.lscythe.app.timbre.feature.library

import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.ui.model.PlaylistUi
import dev.lscythe.app.timbre.core.ui.model.toUi
import dev.lscythe.app.timbre.domain.library.ScopableSource
import dev.lscythe.app.timbre.domain.library.collection.CollectionEntry
import dev.lscythe.app.timbre.domain.library.collection.sortedFor
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList

internal data class CollectionSnapshot(
    val chip: LibraryChip?,
    val entries: List<CollectionEntry>,
)

internal data class LibraryInputs(
    val chipName: String,
    val subChipName: String,
    val sorts: Map<String, String>,
    val layoutName: String,
    val searchQuery: String,
    val snapshot: CollectionSnapshot?,
    val hasTracksInAnySource: Boolean,
    val playingTrackId: TrackId?,
    val isPlaybackActive: Boolean,
    val isRefreshing: Boolean = false,
    val scopableSources: List<ScopableSource>? = emptyList(),
    val sourceName: String = "",
)

internal class LibraryContent(
    val uiState: LibraryUiState,
    val visibleTracks: List<Track>,
)

internal fun buildLibraryContent(inputs: LibraryInputs): LibraryContent {
    val chip = libraryChipOrNull(inputs.chipName)
    val subChips = chip.subChipOptions()
    val subChip = librarySubChipOrNull(inputs.subChipName)?.takeIf { it in subChips }
    val sortOptions = chip.sortOptions()
    val sort = resolveSort(sortOptions, inputs.sorts[chip.sortKey()])
    val query = inputs.searchQuery.trim()
    val sourceFilter = resolveSourceFilter(chip, inputs.scopableSources, inputs.sourceName)
    val entries = inputs.snapshot?.takeIf { it.chip == chip && sourceFilter.isResolved }?.entries
    val visibleEntries =
        entries
            ?.let { selectEntries(chip, subChip, it) }
            ?.filter { entry -> sourceFilter.includes(entry) && entry.matches(query) }
            ?.sortedFor(sort)
            .orEmpty()
    val uiState =
        LibraryUiState(
            chip = chip,
            subChip = subChip,
            subChips = subChips.toImmutableList(),
            searchQuery = inputs.searchQuery,
            sort = sort,
            sortOptions = sortOptions.toImmutableList(),
            sources = sourceFilter.offered.toImmutableList(),
            selectedSource = sourceFilter.selected,
            layout = libraryLayoutOrDefault(inputs.layoutName),
            items = visibleEntries.map { it.toItem(sourceFilter.badgesFor(it)) }.toImmutableList(),
            isLoading = entries == null,
            isRefreshing = inputs.isRefreshing,
            emptyState =
                resolveEmptyState(
                    chip = chip,
                    subChip = subChip,
                    isEmpty = entries != null && visibleEntries.isEmpty(),
                    hasQuery = query.isNotEmpty(),
                    hasSourceFilter = sourceFilter.selected != null,
                ),
            fab = resolveFab(chip, subChip),
            hasTracksInAnySource = inputs.hasTracksInAnySource,
            currentlyPlayingTrackId = inputs.playingTrackId,
            isPlaybackActive = inputs.isPlaybackActive,
        )
    return LibraryContent(
        uiState = uiState,
        visibleTracks =
            visibleEntries.filterIsInstance<CollectionEntry.TrackEntry>().map { it.track },
    )
}

private fun selectEntries(
    chip: LibraryChip?,
    subChip: LibrarySubChip?,
    entries: List<CollectionEntry>,
): List<CollectionEntry> =
    when (chip) {
        null -> entries.filterNot { entry -> entry is CollectionEntry.TrackEntry }
        LibraryChip.PLAYLISTS ->
            entries.filter { entry ->
                entry is CollectionEntry.LikedSongs || entry is CollectionEntry.PlaylistEntry
            }
        LibraryChip.PODCASTS -> emptyList()
        LibraryChip.SONGS -> entries.filterIsInstance<CollectionEntry.TrackEntry>()
        LibraryChip.ALBUMS -> entries.filterIsInstance<CollectionEntry.AlbumEntry>()
        LibraryChip.ARTISTS -> entries.filterIsInstance<CollectionEntry.ArtistEntry>()
        LibraryChip.DOWNLOADS -> entries.filter { entry -> entry.matchesDownloadsSubChip(subChip) }
        LibraryChip.DEVICE_FILES -> entries.filter { entry -> entry.matchesDeviceSubChip(subChip) }
    }

private fun CollectionEntry.matchesDownloadsSubChip(subChip: LibrarySubChip?): Boolean =
    when (subChip) {
        null -> true
        LibrarySubChip.PLAYLISTS -> this is CollectionEntry.PlaylistEntry
        LibrarySubChip.SONGS -> this is CollectionEntry.TrackEntry
        LibrarySubChip.ALBUMS -> this is CollectionEntry.AlbumEntry
        LibrarySubChip.ARTISTS -> false
    }

private fun CollectionEntry.matchesDeviceSubChip(subChip: LibrarySubChip?): Boolean =
    when (subChip) {
        null -> this is CollectionEntry.TrackEntry
        LibrarySubChip.ALBUMS -> this is CollectionEntry.AlbumEntry
        LibrarySubChip.ARTISTS -> this is CollectionEntry.ArtistEntry
        LibrarySubChip.PLAYLISTS,
        LibrarySubChip.SONGS -> false
    }

private fun CollectionEntry.matches(query: String): Boolean =
    query.isEmpty() ||
        title.contains(query, ignoreCase = true) ||
        artistName()?.contains(query, ignoreCase = true) == true

private fun CollectionEntry.artistName(): String? =
    when (this) {
        is CollectionEntry.TrackEntry -> track.artistDisplayName
        is CollectionEntry.AlbumEntry -> album.artistName
        is CollectionEntry.LikedSongs,
        is CollectionEntry.PlaylistEntry,
        is CollectionEntry.ArtistEntry -> null
    }

private fun CollectionEntry.toItem(badges: ImmutableList<UiText>): LibraryItemUi =
    when (this) {
        is CollectionEntry.LikedSongs -> LibraryItemUi.LikedSongs(trackCount, badges)
        is CollectionEntry.PlaylistEntry ->
            LibraryItemUi.Playlist(playlist.toUi().withSongCount(trackCount), badges)
        is CollectionEntry.AlbumEntry ->
            LibraryItemUi.Album(album.toUi(trackCount = trackCount), badges)
        is CollectionEntry.ArtistEntry ->
            LibraryItemUi.Artist(artist.toUi(trackCount = trackCount), badges)
        is CollectionEntry.TrackEntry -> LibraryItemUi.Track(track.toUi(), badges)
    }

private fun PlaylistUi.withSongCount(count: Int): PlaylistUi = copy(songCount = count)

private fun resolveEmptyState(
    chip: LibraryChip?,
    subChip: LibrarySubChip?,
    isEmpty: Boolean,
    hasQuery: Boolean,
    hasSourceFilter: Boolean,
): LibraryEmptyState? =
    when {
        chip == LibraryChip.PODCASTS -> LibraryEmptyState.PODCASTS
        !isEmpty -> null
        chip == LibraryChip.DEVICE_FILES && subChip == LibrarySubChip.PLAYLISTS ->
            LibraryEmptyState.NO_DEVICE_PLAYLISTS
        hasQuery -> LibraryEmptyState.NO_MATCHES
        hasSourceFilter -> LibraryEmptyState.NOTHING_FROM_SOURCE
        chip == LibraryChip.DOWNLOADS -> LibraryEmptyState.NO_DOWNLOADS
        chip == LibraryChip.DEVICE_FILES -> LibraryEmptyState.NO_DEVICE_FILES
        else -> LibraryEmptyState.NOTHING_SAVED
    }
