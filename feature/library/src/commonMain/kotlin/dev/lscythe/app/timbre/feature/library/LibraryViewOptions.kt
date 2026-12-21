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

import dev.lscythe.app.timbre.domain.library.collection.CollectionSort

private const val DEFAULT_VIEW_KEY = "DEFAULT"

internal fun libraryChipOrNull(name: String): LibraryChip? =
    LibraryChip.entries.firstOrNull { chip -> chip.name == name }

internal fun librarySubChipOrNull(name: String): LibrarySubChip? =
    LibrarySubChip.entries.firstOrNull { subChip -> subChip.name == name }

internal fun libraryLayoutOrDefault(name: String): LibraryLayout =
    LibraryLayout.entries.firstOrNull { layout -> layout.name == name } ?: LibraryLayout.LIST

internal fun LibraryChip?.subChipOptions(): List<LibrarySubChip> =
    when (this) {
        LibraryChip.DOWNLOADS ->
            listOf(LibrarySubChip.PLAYLISTS, LibrarySubChip.SONGS, LibrarySubChip.ALBUMS)
        LibraryChip.DEVICE_FILES ->
            listOf(LibrarySubChip.PLAYLISTS, LibrarySubChip.ALBUMS, LibrarySubChip.ARTISTS)
        null,
        LibraryChip.PLAYLISTS,
        LibraryChip.PODCASTS,
        LibraryChip.SONGS,
        LibraryChip.ALBUMS,
        LibraryChip.ARTISTS -> emptyList()
    }

internal fun LibraryChip?.sortOptions(): List<CollectionSort> =
    when (this) {
        null ->
            listOf(
                CollectionSort.RECENT_ACTIVITY,
                CollectionSort.RECENTLY_SAVED,
                CollectionSort.RECENTLY_PLAYED,
                CollectionSort.TITLE_ASCENDING,
                CollectionSort.TITLE_DESCENDING,
            )
        LibraryChip.PLAYLISTS,
        LibraryChip.DOWNLOADS ->
            listOf(
                CollectionSort.RECENTLY_SAVED,
                CollectionSort.TITLE_ASCENDING,
                CollectionSort.TITLE_DESCENDING,
            )
        LibraryChip.SONGS,
        LibraryChip.ALBUMS,
        LibraryChip.ARTISTS ->
            listOf(
                CollectionSort.RECENTLY_SAVED,
                CollectionSort.RECENTLY_PLAYED,
                CollectionSort.TITLE_ASCENDING,
                CollectionSort.TITLE_DESCENDING,
            )
        LibraryChip.DEVICE_FILES ->
            listOf(
                CollectionSort.RECENTLY_ADDED,
                CollectionSort.TITLE_ASCENDING,
                CollectionSort.TITLE_DESCENDING,
            )
        LibraryChip.PODCASTS -> emptyList()
    }

internal fun LibraryChip?.sortKey(): String = this?.name ?: DEFAULT_VIEW_KEY

internal fun resolveSort(options: List<CollectionSort>, storedName: String?): CollectionSort =
    options.firstOrNull { sort -> sort.name == storedName }
        ?: options.firstOrNull()
        ?: CollectionSort.RECENT_ACTIVITY

internal fun resolveFab(chip: LibraryChip?, subChip: LibrarySubChip?): LibraryFabKind =
    when {
        chip == null || chip == LibraryChip.PLAYLISTS -> LibraryFabKind.NEW
        chip == LibraryChip.SONGS -> LibraryFabKind.SHUFFLE_ALL
        chip == LibraryChip.DEVICE_FILES && subChip == null -> LibraryFabKind.SHUFFLE_ALL
        else -> LibraryFabKind.NONE
    }
