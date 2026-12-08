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

package dev.lscythe.app.timbre.core.model

import kotlinx.serialization.Serializable

/** Describes the surface from which the active playback queue was started. */
@Serializable
sealed interface PlaybackOrigin {
    @Serializable data class Playlist(val playlistId: PlaylistId, val name: String) : PlaybackOrigin

    @Serializable data class Album(val albumId: AlbumId, val title: String) : PlaybackOrigin

    @Serializable data class Artist(val artistId: ArtistId, val name: String) : PlaybackOrigin

    @Serializable data object LibrarySongs : PlaybackOrigin

    @Serializable data object LikedSongs : PlaybackOrigin

    @Serializable data object QuickPicks : PlaybackOrigin

    @Serializable data class Search(val query: String) : PlaybackOrigin

    @Serializable data class Autoplay(val reason: String = DEFAULT_AUTOPLAY_REASON) : PlaybackOrigin

    companion object {
        const val DEFAULT_AUTOPLAY_REASON: String = "Same mood"
    }
}
