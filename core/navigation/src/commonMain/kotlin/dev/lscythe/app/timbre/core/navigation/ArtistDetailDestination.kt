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

const val ARTIST_DETAIL_CONTENT_KEY_PREFIX: String = "artist_detail:"

const val ARTIST_SONGS_CONTENT_KEY_PREFIX: String = "artist_songs:"

const val ARTIST_ALBUMS_CONTENT_KEY_PREFIX: String = "artist_albums:"

@Serializable data class ArtistDetailDestination(val artistId: String) : NavKey

@Serializable data class ArtistSongsDestination(val artistId: String) : NavKey

@Serializable data class ArtistAlbumsDestination(val artistId: String) : NavKey
