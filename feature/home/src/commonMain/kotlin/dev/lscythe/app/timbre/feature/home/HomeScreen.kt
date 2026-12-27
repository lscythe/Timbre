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

package dev.lscythe.app.timbre.feature.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import dev.lscythe.app.timbre.core.designsystem.component.topbar.RevealTopBarAtListTop
import dev.lscythe.app.timbre.core.designsystem.component.topbar.rememberCollapsibleTopBarState
import dev.lscythe.app.timbre.core.designsystem.motion.skeletonToContentTransitionSpec
import dev.lscythe.app.timbre.core.navigation.SharedTransitionHost
import dev.lscythe.app.timbre.core.ui.layout.LocalSnackbarBottomPadding
import dev.lscythe.app.timbre.core.ui.performance.TrackScrollJank
import dev.lscythe.app.timbre.domain.library.curation.HomeAlbumFilter
import dev.lscythe.app.timbre.feature.home.sections.HomeAlbumsSection
import dev.lscythe.app.timbre.feature.home.sections.HomeArtistsSection
import dev.lscythe.app.timbre.feature.home.sections.HomeDailyMixSection
import dev.lscythe.app.timbre.feature.home.sections.HomeEmptySection
import dev.lscythe.app.timbre.feature.home.sections.HomeHeaderSection
import dev.lscythe.app.timbre.feature.home.sections.HomeLiveRadioSection
import dev.lscythe.app.timbre.feature.home.sections.HomeQuickPicksSection
import dev.lscythe.app.timbre.feature.home.sections.HomeSectionSpacing
import dev.lscythe.app.timbre.feature.home.sections.HomeSkeletonSection
import dev.lscythe.app.timbre.feature.home.sections.HomeSpeedDialSection
import dev.lscythe.app.timbre.feature.home.sections.HomeSuggestedSection
import kotlin.math.roundToInt

private const val HOME_LIVE_RADIO_ITEM_KEY = "home_live_radio"
private val HomeTopPadding = 12.dp
private val HomeHeaderBottomPadding = 12.dp
private val HomeHeaderContentGap = 16.dp
private val HomeBottomExtraPadding = 40.dp

private enum class HomeBodyStage {
    LOADING,
    EMPTY,
    LOADED,
}

/** Identifies which Home section launched a shared-element artwork transition. */
enum class HomeTransitionSection {
    SPEED_DIAL,
    DAILY_MIX,
    SUGGESTED_ALBUM,
    ARTISTS,
    ALBUMS,
}

/**
 * Stateless Home feed screen rendering the personalized shelves, empty onboarding card, and
 * snackbar overlay.
 */
