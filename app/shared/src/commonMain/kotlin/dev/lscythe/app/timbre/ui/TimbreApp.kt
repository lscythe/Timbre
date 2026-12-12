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

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import dev.lscythe.app.timbre.core.designsystem.NavigationDestination
import dev.lscythe.app.timbre.core.designsystem.TimbreAdaptiveScaffold
import dev.lscythe.app.timbre.core.designsystem.TimbreMotion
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
import dev.lscythe.app.timbre.core.resources.icons.Discover
import dev.lscythe.app.timbre.core.resources.icons.Home
import dev.lscythe.app.timbre.core.resources.icons.Library
import dev.lscythe.app.timbre.core.resources.icons.Settings
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import dev.lscythe.app.timbre.core.ui.LocalArtworkDisplayStyle
import dev.lscythe.app.timbre.di.TimbreAppGraph
import dev.lscythe.app.timbre.feature.player.MiniPlayerBar
import dev.lscythe.app.timbre.feature.player.NOW_PLAYING_CONTENT_KEY
import dev.lscythe.app.timbre.feature.player.NowPlayingRoute
import dev.lscythe.app.timbre.feature.player.PlayerRouteSerializersModule
import dev.lscythe.app.timbre.feature.player.PlayerViewModel
import dev.lscythe.app.timbre.feature.player.toUserMessage
import dev.zacsweers.metrox.viewmodel.LocalMetroViewModelFactory
import dev.zacsweers.metrox.viewmodel.metroViewModel
import kotlinx.collections.immutable.toImmutableList

private const val NOW_PLAYING_SHEET_TRANSITION_MS = TimbreMotion.SHEET_TRANSITION_MS
private const val ROUTE_FADE_TRANSITION_MS = 200
private const val HOLD_UNDERLAY_ALPHA = 0.99f

@Composable
fun TimbreApp(
    appGraph: TimbreAppGraph,
    modifier: Modifier = Modifier,
    onContentReady: () -> Unit = {},
) {
    val loadedSettings by
        appGraph.settingsRepository.settings.collectAsStateWithLifecycle<TimbreSettings?>(
            initialValue = null,
        )
    val settings = loadedSettings ?: return
    SideEffect { onContentReady() }

    CompositionLocalProvider(
        LocalMetroViewModelFactory provides appGraph.metroViewModelFactory,
    ) {
        TimbreAppContent(appGraph = appGraph, settings = settings, modifier = modifier)
    }
}

@Composable
private fun TimbreAppContent(
    appGraph: TimbreAppGraph,
    settings: TimbreSettings,
    modifier: Modifier = Modifier,
    playerViewModel: PlayerViewModel = metroViewModel(),
) {
    LaunchedEffect(appGraph) { appGraph.playbackController.restoreSavedQueue() }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(playerViewModel) {
        playerViewModel.errors.collect { error ->
            snackbarHostState.showSnackbar(error.toUserMessage())
        }
    }

    val isDarkTheme =
        when (settings.themeMode) {
            ThemeMode.SYSTEM -> isSystemInDarkTheme()
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
        }
    val navigationState =
        rememberNavigationState(additionalSerializers = PlayerRouteSerializersModule)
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
    val isNowPlayingVisible by
        remember(navigationState) {
            derivedStateOf { navigationState.currentBackStack.lastOrNull() == NowPlayingRoute }
        }
    val isMiniPlayerVisible by
        remember(playerViewModel, navigationState) {
            derivedStateOf {
                playerViewModel.uiState.value.currentTrack != null &&
                    navigationState.currentBackStack.lastOrNull() != NowPlayingRoute
            }
        }
    val openNowPlaying =
        remember(navigationState, navigator) {
            {
                if (navigationState.currentBackStack.lastOrNull() != NowPlayingRoute) {
                    navigator.navigate(NowPlayingRoute)
                }
            }
        }
    val miniPlayerSlot: (@Composable () -> Unit)? =
        if (isMiniPlayerVisible) {
            {
                MiniPlayerBar(
                    state = playerViewModel.uiState.value,
                    onTogglePlayPause = playerViewModel::onTogglePlayPause,
                    onSkipNext = playerViewModel::onSkipNext,
                    onOpenNowPlaying = openNowPlaying,
                )
            }
        } else {
            null
        }

    TimbreTheme(isDarkTheme = isDarkTheme) {
        CompositionLocalProvider(LocalArtworkDisplayStyle provides settings.artworkDisplayStyle) {
            TimbreAdaptiveScaffold(
                destinations = destinations,
                modifier = modifier,
                showNavigationChrome = !isNowPlayingVisible,
                miniPlayerSlot = miniPlayerSlot,
            ) {
                Box {
                    NavDisplay(
                        backStack = navigationState.currentBackStack,
                        onBack = { navigator.goBack() },
                        entryProvider = provider,
                        transitionSpec = { timbreForwardTransition(targetState.key) },
                        popTransitionSpec = { timbrePopTransition(initialState.key) },
                    )
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier.align(Alignment.BottomCenter),
                    )
                }
            }
        }
    }
}

private fun timbreForwardTransition(targetKey: Any): ContentTransform =
    if (isNowPlayingSceneKey(targetKey)) {
        slideInVertically(
            animationSpec =
                tween(
                    durationMillis = NOW_PLAYING_SHEET_TRANSITION_MS,
                    easing = FastOutSlowInEasing,
                ),
            initialOffsetY = { fullHeight -> fullHeight },
        ) togetherWith
            fadeOut(
                animationSpec = tween(durationMillis = NOW_PLAYING_SHEET_TRANSITION_MS),
                targetAlpha = HOLD_UNDERLAY_ALPHA,
            )
    } else {
        fadeIn(tween(ROUTE_FADE_TRANSITION_MS)) togetherWith
            fadeOut(tween(ROUTE_FADE_TRANSITION_MS))
    }

private fun timbrePopTransition(initialKey: Any): ContentTransform =
    if (isNowPlayingSceneKey(initialKey)) {
        EnterTransition.None togetherWith
            slideOutVertically(
                animationSpec =
                    tween(
                        durationMillis = NOW_PLAYING_SHEET_TRANSITION_MS,
                        easing = FastOutSlowInEasing,
                    ),
                targetOffsetY = { fullHeight -> fullHeight },
            )
    } else {
        fadeIn(tween(ROUTE_FADE_TRANSITION_MS)) togetherWith
            fadeOut(tween(ROUTE_FADE_TRANSITION_MS))
    }

private fun isNowPlayingSceneKey(sceneKey: Any): Boolean = sceneKey == NOW_PLAYING_CONTENT_KEY

private fun TopLevelRoute.label(): String =
    when (this) {
        HomeRoute -> "Home"
        DiscoverRoute -> "Discover"
        LibraryRoute -> "Library"
        SettingsRoute -> "Settings"
    }

private fun TopLevelRoute.icon(): ImageVector =
    when (this) {
        HomeRoute -> TimbreIcons.Home
        DiscoverRoute -> TimbreIcons.Discover
        LibraryRoute -> TimbreIcons.Library
        SettingsRoute -> TimbreIcons.Settings
    }
