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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSerializable
import androidx.compose.runtime.setValue
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberNavBackStack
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
