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

package dev.lscythe.app.timbre.feature.library.components

import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.library_chip_albums
import dev.lscythe.app.timbre.core.i18n.library_chip_artists
import dev.lscythe.app.timbre.core.i18n.library_chip_device_files
import dev.lscythe.app.timbre.core.i18n.library_chip_downloads
import dev.lscythe.app.timbre.core.i18n.library_chip_playlists
import dev.lscythe.app.timbre.core.i18n.library_chip_podcasts
import dev.lscythe.app.timbre.core.i18n.library_chip_songs
import dev.lscythe.app.timbre.core.i18n.library_sort_recent_activity
import dev.lscythe.app.timbre.core.i18n.library_sort_recently_added
import dev.lscythe.app.timbre.core.i18n.library_sort_recently_played
import dev.lscythe.app.timbre.core.i18n.library_sort_recently_saved
import dev.lscythe.app.timbre.core.i18n.library_sort_title_ascending
import dev.lscythe.app.timbre.core.i18n.library_sort_title_descending
import dev.lscythe.app.timbre.domain.library.collection.CollectionSort
import dev.lscythe.app.timbre.feature.library.LibraryChip
import dev.lscythe.app.timbre.feature.library.LibrarySubChip
import org.jetbrains.compose.resources.StringResource

internal fun LibraryChip.labelRes(): StringResource =
    when (this) {
        LibraryChip.DOWNLOADS -> I18nRes.string.library_chip_downloads
        LibraryChip.PLAYLISTS -> I18nRes.string.library_chip_playlists
        LibraryChip.PODCASTS -> I18nRes.string.library_chip_podcasts
        LibraryChip.SONGS -> I18nRes.string.library_chip_songs
        LibraryChip.ALBUMS -> I18nRes.string.library_chip_albums
        LibraryChip.ARTISTS -> I18nRes.string.library_chip_artists
        LibraryChip.DEVICE_FILES -> I18nRes.string.library_chip_device_files
    }

internal fun LibrarySubChip.labelRes(): StringResource =
    when (this) {
        LibrarySubChip.PLAYLISTS -> I18nRes.string.library_chip_playlists
        LibrarySubChip.SONGS -> I18nRes.string.library_chip_songs
        LibrarySubChip.ALBUMS -> I18nRes.string.library_chip_albums
        LibrarySubChip.ARTISTS -> I18nRes.string.library_chip_artists
    }

internal fun CollectionSort.labelRes(): StringResource =
    when (this) {
        CollectionSort.RECENT_ACTIVITY -> I18nRes.string.library_sort_recent_activity
        CollectionSort.RECENTLY_SAVED -> I18nRes.string.library_sort_recently_saved
        CollectionSort.RECENTLY_PLAYED -> I18nRes.string.library_sort_recently_played
        CollectionSort.RECENTLY_ADDED -> I18nRes.string.library_sort_recently_added
        CollectionSort.TITLE_ASCENDING -> I18nRes.string.library_sort_title_ascending
        CollectionSort.TITLE_DESCENDING -> I18nRes.string.library_sort_title_descending
    }
