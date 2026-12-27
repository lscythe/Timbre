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

package dev.lscythe.app.timbre.feature.player

import dev.lscythe.app.timbre.core.navigation.AlbumDetailDestination
import dev.lscythe.app.timbre.core.navigation.ArtistDetailDestination
import dev.lscythe.app.timbre.core.navigation.EntryProviderInstaller
import dev.lscythe.app.timbre.core.navigation.HomeRoute
import dev.lscythe.app.timbre.core.navigation.LibraryRoute
import dev.lscythe.app.timbre.core.navigation.LikedSongsDestination
import dev.lscythe.app.timbre.core.navigation.Navigator
import dev.lscythe.app.timbre.core.navigation.PlaylistDetailDestination
import dev.lscythe.app.timbre.core.navigation.RadioDestination
import dev.lscythe.app.timbre.feature.player.nowplaying.NowPlayingRoute

/** Installs the Navigation 3 entry for [NowPlayingRoute] backed by [PlayerViewModel]. */
fun playerEntryProviderInstaller(): EntryProviderInstaller = { navigator ->
    entry<NowPlayingRoute>(clazzContentKey = { NOW_PLAYING_CONTENT_KEY }) {
        NowPlayingRoute(
            onNavigateBack = { navigator.goBack() },
            onNavigateToLibrary = {
                navigator.popNowPlayingIfTop()
                navigator.navigateTopLevel(LibraryRoute)
            },
            onNavigateToHome = {
                navigator.popNowPlayingIfTop()
                navigator.navigateTopLevel(HomeRoute)
            },
            onNavigateToArtist = { artistId ->
                navigator.popNowPlayingIfTop()
                navigator.navigate(ArtistDetailDestination(artistId.value))
            },
            onNavigateToAlbum = { albumId ->
                navigator.popNowPlayingIfTop()
                navigator.navigate(AlbumDetailDestination(albumId.value))
            },
            onNavigateToPlaylist = { playlistId ->
                navigator.popNowPlayingIfTop()
                navigator.navigate(PlaylistDetailDestination(playlistId.value))
            },
            onNavigateToLikedSongs = {
                navigator.popNowPlayingIfTop()
                navigator.navigate(LikedSongsDestination)
            },
            onNavigateToRadio = {
                navigator.popNowPlayingIfTop()
                navigator.navigate(RadioDestination)
            },
        )
    }
}

private fun Navigator.popNowPlayingIfTop() {
    if (state.currentBackStack.lastOrNull() == NowPlayingRoute) {
        goBack()
    }
}
