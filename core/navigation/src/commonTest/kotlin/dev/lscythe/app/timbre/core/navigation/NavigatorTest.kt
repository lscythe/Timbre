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

import androidx.compose.runtime.mutableStateOf
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlinx.serialization.Serializable

@Serializable private data class DetailRoute(val id: String) : NavKey

class NavigatorTest :
    FunSpec({
        fun createNavigator(): Navigator {
            val backStacks = TopLevelRoutes.associateWith { NavBackStack<NavKey>(it) }
            val state =
                NavigationState(
                    startRoute = HomeRoute,
                    topLevelRoute = mutableStateOf(HomeRoute),
                    backStacks = backStacks,
                )
            return Navigator(state)
        }

        test("preserves separate back stacks when switching tabs") {
            val navigator = createNavigator()

            navigator.navigate(DetailRoute("album-1"))
            navigator.navigateTopLevel(LibraryRoute)
            navigator.navigate(DetailRoute("playlist-2"))

            navigator.state.currentTopLevelRoute shouldBe LibraryRoute
            navigator.state.backStacks[HomeRoute]
                ?.toList()
                .shouldContainExactly(
                    HomeRoute,
                    DetailRoute("album-1"),
                )
            navigator.state.backStacks[LibraryRoute]
                ?.toList()
                .shouldContainExactly(
                    LibraryRoute,
                    DetailRoute("playlist-2"),
                )
        }

        test("re-selecting active top-level tab pops back to that tab root") {
            val navigator = createNavigator()

            navigator.navigateTopLevel(DiscoverRoute)
            navigator.navigate(DetailRoute("genre-ambient"))
            navigator.navigate(DetailRoute("artist-42"))

            navigator.navigateTopLevel(DiscoverRoute)

            navigator.state.currentBackStack.toList().shouldContainExactly(DiscoverRoute)
        }

        test("goBack pops child, then returns to HomeRoute, then returns false at start root") {
            val navigator = createNavigator()

            navigator.navigateTopLevel(SettingsRoute)
            navigator.navigate(DetailRoute("audio-quality"))

            navigator.goBack() shouldBe true
            navigator.state.currentTopLevelRoute shouldBe SettingsRoute
            navigator.state.currentBackStack.toList().shouldContainExactly(SettingsRoute)

            navigator.goBack() shouldBe true
            navigator.state.currentTopLevelRoute shouldBe HomeRoute

            navigator.goBack() shouldBe false
        }
    })
