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

import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import dev.lscythe.app.timbre.core.common.DistributionChannel
import dev.lscythe.app.timbre.core.designsystem.navigation.NavigationDestination
import dev.lscythe.app.timbre.core.designsystem.navigation.TimbreAdaptiveScaffold
import dev.lscythe.app.timbre.core.designsystem.theme.TimbreBrandAccent
import dev.lscythe.app.timbre.core.designsystem.theme.TimbreTheme
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.ProvideAppLocale
import dev.lscythe.app.timbre.core.i18n.common_nav_discover
import dev.lscythe.app.timbre.core.i18n.common_nav_home
import dev.lscythe.app.timbre.core.i18n.common_nav_library
import dev.lscythe.app.timbre.core.i18n.common_nav_settings
import dev.lscythe.app.timbre.core.model.ArtworkDisplayStyle
import dev.lscythe.app.timbre.core.navigation.AlbumDetailDestination
import dev.lscythe.app.timbre.core.navigation.ArtistAlbumsDestination
import dev.lscythe.app.timbre.core.navigation.ArtistDetailDestination
import dev.lscythe.app.timbre.core.navigation.ArtistSongsDestination
import dev.lscythe.app.timbre.core.navigation.DiscoverRoute
import dev.lscythe.app.timbre.core.navigation.HomeRoute
import dev.lscythe.app.timbre.core.navigation.LibraryAllAlbumsDestination
import dev.lscythe.app.timbre.core.navigation.LibraryAllArtistsDestination
import dev.lscythe.app.timbre.core.navigation.LibraryAllSongsDestination
import dev.lscythe.app.timbre.core.navigation.LibraryHistoryDestination
import dev.lscythe.app.timbre.core.navigation.LibraryRoute
import dev.lscythe.app.timbre.core.navigation.LikedSongsDestination
import dev.lscythe.app.timbre.core.navigation.Navigator
import dev.lscythe.app.timbre.core.navigation.PlaylistDetailDestination
import dev.lscythe.app.timbre.core.navigation.RadioDestination
import dev.lscythe.app.timbre.core.navigation.SearchDestination
import dev.lscythe.app.timbre.core.navigation.SettingsAboutDestination
import dev.lscythe.app.timbre.core.navigation.SettingsAppearanceDestination
import dev.lscythe.app.timbre.core.navigation.SettingsDuplicatesDestination
import dev.lscythe.app.timbre.core.navigation.SettingsExtensionsDestination
import dev.lscythe.app.timbre.core.navigation.SettingsLocalFilesDestination
import dev.lscythe.app.timbre.core.navigation.SettingsLocalLibraryDestination
import dev.lscythe.app.timbre.core.navigation.SettingsLyricsDestination
import dev.lscythe.app.timbre.core.navigation.SettingsQualityDestination
import dev.lscythe.app.timbre.core.navigation.SettingsRoute
import dev.lscythe.app.timbre.core.navigation.SettingsServerDetailDestination
import dev.lscythe.app.timbre.core.navigation.SettingsSourcesDestination
import dev.lscythe.app.timbre.core.navigation.TopLevelRoute
import dev.lscythe.app.timbre.core.navigation.TopLevelRoutes
import dev.lscythe.app.timbre.core.navigation.rememberNavigationState
import dev.lscythe.app.timbre.core.navigation.toDecoratedEntries
import dev.lscythe.app.timbre.core.preferences.AppLanguage
import dev.lscythe.app.timbre.core.preferences.ThemeMode
import dev.lscythe.app.timbre.core.preferences.TimbreSettings
import dev.lscythe.app.timbre.core.resources.icons.Discover
import dev.lscythe.app.timbre.core.resources.icons.Home
import dev.lscythe.app.timbre.core.resources.icons.Library
import dev.lscythe.app.timbre.core.resources.icons.Settings
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import dev.lscythe.app.timbre.core.ui.artwork.LocalArtworkDisplayStyle
import dev.lscythe.app.timbre.core.ui.i18n.rememberUiTextMessageShower
import dev.lscythe.app.timbre.core.ui.layout.LocalSnackbarBottomPadding
import dev.lscythe.app.timbre.core.ui.trackoptions.LocalTrackOptionsController
import dev.lscythe.app.timbre.core.ui.webview.LocalTimbreUrlOpener
import dev.lscythe.app.timbre.core.ui.webview.TimbreUrlOpener
import dev.lscythe.app.timbre.di.TimbreAppGraph
import dev.lscythe.app.timbre.feature.player.NowPlayingRoute
import dev.lscythe.app.timbre.feature.player.PlayerRouteSerializersModule
import dev.lscythe.app.timbre.feature.player.PlayerViewModel
import dev.lscythe.app.timbre.feature.player.miniplayer.ExpandablePlayerSheet
import dev.lscythe.app.timbre.feature.player.miniplayer.rememberExpandablePlayerSheetState
import dev.lscythe.app.timbre.feature.player.toUserMessage
import dev.lscythe.app.timbre.trackoptions.TrackOptionsViewModel
import dev.zacsweers.metrox.viewmodel.LocalMetroViewModelFactory
import dev.zacsweers.metrox.viewmodel.metroViewModel
import kotlinx.collections.immutable.toImmutableList
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private val SnackbarMiniPlayerClearance = 88.dp
private val SnackbarDefaultBottomPadding = 12.dp
private val NavigationBarOverlayHeight = 80.dp

