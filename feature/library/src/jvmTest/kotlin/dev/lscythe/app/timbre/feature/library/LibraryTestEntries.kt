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

import dev.lscythe.app.timbre.core.model.Album
import dev.lscythe.app.timbre.core.model.AlbumId
import dev.lscythe.app.timbre.core.model.Artist
import dev.lscythe.app.timbre.core.model.ArtistId
import dev.lscythe.app.timbre.core.model.Playlist
import dev.lscythe.app.timbre.core.model.PlaylistId
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.domain.library.collection.CollectionEntry

internal val Liked =
    CollectionEntry.LikedSongs(trackCount = 2, savedAtEpochMs = 100L, lastPlayedAtEpochMs = null)
internal val PopPlaylist = playlistEntry(id = "pop", name = "Pop", savedAt = 300L)
internal val ChillPlaylist =
    playlistEntry(id = "chill", name = "Chill", savedAt = 100L, playedAt = 500L)
internal val DivenireAlbum =
    CollectionEntry.AlbumEntry(
        album =
            Album(
                id = AlbumId("divenire"),
                title = "Divenire",
                artistName = "Ludovico Einaudi",
            ),
        trackCount = 1,
        savedAtEpochMs = 200L,
        lastPlayedAtEpochMs = null,
        addedAtEpochMs = null,
    )
internal val RichterArtist =
    CollectionEntry.ArtistEntry(
        artist = Artist(id = ArtistId("richter"), name = "Max Richter"),
        trackCount = 1,
        savedAtEpochMs = 400L,
        lastPlayedAtEpochMs = null,
        addedAtEpochMs = null,
    )

internal fun playlistEntry(
    id: String,
    name: String,
    savedAt: Long,
    playedAt: Long? = null,
) =
    CollectionEntry.PlaylistEntry(
        playlist = Playlist(id = PlaylistId(id), name = name),
        trackCount = 3,
        savedAtEpochMs = savedAt,
        lastPlayedAtEpochMs = playedAt,
        addedAtEpochMs = null,
    )

internal fun trackEntry(track: Track, savedAt: Long) =
    CollectionEntry.TrackEntry(track = track, savedAtEpochMs = savedAt, lastPlayedAtEpochMs = null)

internal fun savedCollection() =
    listOf(Liked, PopPlaylist, ChillPlaylist, DivenireAlbum, RichterArtist)

internal fun LibraryUiState.keys(): List<String> = items.map { item -> item.key }
