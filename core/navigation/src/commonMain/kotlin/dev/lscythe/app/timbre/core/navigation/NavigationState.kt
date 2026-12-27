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

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSerializable
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.savedstate.serialization.SavedStateConfiguration
import kotlinx.collections.immutable.ImmutableList
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.plus

@Stable
class NavigationState(
    val startRoute: TopLevelRoute,
    topLevelRoute: MutableState<TopLevelRoute>,
    val backStacks: Map<TopLevelRoute, NavBackStack<NavKey>>,
) {
    var currentTopLevelRoute: TopLevelRoute by topLevelRoute

    /**
     * Single shared-element artwork key authorized for the active forward/pop navigation edge,
     * preventing unrelated list items (e.g. Fans Also Like or Discography) from animating.
     */
    var activeSharedArtworkKey: String? by mutableStateOf(null)
        internal set

    var isPlayerOverlaySuppressed: Boolean by mutableStateOf(false)
        internal set

    var isDarkStatusBarOverride: Boolean by mutableStateOf(false)
        internal set

    val currentBackStack: NavBackStack<NavKey>
        get() =
            backStacks[currentTopLevelRoute]
                ?: error("Missing back stack for top-level route $currentTopLevelRoute")
}

@Composable
fun rememberNavigationState(
    startRoute: TopLevelRoute = HomeRoute,
    topLevelRoutes: ImmutableList<TopLevelRoute> = TopLevelRoutes,
    additionalSerializers: SerializersModule = SerializersModule {},
): NavigationState {
    val configuration =
        remember(additionalSerializers) {
            SavedStateConfiguration {
                serializersModule = TopLevelRouteSerializersModule + additionalSerializers
            }
        }
    val topLevelRoute =
        rememberSerializable(
            startRoute,
            configuration = configuration,
        ) {
            mutableStateOf(startRoute)
        }
    val backStacks = topLevelRoutes.associateWith { route ->
        rememberNavBackStack(configuration, route)
    }
    return remember(startRoute, topLevelRoutes) {
        NavigationState(
            startRoute = startRoute,
            topLevelRoute = topLevelRoute,
            backStacks = backStacks,
        )
    }
}

/**
 * Decorates every back stack, not only the visible one, so switching tabs keeps each entry's saved
 * state and ViewModels until that entry is popped from its own stack.
 */
@Composable
fun NavigationState.toDecoratedEntries(
    entryProvider: (NavKey) -> NavEntry<NavKey>,
): List<NavEntry<NavKey>> {
    val decoratedEntries = backStacks.mapValues { [route, backStack] ->
        key(route) {
            rememberDecoratedNavEntries(
                backStack = backStack,
                entryDecorators =
                    listOf(
                        rememberSaveableStateHolderNavEntryDecorator(),
                        rememberViewModelStoreNavEntryDecorator(),
                    ),
                entryProvider = entryProvider,
            )
        }
    }
    return decoratedEntries.getValue(currentTopLevelRoute)
}