@Composable
fun TimbreApp(
    appGraph: TimbreAppGraph,
    modifier: Modifier = Modifier,
    onContentReady: () -> Unit = {},
    onDarkThemeChange: (Boolean) -> Unit = {},
    onStatusBarDarkChange: (Boolean) -> Unit = {},
    onNavigationBarDarkChange: (Boolean) -> Unit = {},
    webViewSheet: (@Composable (url: String, onDismiss: () -> Unit) -> Unit)? = null,
) {
    val loadedSettings by
        appGraph.settingsRepository.settings.collectAsStateWithLifecycle<TimbreSettings?>(
            initialValue = null,
        )
    val settings = loadedSettings ?: return
    SideEffect { onContentReady() }
    val isDarkTheme =
        when (settings.themeMode) {
            ThemeMode.SYSTEM -> isSystemInDarkTheme()
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
        }
    val latestOnDarkThemeChange by rememberUpdatedState(onDarkThemeChange)
    DisposableEffect(isDarkTheme) {
        latestOnDarkThemeChange(isDarkTheme)
        onDispose {}
    }

    CompositionLocalProvider(
        LocalMetroViewModelFactory provides appGraph.metroViewModelFactory,
    ) {
        TimbreAppContent(
            appGraph = appGraph,
            appLanguage = settings.appLanguage,
            artworkDisplayStyle = settings.artworkDisplayStyle,
            isDarkTheme = isDarkTheme,
            onStatusBarDarkChange = onStatusBarDarkChange,
            onNavigationBarDarkChange = onNavigationBarDarkChange,
            modifier = modifier,
            webViewSheet = webViewSheet,
        )
    }
}

