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

package dev.lscythe.app.timbre.feature.home

import dev.lscythe.app.timbre.core.navigation.AlbumDetailDestination
import dev.lscythe.app.timbre.core.navigation.ArtistDetailDestination
import dev.lscythe.app.timbre.core.navigation.EntryProviderInstaller
import dev.lscythe.app.timbre.core.navigation.HomeRoute as HomeDestination
import dev.lscythe.app.timbre.core.navigation.LibraryAllAlbumsDestination
import dev.lscythe.app.timbre.core.navigation.LibraryAllArtistsDestination
import dev.lscythe.app.timbre.core.navigation.LibraryRoute as LibraryDestination
import dev.lscythe.app.timbre.core.navigation.LikedSongsDestination
import dev.lscythe.app.timbre.core.navigation.PlaylistDetailDestination
import dev.lscythe.app.timbre.core.navigation.RadioDestination
import dev.lscythe.app.timbre.core.navigation.SearchDestination
import dev.lscythe.app.timbre.core.navigation.SettingsRoute as SettingsDestination
import dev.lscythe.app.timbre.core.navigation.rememberSharedTransitionHost

/** Registers the Home top-level destination and wires outbound navigation callbacks. */
fun homeEntryProviderInstaller(): EntryProviderInstaller = { navigator ->
    entry<HomeDestination> {
        HomeRoute(
            sharedTransitionHost = rememberSharedTransitionHost(navigator),
            onOpenLikedSongs = { navigator.navigate(LikedSongsDestination) },
            onOpenPlaylist = { playlist ->
                navigator.navigate(PlaylistDetailDestination(playlist.id.value))
            },
            onOpenPlaylistById = { playlistId ->
                navigator.navigate(PlaylistDetailDestination(playlistId.value))
            },
            onOpenAlbum = { album -> navigator.navigate(AlbumDetailDestination(album.id.value)) },
            onOpenArtist = { artist ->
                navigator.navigate(ArtistDetailDestination(artist.id.value))
            },
            onOpenAlbumById = { albumId ->
                navigator.navigate(AlbumDetailDestination(albumId.value))
            },
            onOpenArtistById = { artistId ->
                navigator.navigate(ArtistDetailDestination(artistId.value))
            },
            onOpenAllArtists = { navigator.navigate(LibraryAllArtistsDestination) },
            onOpenAllAlbums = { navigator.navigate(LibraryAllAlbumsDestination) },
            onOpenLibrary = { navigator.navigateTopLevel(LibraryDestination) },
            onOpenSettings = { navigator.navigateTopLevel(SettingsDestination) },
            onOpenSearch = { navigator.navigate(SearchDestination) },
            onOpenRadio = { navigator.navigate(RadioDestination) },
        )
    }
}
