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

package dev.lscythe.app.timbre.core.ui.state

import androidx.appstate.statestore.StateStoreKey
import androidx.compose.runtime.Immutable
import dev.lscythe.app.timbre.core.model.AlbumId
import dev.lscythe.app.timbre.core.model.ArtistId

/**
 * Cross-feature navigation intent applied by the Library destination when returning from Now
 * Playing's playback-origin header.
 */
@Immutable
sealed interface LibraryOriginJump {
    data object Songs : LibraryOriginJump

    data object LikedSongs : LibraryOriginJump

    data class Album(val albumId: AlbumId, val title: String) : LibraryOriginJump

    data class Artist(val artistId: ArtistId, val name: String) : LibraryOriginJump

    data class Search(val query: String) : LibraryOriginJump
}

/**
 * Transient in-memory [StateStoreKey] carrying a pending [LibraryOriginJump] across feature
 * boundaries without coupling feature modules directly.
 */
object LibraryOriginJumpKey : StateStoreKey<LibraryOriginJump?>(null)