@Composable
private fun TimbreAppContent(
    appGraph: TimbreAppGraph,
    appLanguage: AppLanguage,
    artworkDisplayStyle: ArtworkDisplayStyle,
    isDarkTheme: Boolean,
    onStatusBarDarkChange: (Boolean) -> Unit,
    onNavigationBarDarkChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    webViewSheet: (@Composable (url: String, onDismiss: () -> Unit) -> Unit)? = null,
    playerViewModel: PlayerViewModel = metroViewModel(),
) {
    LaunchedEffect(appGraph) { appGraph.playbackController.restoreSavedQueue() }

    val snackbarHostState = remember { SnackbarHostState() }
    val navigationState =
        rememberNavigationState(additionalSerializers = PlayerRouteSerializersModule)
    val navigator = remember(navigationState) { Navigator(navigationState) }
    val playerSheetState = rememberExpandablePlayerSheetState()
    LaunchedEffect(appGraph, playerSheetState, navigationState) {
        appGraph.playbackController.queuePlayRequests.collect {
            if (!hidesPlayerOverlay(navigationState.currentBackStack.lastOrNull())) {
                playerSheetState.expand()
            }
        }
    }

    ProvideAppLocale(languageTag = appLanguage.languageTag) {
        val showUiTextMessage = rememberUiTextMessageShower(snackbarHostState)
        LaunchedEffect(playerViewModel, showUiTextMessage) {
            playerViewModel.errors.collect { error -> showUiTextMessage(error.toUserMessage()) }
        }

        val destinationLabels =
            TopLevelRoutes.map { route -> stringResource(route.labelRes()) }.toImmutableList()
        val destinations =
            remember(navigationState.currentTopLevelRoute, navigator, destinationLabels) {
                TopLevelRoutes.mapIndexed { index, route ->
                        NavigationDestination(
                            label = destinationLabels[index],
                            icon = route.icon(),
                            isSelected = navigationState.currentTopLevelRoute == route,
                            onClick = { navigator.navigateTopLevel(route) },
                        )
                    }
                    .toImmutableList()
            }
        val isNowPlayingRouteVisible by
            remember(navigationState) {
                derivedStateOf { navigationState.currentBackStack.lastOrNull() == NowPlayingRoute }
            }
        StatusBarAppearanceEffect(
            navigationState = navigationState,
            playerSheetState = playerSheetState,
            isDarkTheme = isDarkTheme,
            isLiveStream = { playerViewModel.uiState.value.isLiveStream },
            onDarkChange = onStatusBarDarkChange,
        )
        val isNavigationChromeHidden by
            remember(navigationState) {
                derivedStateOf {
                    hidesNavigationChrome(navigationState.currentBackStack.lastOrNull())
                }
            }
        val isNavigationChromeVisible = !isNowPlayingRouteVisible && !isNavigationChromeHidden
        val hasActiveTrack by
            remember(playerViewModel) {
                derivedStateOf { playerViewModel.uiState.value.currentTrack != null }
            }
        val isPlayerOverlayHiddenByRoute by
            remember(navigationState) {
                derivedStateOf { hidesPlayerOverlay(navigationState.currentBackStack.lastOrNull()) }
            }
        val isPlayerOverlayVisible =
            hasActiveTrack &&
                !isPlayerOverlayHiddenByRoute &&
                !navigationState.isPlayerOverlaySuppressed
        NavigationBarAppearanceEffect(
            navigationState = navigationState,
            playerSheetState = playerSheetState,
            isDarkTheme = isDarkTheme,
            isPlayerOverlayVisible = isPlayerOverlayVisible,
            isNavigationChromeVisible = isNavigationChromeVisible,
            onDarkChange = onNavigationBarDarkChange,
        )
        val playerOverlay: (@Composable (Dp, Dp) -> Unit)? =
            if (hasActiveTrack) {
                { bottomInset, startInset ->
                    ExpandablePlayerSheet(
                        sheetState = playerSheetState,
                        collapsedBottomInset = bottomInset,
                        collapsedStartInset = startInset,
                        isDocked = !isNavigationChromeVisible,
                        onNavigateToLibrary = { navigator.navigateTopLevel(LibraryRoute) },
                        onNavigateToHome = { navigator.navigateTopLevel(HomeRoute) },
                        onNavigateToArtist = { artistId ->
                            navigator.navigate(ArtistDetailDestination(artistId.value))
                        },
                        onNavigateToAlbum = { albumId ->
                            navigator.navigate(AlbumDetailDestination(albumId.value))
                        },
                        onNavigateToPlaylist = { playlistId ->
                            navigator.navigate(PlaylistDetailDestination(playlistId.value))
                        },
                        onNavigateToLikedSongs = { navigator.navigate(LikedSongsDestination) },
                        onNavigateToRadio = { navigator.navigate(RadioDestination) },
                    )
                }
            } else {
                null
            }

        val navBarBottomInset =
            WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val snackbarBottomPadding =
            resolveSnackbarBottomPadding(
                isPlayerOverlayVisible = isPlayerOverlayVisible,
                isNavigationChromeVisible = isNavigationChromeVisible,
                navBarBottomInset = navBarBottomInset,
            )

        val brandAccent =
            if (appGraph.buildCapabilities.distribution == DistributionChannel.FOSS) {
                TimbreBrandAccent.PURPLE
            } else {
                TimbreBrandAccent.RED
            }
        var activeWebUrl by rememberSaveable { mutableStateOf<String?>(null) }
        val urlOpener = remember { TimbreUrlOpener { url -> activeWebUrl = url } }
        TimbreTheme(isDarkTheme = isDarkTheme, brandAccent = brandAccent) {
            CompositionLocalProvider(
                LocalArtworkDisplayStyle provides artworkDisplayStyle,
                LocalSnackbarBottomPadding provides snackbarBottomPadding,
                LocalTimbreUrlOpener provides urlOpener.takeIf { webViewSheet != null },
                LocalTrackOptionsController provides metroViewModel<TrackOptionsViewModel>(),
            ) {
                TimbreAdaptiveScaffold(
                    destinations = destinations,
                    modifier = modifier,
                    showNavigationChrome = isNavigationChromeVisible,
                    applyTopSafePadding = false,
                    isPlayerOverlayVisible = isPlayerOverlayVisible,
                    navigationChromeSlideProgress = { playerSheetState.fraction },
                    playerOverlay = playerOverlay,
                ) {
                    SharedTransitionLayout {
                        val sharedTransitionScope = this
                        val navNavigator =
                            remember(navigationState, sharedTransitionScope) {
                                Navigator(
                                    state = navigationState,
                                    sharedTransitionScope = sharedTransitionScope,
                                )
                            }
                        val provider =
                            remember(appGraph, navNavigator) {
                                entryProvider {
                                    appGraph.entryProviderInstallers.forEach { installer ->
                                        installer(navNavigator)
                                    }
                                }
                            }
                        Box {
                            val backStackDepth = navigationState.currentBackStack.size.toFloat()
                            NavDisplay(
                                entries = navigationState.toDecoratedEntries(provider),
                                onBack = { navigator.goBack() },
                                transitionSpec = {
                                    timbreForwardTransition(
                                        targetKey = targetState.key,
                                        targetZIndex = backStackDepth,
                                    )
                                },
                                popTransitionSpec = {
                                    timbrePopTransition(
                                        initialKey = initialState.key,
                                        targetZIndex = backStackDepth,
                                    )
                                },
                                predictivePopTransitionSpec = { _ ->
                                    timbrePopTransition(
                                        initialKey = initialState.key,
                                        targetZIndex = backStackDepth,
                                    )
                                },
                            )
                            SnackbarHost(
                                hostState = snackbarHostState,
                                modifier =
                                    Modifier.align(Alignment.BottomCenter)
                                        .padding(bottom = snackbarBottomPadding),
                            )
                        }
                    }
                }
                val currentWebUrl = activeWebUrl
                if (currentWebUrl != null) {
                    webViewSheet?.invoke(currentWebUrl) { activeWebUrl = null }
                }
            }
        }
    }
}

