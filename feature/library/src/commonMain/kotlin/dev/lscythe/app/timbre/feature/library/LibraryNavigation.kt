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

import dev.lscythe.app.timbre.core.navigation.AlbumDetailDestination
import dev.lscythe.app.timbre.core.navigation.ArtistDetailDestination
import dev.lscythe.app.timbre.core.navigation.EntryProviderInstaller
import dev.lscythe.app.timbre.core.navigation.LibraryAllAlbumsDestination
import dev.lscythe.app.timbre.core.navigation.LibraryAllArtistsDestination
import dev.lscythe.app.timbre.core.navigation.LibraryAllSongsDestination
import dev.lscythe.app.timbre.core.navigation.LibraryRoute as LibraryDestination
import dev.lscythe.app.timbre.core.navigation.LikedSongsDestination
import dev.lscythe.app.timbre.core.navigation.PlaylistDetailDestination
import dev.lscythe.app.timbre.core.navigation.rememberSharedTransitionHost

fun libraryEntryProviderInstaller(): EntryProviderInstaller = { navigator ->
    entry<LibraryDestination> {
        LibraryRoute(
            sharedTransitionHost = rememberSharedTransitionHost(navigator),
            onOpenArtist = { artist ->
                navigator.navigate(ArtistDetailDestination(artist.id.value))
            },
            onOpenAlbum = { album -> navigator.navigate(AlbumDetailDestination(album.id.value)) },
            onOpenPlaylist = { playlist ->
                navigator.navigate(PlaylistDetailDestination(playlist.id.value))
            },
            onOpenLikedSongs = { navigator.navigate(LikedSongsDestination) },
            onOpenAllSongs = { navigator.navigate(LibraryAllSongsDestination) },
            onOpenAllAlbums = { navigator.navigate(LibraryAllAlbumsDestination) },
            onOpenAllArtists = { navigator.navigate(LibraryAllArtistsDestination) },
            onOpenArtistById = { artistId ->
                navigator.navigate(ArtistDetailDestination(artistId.value))
            },
            onOpenAlbumById = { albumId ->
                navigator.navigate(AlbumDetailDestination(albumId.value))
            },
        )
    }
}
