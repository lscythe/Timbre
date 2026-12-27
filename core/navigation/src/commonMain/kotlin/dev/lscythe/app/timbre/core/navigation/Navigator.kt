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

package dev.lscythe.app.timbre.core.navigation

import androidx.compose.animation.SharedTransitionScope
import androidx.navigation3.runtime.NavKey

class Navigator(
    val state: NavigationState,
    val sharedTransitionScope: SharedTransitionScope? = null,
) {
    fun navigate(route: NavKey) {
        if (route is TopLevelRoute && route in state.backStacks) {
            navigateTopLevel(route)
        } else {
            state.activeSharedArtworkKey = sharedArtworkKeyFor(route)
            state.currentBackStack.add(route)
        }
    }

    fun setPlayerOverlaySuppressed(isSuppressed: Boolean) {
        state.isPlayerOverlaySuppressed = isSuppressed
    }

    fun setDarkStatusBarOverride(isDark: Boolean) {
        state.isDarkStatusBarOverride = isDark
    }

    fun navigateTopLevel(route: TopLevelRoute) {
        require(route in state.backStacks) { "Unknown top-level route: $route" }
        state.activeSharedArtworkKey = null
        if (route == state.currentTopLevelRoute) {
            val stack = state.currentBackStack
            while (stack.size > 1) {
                stack.removeLastOrNull()
            }
        } else {
            state.currentTopLevelRoute = route
        }
    }

    fun goBack(): Boolean {
        val currentStack = state.currentBackStack
        return when {
            currentStack.size > 1 -> {
                state.activeSharedArtworkKey = currentStack.lastOrNull()?.let(::sharedArtworkKeyFor)
                currentStack.removeLastOrNull()
                true
            }
            state.currentTopLevelRoute != state.startRoute -> {
                state.activeSharedArtworkKey = null
                state.currentTopLevelRoute = state.startRoute
                true
            }
            else -> {
                false
            }
        }
    }
}

private fun sharedArtworkKeyFor(route: NavKey): String? =
    when (route) {
        is ArtistDetailDestination -> artistSharedArtworkKey(route.artistId)
        is AlbumDetailDestination -> albumSharedArtworkKey(route.albumId)
        is PlaylistDetailDestination -> playlistSharedArtworkKey(route.playlistId)
        is SearchDestination -> SEARCH_BAR_SHARED_KEY
        else -> null
    }