private fun hidesNavigationChrome(key: Any?): Boolean =
    key is SearchDestination || key is RadioDestination || isFullBleedDetailRoute(key)

private fun isFullBleedDetailRoute(key: Any?): Boolean =
    key is ArtistDetailDestination ||
        key is ArtistSongsDestination ||
        key is ArtistAlbumsDestination ||
        key is AlbumDetailDestination ||
        key is PlaylistDetailDestination ||
        key is LikedSongsDestination ||
        key is LibraryAllSongsDestination ||
        key is LibraryAllAlbumsDestination ||
        key is LibraryAllArtistsDestination ||
        key is LibraryHistoryDestination ||
        isSettingsSubRoute(key)

internal fun hidesPlayerOverlay(key: Any?): Boolean =
    key == NowPlayingRoute || key is RadioDestination || isSettingsSubRoute(key)

private fun isSettingsSubRoute(key: Any?): Boolean =
    key is SettingsSourcesDestination ||
        key is SettingsServerDetailDestination ||
        key is SettingsDuplicatesDestination ||
        key is SettingsLocalFilesDestination ||
        key is SettingsLocalLibraryDestination ||
        key is SettingsExtensionsDestination ||
        key is SettingsAppearanceDestination ||
        key is SettingsQualityDestination ||
        key is SettingsAboutDestination ||
        key is SettingsLyricsDestination

private fun resolveSnackbarBottomPadding(
    isPlayerOverlayVisible: Boolean,
    isNavigationChromeVisible: Boolean,
    navBarBottomInset: Dp,
): Dp =
    when {
        isPlayerOverlayVisible && isNavigationChromeVisible -> {
            navBarBottomInset + NavigationBarOverlayHeight + SnackbarMiniPlayerClearance
        }
        isPlayerOverlayVisible -> {
            navBarBottomInset + SnackbarMiniPlayerClearance
        }
        isNavigationChromeVisible -> {
            navBarBottomInset + NavigationBarOverlayHeight + SnackbarDefaultBottomPadding
        }
        else -> {
            navBarBottomInset + SnackbarDefaultBottomPadding
        }
    }

private fun TopLevelRoute.labelRes(): StringResource =
    when (this) {
        HomeRoute -> I18nRes.string.common_nav_home
        DiscoverRoute -> I18nRes.string.common_nav_discover
        LibraryRoute -> I18nRes.string.common_nav_library
        SettingsRoute -> I18nRes.string.common_nav_settings
    }

private fun TopLevelRoute.icon(): ImageVector =
    when (this) {
        HomeRoute -> TimbreIcons.Home
        DiscoverRoute -> TimbreIcons.Discover
        LibraryRoute -> TimbreIcons.Library
        SettingsRoute -> TimbreIcons.Settings
    }
