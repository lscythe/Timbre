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

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import dev.lscythe.app.timbre.core.navigation.AlbumDetailDestination
import dev.lscythe.app.timbre.core.navigation.ArtistDetailDestination
import dev.lscythe.app.timbre.core.navigation.NavigationState
import dev.lscythe.app.timbre.core.navigation.PlaylistDetailDestination
import dev.lscythe.app.timbre.core.navigation.RadioDestination
import dev.lscythe.app.timbre.feature.player.miniplayer.ExpandablePlayerSheetState

private const val NAV_BAR_DARK_FRACTION_THRESHOLD = 0.5f

@Composable
internal fun StatusBarAppearanceEffect(
    navigationState: NavigationState,
    playerSheetState: ExpandablePlayerSheetState,
    isDarkTheme: Boolean,
    isLiveStream: () -> Boolean,
    onDarkChange: (Boolean) -> Unit,
) {
    val isDarkHeroRoute by
        remember(navigationState) {
            derivedStateOf { isDarkHeroDetailRoute(navigationState.currentBackStack.lastOrNull()) }
        }
    val latestOnDarkChange by rememberUpdatedState(onDarkChange)
    val isExpandedLiveRadioSheet by
        remember(isLiveStream, playerSheetState) {
            derivedStateOf {
                isLiveStream() && playerSheetState.fraction > NAV_BAR_DARK_FRACTION_THRESHOLD
            }
        }
    val isStatusBarDark =
        isSystemBarDark(
            key = navigationState.currentBackStack.lastOrNull(),
            isRadioDark = navigationState.isDarkStatusBarOverride,
            isDarkElsewhere = isDarkTheme || isDarkHeroRoute || isExpandedLiveRadioSheet,
        )
    DisposableEffect(isStatusBarDark) {
        latestOnDarkChange(isStatusBarDark)
        onDispose {}
    }
}

@Composable
internal fun NavigationBarAppearanceEffect(
    navigationState: NavigationState,
    playerSheetState: ExpandablePlayerSheetState,
    isDarkTheme: Boolean,
    isPlayerOverlayVisible: Boolean,
    isNavigationChromeVisible: Boolean,
    onDarkChange: (Boolean) -> Unit,
) {
    val isNavigationBarDark by
        remember(
            navigationState,
            isDarkTheme,
            isPlayerOverlayVisible,
            isNavigationChromeVisible,
            playerSheetState,
        ) {
            derivedStateOf {
                isSystemBarDark(
                    key = navigationState.currentBackStack.lastOrNull(),
                    isRadioDark = navigationState.isDarkStatusBarOverride,
                    isDarkElsewhere =
                        isDarkTheme ||
                            isPlayerOverlayVisible &&
                                !isNavigationChromeVisible &&
                                playerSheetState.fraction < NAV_BAR_DARK_FRACTION_THRESHOLD,
                )
            }
        }
    val latestOnDarkChange by rememberUpdatedState(onDarkChange)
    DisposableEffect(isNavigationBarDark) {
        latestOnDarkChange(isNavigationBarDark)
        onDispose {}
    }
}

internal fun isSystemBarDark(key: Any?, isRadioDark: Boolean, isDarkElsewhere: Boolean): Boolean =
    if (key is RadioDestination) isRadioDark else isDarkElsewhere

private fun isDarkHeroDetailRoute(key: Any?): Boolean =
    key is ArtistDetailDestination ||
        key is AlbumDetailDestination ||
        key is PlaylistDetailDestination
