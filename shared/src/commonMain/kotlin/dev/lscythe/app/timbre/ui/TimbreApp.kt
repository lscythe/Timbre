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

package dev.lscythe.app.timbre.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import dev.lscythe.app.timbre.core.designsystem.NavigationDestination
import dev.lscythe.app.timbre.core.designsystem.TimbreAdaptiveScaffold
import dev.lscythe.app.timbre.core.designsystem.theme.TimbreTheme
import dev.lscythe.app.timbre.core.navigation.DiscoverRoute
import dev.lscythe.app.timbre.core.navigation.HomeRoute
import dev.lscythe.app.timbre.core.navigation.LibraryRoute
import dev.lscythe.app.timbre.core.navigation.Navigator
import dev.lscythe.app.timbre.core.navigation.SettingsRoute
import dev.lscythe.app.timbre.core.navigation.TopLevelRoute
import dev.lscythe.app.timbre.core.navigation.TopLevelRoutes
import dev.lscythe.app.timbre.core.navigation.rememberNavigationState
import dev.lscythe.app.timbre.core.preferences.ThemeMode
import dev.lscythe.app.timbre.core.preferences.TimbreSettings
import dev.lscythe.app.timbre.core.resources.Discover
import dev.lscythe.app.timbre.core.resources.Home
import dev.lscythe.app.timbre.core.resources.Library
import dev.lscythe.app.timbre.core.resources.Settings
import dev.lscythe.app.timbre.core.resources.TimbreIcons
import dev.lscythe.app.timbre.di.TimbreAppGraph
import kotlinx.collections.immutable.toImmutableList

@Composable
fun TimbreApp(
    appGraph: TimbreAppGraph,
    modifier: Modifier = Modifier,
) {
    val settings by
        appGraph.settingsRepository.settings.collectAsStateWithLifecycle(TimbreSettings())
    val isDarkTheme =
        when (settings.themeMode) {
            ThemeMode.SYSTEM -> isSystemInDarkTheme()
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
        }
    val navigationState = rememberNavigationState()
    val navigator = remember(navigationState) { Navigator(navigationState) }
    val provider =
        remember(appGraph, navigator) {
            entryProvider {
                appGraph.entryProviderInstallers.forEach { installer -> installer(navigator) }
            }
        }
    val destinations =
        remember(navigationState.currentTopLevelRoute, navigator) {
            TopLevelRoutes.map { route ->
                    NavigationDestination(
                        label = route.label(),
                        icon = route.icon(),
                        isSelected = navigationState.currentTopLevelRoute == route,
                        onClick = { navigator.navigateTopLevel(route) },
                    )
                }
                .toImmutableList()
        }

    TimbreTheme(isDarkTheme = isDarkTheme) {
        TimbreAdaptiveScaffold(
            destinations = destinations,
            modifier = modifier,
        ) {
            NavDisplay(
                backStack = navigationState.currentBackStack,
                onBack = { navigator.goBack() },
                entryProvider = provider,
            )
        }
    }
}

private fun TopLevelRoute.label(): String =
    when (this) {
        HomeRoute -> "Home"
        LibraryRoute -> "Library"
        DiscoverRoute -> "Discover"
        SettingsRoute -> "Settings"
    }

private fun TopLevelRoute.icon(): ImageVector =
    when (this) {
        HomeRoute -> TimbreIcons.Home
        LibraryRoute -> TimbreIcons.Library
        DiscoverRoute -> TimbreIcons.Discover
        SettingsRoute -> TimbreIcons.Settings
    }