@Composable
fun HomeScreen(
    uiState: HomeUiState,
    liveRadio: HomeLiveRadioUiState,
    snackbarHostState: SnackbarHostState,
    actions: HomeScreenActions,
    modifier: Modifier = Modifier,
    sharedTransitionHost: SharedTransitionHost? = null,
    activeTransitionSection: HomeTransitionSection? = null,
    onSelectTransitionSection: (HomeTransitionSection) -> Unit = {},
) {
    val listState = rememberLazyListState()
    val topBarState = rememberCollapsibleTopBarState()
    val density = LocalDensity.current
    val topInset = with(density) { topBarState.heightPx.toDp() } + HomeHeaderContentGap
    TrackScrollJank(scrollableState = listState, stateName = "home:feed")
    RevealTopBarAtListTop(listState = listState, topBarState = topBarState)
    val topFeedActions =
        remember(actions, onSelectTransitionSection) {
            actions.copy(
                onPlaylistClick = { playlist ->
                    onSelectTransitionSection(HomeTransitionSection.SPEED_DIAL)
                    actions.onPlaylistClick(playlist)
                },
                onAlbumClick = { album ->
                    onSelectTransitionSection(HomeTransitionSection.SPEED_DIAL)
                    actions.onAlbumClick(album)
                },
                onArtistClick = { artist ->
                    onSelectTransitionSection(HomeTransitionSection.SPEED_DIAL)
                    actions.onArtistClick(artist)
                },
                onDailyMixClick = { mix ->
                    onSelectTransitionSection(HomeTransitionSection.DAILY_MIX)
                    actions.onDailyMixClick(mix)
                },
            )
        }

    val bodyStage =
        when {
            uiState.isLoading -> {
                HomeBodyStage.LOADING
            }
            uiState.isCatalogEmpty -> {
                HomeBodyStage.EMPTY
            }
            else -> {
                HomeBodyStage.LOADED
            }
        }

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .statusBarsPadding()
                .clipToBounds()
                .nestedScroll(topBarState.connection),
    ) {
        AnimatedContent(
            targetState = bodyStage,
            transitionSpec = skeletonToContentTransitionSpec(),
            label = "home_body_stage",
            modifier = Modifier.fillMaxSize(),
        ) { stage ->
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding =
                    PaddingValues(
                        top = topInset,
                        bottom = LocalSnackbarBottomPadding.current + HomeBottomExtraPadding,
                    ),
                verticalArrangement = Arrangement.spacedBy(HomeSectionSpacing),
            ) {
                when (stage) {
                    HomeBodyStage.LOADING -> {
                        item(key = "home_skeleton", contentType = "home_skeleton") {
                            HomeSkeletonSection()
                        }
                    }
                    HomeBodyStage.EMPTY -> {
                        item(key = "home_empty", contentType = "home_empty") {
                            HomeEmptySection(
                                onOpenLibrary = actions.onOpenLibraryClick,
                                onOpenSettings = actions.onOpenSettingsClick,
                            )
                        }
                        item(
                            key = HOME_LIVE_RADIO_ITEM_KEY,
                            contentType = HOME_LIVE_RADIO_ITEM_KEY,
                        ) {
                            HomeLiveRadioSection(state = liveRadio, actions = actions)
                        }
                    }
                    HomeBodyStage.LOADED -> {
                        homeTopFeedSections(
                            uiState = uiState,
                            actions = actions,
                            topFeedActions = topFeedActions,
                            sharedTransitionHost = sharedTransitionHost,
                            activeTransitionSection = activeTransitionSection,
                        )
                        homeEditorialFeedSections(
                            uiState = uiState,
                            actions = actions,
                            sharedTransitionHost = sharedTransitionHost,
                            activeTransitionSection = activeTransitionSection,
                            onSelectTransitionSection = onSelectTransitionSection,
                        )
                        item(
                            key = HOME_LIVE_RADIO_ITEM_KEY,
                            contentType = HOME_LIVE_RADIO_ITEM_KEY,
                        ) {
                            HomeLiveRadioSection(state = liveRadio, actions = actions)
                        }
                        homeCatalogFeedSections(
                            uiState = uiState,
                            actions = actions,
                            sharedTransitionHost = sharedTransitionHost,
                            activeTransitionSection = activeTransitionSection,
                            onSelectTransitionSection = onSelectTransitionSection,
                        )
                    }
                }
            }
        }

        Box(
            modifier =
                Modifier.fillMaxWidth()
                    .onSizeChanged { size -> topBarState.updateHeight(size.height.toFloat()) }
                    .offset { IntOffset(0, topBarState.offsetPx.roundToInt()) }
                    .background(MaterialTheme.colorScheme.background)
                    .padding(top = HomeTopPadding, bottom = HomeHeaderBottomPadding),
        ) {
            HomeHeaderSection(
                timeOfDay = uiState.timeOfDayBucket,
                onSearchClick = actions.onSearchClick,
                sharedTransitionHost = sharedTransitionHost,
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier =
                Modifier.align(Alignment.BottomCenter)
                    .padding(bottom = LocalSnackbarBottomPadding.current),
        )
    }
}

