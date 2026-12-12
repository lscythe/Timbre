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

package dev.lscythe.app.timbre.feature.detail

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import dev.lscythe.app.timbre.core.model.AlbumId
import dev.lscythe.app.timbre.core.model.ArtistId
import dev.lscythe.app.timbre.core.model.PlaylistId
import dev.lscythe.app.timbre.core.navigation.ALBUM_DETAIL_CONTENT_KEY_PREFIX
import dev.lscythe.app.timbre.core.navigation.ARTIST_ALBUMS_CONTENT_KEY_PREFIX
import dev.lscythe.app.timbre.core.navigation.ARTIST_DETAIL_CONTENT_KEY_PREFIX
import dev.lscythe.app.timbre.core.navigation.ARTIST_SONGS_CONTENT_KEY_PREFIX
import dev.lscythe.app.timbre.core.navigation.AlbumDetailDestination
import dev.lscythe.app.timbre.core.navigation.ArtistAlbumsDestination
import dev.lscythe.app.timbre.core.navigation.ArtistDetailDestination
import dev.lscythe.app.timbre.core.navigation.ArtistSongsDestination
import dev.lscythe.app.timbre.core.navigation.EntryProviderInstaller
import dev.lscythe.app.timbre.core.navigation.LIBRARY_ALL_ALBUMS_CONTENT_KEY_PREFIX
import dev.lscythe.app.timbre.core.navigation.LIBRARY_ALL_ARTISTS_CONTENT_KEY_PREFIX
import dev.lscythe.app.timbre.core.navigation.LIBRARY_ALL_SONGS_CONTENT_KEY_PREFIX
import dev.lscythe.app.timbre.core.navigation.LIKED_SONGS_CONTENT_KEY_PREFIX
import dev.lscythe.app.timbre.core.navigation.LibraryAllAlbumsDestination
import dev.lscythe.app.timbre.core.navigation.LibraryAllArtistsDestination
import dev.lscythe.app.timbre.core.navigation.LibraryAllSongsDestination
import dev.lscythe.app.timbre.core.navigation.LikedSongsDestination
import dev.lscythe.app.timbre.core.navigation.Navigator
import dev.lscythe.app.timbre.core.navigation.PLAYLIST_DETAIL_CONTENT_KEY_PREFIX
import dev.lscythe.app.timbre.core.navigation.PlaylistDetailDestination
import dev.lscythe.app.timbre.core.navigation.rememberSharedTransitionHost
import dev.lscythe.app.timbre.feature.detail.album.AlbumDetailRoute
import dev.lscythe.app.timbre.feature.detail.artist.ArtistDetailRoute
import dev.lscythe.app.timbre.feature.detail.artist.catalog.ArtistAlbumsRoute
import dev.lscythe.app.timbre.feature.detail.artist.catalog.ArtistSongsRoute
import dev.lscythe.app.timbre.feature.detail.library.LibraryAllAlbumsRoute
import dev.lscythe.app.timbre.feature.detail.library.LibraryAllArtistsRoute
import dev.lscythe.app.timbre.feature.detail.library.LibraryAllSongsRoute
import dev.lscythe.app.timbre.feature.detail.liked.LikedSongsRoute
import dev.lscythe.app.timbre.feature.detail.playlist.PlaylistDetailRoute

fun detailEntryProviderInstaller(): EntryProviderInstaller = { navigator ->
    installArtistDetailEntries(navigator)
    installAlbumAndPlaylistEntries(navigator)
    installLibraryCatalogEntries(navigator)
}

