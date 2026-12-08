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

package dev.lscythe.app.timbre.core.ui.model

import androidx.compose.runtime.Immutable
import dev.lscythe.app.timbre.core.model.AlbumId
import dev.lscythe.app.timbre.core.model.ArtistId
import dev.lscythe.app.timbre.core.model.PlaybackOrigin
import dev.lscythe.app.timbre.core.model.PlaylistId

/** Destination action triggered when tapping the Now Playing playback-origin header. */
@Immutable
sealed interface PlaybackOriginAction {
    data class OpenPlaylist(val playlistId: PlaylistId, val name: String) : PlaybackOriginAction

    data class OpenAlbum(val albumId: AlbumId, val title: String) : PlaybackOriginAction

    data class OpenArtist(val artistId: ArtistId, val name: String) : PlaybackOriginAction

    data object OpenLibrarySongs : PlaybackOriginAction

    data object OpenLikedSongs : PlaybackOriginAction

    data object OpenHome : PlaybackOriginAction

    data class OpenSearch(val query: String) : PlaybackOriginAction

    data object OpenUpNext : PlaybackOriginAction
}

/** Compose-stable UI model for the Now Playing header line showing where playback started. */
@Immutable
data class PlaybackOriginUi(
    val headerLabel: String,
    val contentDescription: String,
    val action: PlaybackOriginAction,
)

/** Maps a domain [PlaybackOrigin] to a Compose-stable [PlaybackOriginUi]. */
fun PlaybackOrigin.toUi(): PlaybackOriginUi =
    PlaybackOriginUi(
        headerLabel = toHeaderLabel(),
        contentDescription = toContentDescription(),
        action = toOriginAction(),
    )

private fun PlaybackOrigin.toHeaderLabel(): String =
    when (this) {
        is PlaybackOrigin.Playlist -> "PLAYLIST · ${name.trim().uppercase()}"
        is PlaybackOrigin.Album -> "ALBUM · ${title.trim().uppercase()}"
        is PlaybackOrigin.Artist -> "ARTIST · ${name.trim().uppercase()}"
        PlaybackOrigin.LibrarySongs -> "YOUR LIBRARY · SONGS"
        PlaybackOrigin.LikedSongs -> "YOUR LIBRARY · LIKED SONGS"
        PlaybackOrigin.QuickPicks -> "QUICK PICKS"
        is PlaybackOrigin.Search -> "SEARCH · \"${query.trim().uppercase()}\""
        is PlaybackOrigin.Autoplay ->
            "AUTOPLAY · " +
                reason.trim().ifBlank { PlaybackOrigin.DEFAULT_AUTOPLAY_REASON }.uppercase()
    }

private fun PlaybackOrigin.toContentDescription(): String =
    when (this) {
        is PlaybackOrigin.Playlist -> "Open playlist ${name.trim()}"
        is PlaybackOrigin.Album -> "Open album ${title.trim()}"
        is PlaybackOrigin.Artist -> "Open artist ${name.trim()}"
        PlaybackOrigin.LibrarySongs -> "Open Library Songs"
        PlaybackOrigin.LikedSongs -> "Open Liked Songs"
        PlaybackOrigin.QuickPicks -> "Open Home Quick Picks"
        is PlaybackOrigin.Search -> "Open search for ${query.trim()}"
        is PlaybackOrigin.Autoplay -> "Open Up next queue"
    }

private fun PlaybackOrigin.toOriginAction(): PlaybackOriginAction =
    when (this) {
        is PlaybackOrigin.Playlist -> PlaybackOriginAction.OpenPlaylist(playlistId, name.trim())
        is PlaybackOrigin.Album -> PlaybackOriginAction.OpenAlbum(albumId, title.trim())
        is PlaybackOrigin.Artist -> PlaybackOriginAction.OpenArtist(artistId, name.trim())
        PlaybackOrigin.LibrarySongs -> PlaybackOriginAction.OpenLibrarySongs
        PlaybackOrigin.LikedSongs -> PlaybackOriginAction.OpenLikedSongs
        PlaybackOrigin.QuickPicks -> PlaybackOriginAction.OpenHome
        is PlaybackOrigin.Search -> PlaybackOriginAction.OpenSearch(query.trim())
        is PlaybackOrigin.Autoplay -> PlaybackOriginAction.OpenUpNext
    }