private fun LazyListScope.homeTopFeedSections(
    uiState: HomeUiState,
    actions: HomeScreenActions,
    topFeedActions: HomeScreenActions,
    sharedTransitionHost: SharedTransitionHost?,
    activeTransitionSection: HomeTransitionSection?,
) {
    if (uiState.speedDial.isNotEmpty()) {
        item(key = "home_speed_dial", contentType = "home_speed_dial") {
            HomeSpeedDialSection(
                items = uiState.speedDial,
                sharedTransitionHost =
                    sharedTransitionHost.takeIf {
                        activeTransitionSection == HomeTransitionSection.SPEED_DIAL
                    },
                actions = topFeedActions,
            )
        }
    }

    if (uiState.quickPicks.isNotEmpty()) {
        item(key = "home_quick_picks", contentType = "home_quick_picks") {
            HomeQuickPicksSection(
                entries = uiState.quickPicks,
                activeTrackId = uiState.currentlyPlayingTrackId,
                isPlaying = uiState.isPlaybackActive,
                actions = actions,
            )
        }
    }

    if (uiState.dailyMixes.isNotEmpty()) {
        item(key = "home_daily_mix", contentType = "home_daily_mix") {
            HomeDailyMixSection(
                mixes = uiState.dailyMixes,
                sharedTransitionHost =
                    sharedTransitionHost.takeIf {
                        activeTransitionSection == HomeTransitionSection.DAILY_MIX
                    },
                actions = topFeedActions,
            )
        }
    }
}

private fun LazyListScope.homeEditorialFeedSections(
    uiState: HomeUiState,
    actions: HomeScreenActions,
    sharedTransitionHost: SharedTransitionHost?,
    activeTransitionSection: HomeTransitionSection?,
    onSelectTransitionSection: (HomeTransitionSection) -> Unit,
) {
    if (uiState.suggestedMood != null || uiState.albumRecommendations.isNotEmpty()) {
        item(key = "home_suggested", contentType = "home_suggested") {
            HomeSuggestedSection(
                sectionTitle = uiState.suggestedSectionTitle,
                sectionEyebrow = uiState.suggestedSectionEyebrow,
                suggestedMood = uiState.suggestedMood,
                recommendations = uiState.albumRecommendations,
                sharedTransitionHost =
                    sharedTransitionHost.takeIf {
                        activeTransitionSection == HomeTransitionSection.SUGGESTED_ALBUM
                    },
                onPlaySuggestedMood = actions.onPlaySuggestedMood,
                onCycleMood = actions.onCycleMood,
                onAlbumClick = { album ->
                    onSelectTransitionSection(HomeTransitionSection.SUGGESTED_ALBUM)
                    actions.onAlbumClick(album)
                },
            )
        }
    }
}

private fun LazyListScope.homeCatalogFeedSections(
    uiState: HomeUiState,
    actions: HomeScreenActions,
    sharedTransitionHost: SharedTransitionHost?,
    activeTransitionSection: HomeTransitionSection?,
    onSelectTransitionSection: (HomeTransitionSection) -> Unit,
) {
    if (uiState.yourArtists.isNotEmpty()) {
        item(key = "home_artists", contentType = "home_artists") {
            HomeArtistsSection(
                artists = uiState.yourArtists,
                sharedTransitionHost =
                    sharedTransitionHost.takeIf {
                        activeTransitionSection == HomeTransitionSection.ARTISTS
                    },
                onArtistClick = { artist ->
                    onSelectTransitionSection(HomeTransitionSection.ARTISTS)
                    actions.onArtistClick(artist)
                },
                onSeeAllClick = actions.onSeeAllArtistsClick,
            )
        }
    }

    if (uiState.albums.isNotEmpty() || uiState.selectedAlbumFilter != HomeAlbumFilter.NEW) {
        item(key = "home_albums", contentType = "home_albums") {
            HomeAlbumsSection(
                albums = uiState.albums,
                selectedFilter = uiState.selectedAlbumFilter,
                sharedTransitionHost =
                    sharedTransitionHost.takeIf {
                        activeTransitionSection == HomeTransitionSection.ALBUMS
                    },
                onSelectFilter = actions.onSelectAlbumFilter,
                onAlbumClick = { album ->
                    onSelectTransitionSection(HomeTransitionSection.ALBUMS)
                    actions.onAlbumClick(album)
                },
                onPlayAlbum = actions.onPlayAlbum,
                onSeeAllClick = actions.onSeeAllAlbumsClick,
            )
        }
    }
}
