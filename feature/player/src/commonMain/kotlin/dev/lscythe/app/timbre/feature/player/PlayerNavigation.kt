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

import dev.lscythe.app.timbre.core.navigation.EntryProviderInstaller
import dev.lscythe.app.timbre.core.navigation.HomeRoute
import dev.lscythe.app.timbre.core.navigation.LibraryRoute

/** Installs the Navigation 3 entry for [NowPlayingRoute] backed by [PlayerViewModel]. */
fun playerEntryProviderInstaller(): EntryProviderInstaller = { navigator ->
    entry<NowPlayingRoute>(clazzContentKey = { NOW_PLAYING_CONTENT_KEY }) {
        NowPlayingRoute(
            onNavigateBack = { navigator.goBack() },
            onNavigateToLibrary = {
                if (navigator.state.currentBackStack.lastOrNull() == NowPlayingRoute) {
                    navigator.goBack()
                }
                navigator.navigateTopLevel(LibraryRoute)
            },
            onNavigateToHome = {
                if (navigator.state.currentBackStack.lastOrNull() == NowPlayingRoute) {
                    navigator.goBack()
                }
                navigator.navigateTopLevel(HomeRoute)
            },
        )
    }
}