private fun EntryProviderScope<NavKey>.installArtistDetailEntries(navigator: Navigator) {
    entry<ArtistDetailDestination>(
        clazzContentKey = { key -> "$ARTIST_DETAIL_CONTENT_KEY_PREFIX${key.artistId}" },
    ) { destination ->
        ArtistDetailRoute(
            artistId = ArtistId(destination.artistId),
            sharedTransitionHost = rememberSharedTransitionHost(navigator),
            onNavigateBack = { navigator.goBack() },
            onOpenArtist = { related ->
                navigator.navigate(ArtistDetailDestination(related.id.value))
            },
            onOpenAlbum = { albumId -> navigator.navigate(AlbumDetailDestination(albumId.value)) },
            onOpenAllSongs = {
                navigator.navigate(ArtistSongsDestination(destination.artistId))
            },
            onOpenAllAlbums = {
                navigator.navigate(ArtistAlbumsDestination(destination.artistId))
            },
        )
    }

    entry<ArtistSongsDestination>(
        clazzContentKey = { key -> "$ARTIST_SONGS_CONTENT_KEY_PREFIX${key.artistId}" },
    ) { destination ->
        ArtistSongsRoute(
            artistId = ArtistId(destination.artistId),
            onNavigateBack = { navigator.goBack() },
            onOpenAlbum = { albumId -> navigator.navigate(AlbumDetailDestination(albumId.value)) },
        )
    }

    entry<ArtistAlbumsDestination>(
        clazzContentKey = { key -> "$ARTIST_ALBUMS_CONTENT_KEY_PREFIX${key.artistId}" },
    ) { destination ->
        ArtistAlbumsRoute(
            artistId = ArtistId(destination.artistId),
            sharedTransitionHost = rememberSharedTransitionHost(navigator),
            onNavigateBack = { navigator.goBack() },
            onOpenAlbum = { albumId -> navigator.navigate(AlbumDetailDestination(albumId.value)) },
        )
    }
}

private fun EntryProviderScope<NavKey>.installAlbumAndPlaylistEntries(navigator: Navigator) {
    entry<AlbumDetailDestination>(
        clazzContentKey = { key -> "$ALBUM_DETAIL_CONTENT_KEY_PREFIX${key.albumId}" },
    ) { destination ->
        AlbumDetailRoute(
            albumId = AlbumId(destination.albumId),
            sharedTransitionHost = rememberSharedTransitionHost(navigator),
            onNavigateBack = { navigator.goBack() },
            onOpenArtist = { artistId ->
                navigator.navigate(ArtistDetailDestination(artistId.value))
            },
            onOpenAlbum = { albumId -> navigator.navigate(AlbumDetailDestination(albumId.value)) },
        )
    }

    entry<PlaylistDetailDestination>(
        clazzContentKey = { key -> "$PLAYLIST_DETAIL_CONTENT_KEY_PREFIX${key.playlistId}" },
    ) { destination ->
        PlaylistDetailRoute(
            playlistId = PlaylistId(destination.playlistId),
            sharedTransitionHost = rememberSharedTransitionHost(navigator),
            onNavigateBack = { navigator.goBack() },
            onOpenAlbum = { albumId -> navigator.navigate(AlbumDetailDestination(albumId.value)) },
            onOpenArtist = { artistId ->
                navigator.navigate(ArtistDetailDestination(artistId.value))
            },
        )
    }

    entry<LikedSongsDestination>(clazzContentKey = { LIKED_SONGS_CONTENT_KEY_PREFIX }) {
        LikedSongsRoute(
            onNavigateBack = { navigator.goBack() },
            onOpenAlbum = { albumId -> navigator.navigate(AlbumDetailDestination(albumId.value)) },
            onOpenArtist = { artistId ->
                navigator.navigate(ArtistDetailDestination(artistId.value))
            },
        )
    }
}

private fun EntryProviderScope<NavKey>.installLibraryCatalogEntries(navigator: Navigator) {
    entry<LibraryAllSongsDestination>(clazzContentKey = { LIBRARY_ALL_SONGS_CONTENT_KEY_PREFIX }) {
        LibraryAllSongsRoute(
            onNavigateBack = { navigator.goBack() },
            onOpenAlbum = { albumId -> navigator.navigate(AlbumDetailDestination(albumId.value)) },
            onOpenArtist = { artistId ->
                navigator.navigate(ArtistDetailDestination(artistId.value))
            },
        )
    }

    entry<LibraryAllAlbumsDestination>(
        clazzContentKey = { LIBRARY_ALL_ALBUMS_CONTENT_KEY_PREFIX },
    ) {
        LibraryAllAlbumsRoute(
            sharedTransitionHost = rememberSharedTransitionHost(navigator),
            onNavigateBack = { navigator.goBack() },
            onOpenAlbum = { albumId -> navigator.navigate(AlbumDetailDestination(albumId.value)) },
        )
    }

    entry<LibraryAllArtistsDestination>(
        clazzContentKey = { LIBRARY_ALL_ARTISTS_CONTENT_KEY_PREFIX },
    ) {
        LibraryAllArtistsRoute(
            sharedTransitionHost = rememberSharedTransitionHost(navigator),
            onNavigateBack = { navigator.goBack() },
            onOpenArtist = { artistId ->
                navigator.navigate(ArtistDetailDestination(artistId.value))
            },
        )
    }
}
