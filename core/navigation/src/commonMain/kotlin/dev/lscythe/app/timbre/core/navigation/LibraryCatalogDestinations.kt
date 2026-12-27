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

package dev.lscythe.app.timbre.core.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

const val LIBRARY_ALL_SONGS_CONTENT_KEY_PREFIX: String = "library_all_songs"

const val LIBRARY_ALL_ALBUMS_CONTENT_KEY_PREFIX: String = "library_all_albums"

const val LIBRARY_ALL_ARTISTS_CONTENT_KEY_PREFIX: String = "library_all_artists"

const val LIBRARY_HISTORY_CONTENT_KEY_PREFIX: String = "library_history"

@Serializable data object LibraryAllSongsDestination : NavKey

@Serializable data object LibraryAllAlbumsDestination : NavKey

@Serializable data object LibraryAllArtistsDestination : NavKey

@Serializable data object LibraryHistoryDestination : NavKey
