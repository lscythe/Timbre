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

package dev.lscythe.app.timbre.feature.search

import dev.lscythe.app.timbre.core.navigation.AlbumDetailDestination
import dev.lscythe.app.timbre.core.navigation.ArtistDetailDestination
import dev.lscythe.app.timbre.core.navigation.EntryProviderInstaller
import dev.lscythe.app.timbre.core.navigation.PlaylistDetailDestination
import dev.lscythe.app.timbre.core.navigation.RadioDestination
import dev.lscythe.app.timbre.core.navigation.SEARCH_CONTENT_KEY_PREFIX
import dev.lscythe.app.timbre.core.navigation.SearchDestination
import dev.lscythe.app.timbre.core.navigation.rememberSharedTransitionHost

/** Registers the dedicated Search destination and wires outbound navigation callbacks. */
fun searchEntryProviderInstaller(): EntryProviderInstaller = { navigator ->
    entry<SearchDestination>(
        clazzContentKey = { SEARCH_CONTENT_KEY_PREFIX },
    ) {
        SearchRoute(
            sharedTransitionHost = rememberSharedTransitionHost(navigator),
            onBack = navigator::goBack,
            onOpenAlbum = { albumId -> navigator.navigate(AlbumDetailDestination(albumId.value)) },
            onOpenArtist = { artistId ->
                navigator.navigate(ArtistDetailDestination(artistId.value))
            },
            onOpenPlaylist = { playlistId ->
                navigator.navigate(PlaylistDetailDestination(playlistId.value))
            },
            onOpenRadio = { navigator.navigate(RadioDestination) },
            onPlayerOverlaySuppressedChange = navigator::setPlayerOverlaySuppressed,
        )
    }
}
