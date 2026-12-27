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

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import dev.lscythe.app.timbre.core.model.AlbumId
import dev.lscythe.app.timbre.core.model.ArtistId
import dev.lscythe.app.timbre.core.model.PlaylistId
import dev.lscythe.app.timbre.core.navigation.SharedTransitionHost
import dev.lscythe.app.timbre.core.ui.i18n.rememberUiTextMessageShower
import dev.lscythe.app.timbre.core.ui.model.AlbumUi
import dev.lscythe.app.timbre.core.ui.model.ArtistUi
import dev.lscythe.app.timbre.core.ui.model.PlaylistUi
import dev.lscythe.app.timbre.core.ui.model.TrackUi
import dev.lscythe.app.timbre.core.ui.state.CollectEffects
import dev.lscythe.app.timbre.core.ui.trackoptions.TrackOptionsHost
import dev.zacsweers.metrox.viewmodel.metroViewModel

/**
 * Stateful Home route binding [HomeViewModel], one-shot snackbar effects, track overflow options,
 * and shared-element section scoping to the stateless [HomeScreen].
 */
@Composable
fun HomeRoute(
    modifier: Modifier = Modifier,
    sharedTransitionHost: SharedTransitionHost? = null,
    onOpenLikedSongs: () -> Unit = {},
    onOpenPlaylist: (PlaylistUi) -> Unit = {},
    onOpenPlaylistById: (PlaylistId) -> Unit = {},
    onOpenAlbum: (AlbumUi) -> Unit = {},
    onOpenArtist: (ArtistUi) -> Unit = {},
    onOpenAlbumById: (AlbumId) -> Unit = {},
    onOpenArtistById: (ArtistId) -> Unit = {},
    onOpenAllArtists: () -> Unit = {},
    onOpenAllAlbums: () -> Unit = {},
    onOpenLibrary: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onOpenSearch: () -> Unit = {},
    onOpenRadio: () -> Unit = {},
    viewModel: HomeViewModel = metroViewModel(),
    liveRadioViewModel: HomeLiveRadioViewModel = metroViewModel(),
) {
    val uiState by viewModel.uiState
    val liveRadio by liveRadioViewModel.uiState
    val snackbarHostState = remember { SnackbarHostState() }
    val showMessage = rememberUiTextMessageShower(snackbarHostState)
    var activeTransitionSection by rememberSaveable { mutableStateOf<HomeTransitionSection?>(null) }
    var selectedTrack by remember { mutableStateOf<TrackUi?>(null) }

    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is HomeEffect.ShowMessage -> showMessage(effect.message)
        }
    }

    val actions =
        HomeScreenActions(
            onSearchClick = onOpenSearch,
            onLikedSongsClick = onOpenLikedSongs,
            onPlaylistClick = onOpenPlaylist,
            onAlbumClick = onOpenAlbum,
            onPlayAlbum = viewModel::onPlayAlbum,
            onArtistClick = onOpenArtist,
            onPlayQuickPick = viewModel::onPlayQuickPick,
            onPlayAllQuickPicks = viewModel::onPlayAllQuickPicks,
            onTrackMoreClick = { track -> selectedTrack = track },
            onDailyMixClick = { mix -> onOpenPlaylistById(PlaylistId(mix.id)) },
            onPlayDailyMix = viewModel::onPlayDailyMix,
            onPlaySuggestedMood = viewModel::onPlaySuggestedMood,
            onCycleMood = viewModel::onCycleMood,
            onOpenRadioMap = onOpenRadio,
            onPlayRadioStation = liveRadioViewModel::onPlayStation,
            onRetryLiveRadio = liveRadioViewModel::onRetry,
            onSeeAllArtistsClick = onOpenAllArtists,
            onSeeAllAlbumsClick = onOpenAllAlbums,
            onSelectAlbumFilter = viewModel::onSelectAlbumFilter,
            onOpenLibraryClick = onOpenLibrary,
            onOpenSettingsClick = onOpenSettings,
        )

    Box(modifier = modifier.fillMaxSize()) {
        HomeScreen(
            uiState = uiState,
            liveRadio = liveRadio,
            snackbarHostState = snackbarHostState,
            actions = actions,
            sharedTransitionHost = sharedTransitionHost,
            activeTransitionSection = activeTransitionSection,
            onSelectTransitionSection = { section -> activeTransitionSection = section },
            modifier = Modifier.fillMaxSize(),
        )

        TrackOptionsHost(
            selectedTrack = selectedTrack,
            onDismiss = { selectedTrack = null },
            onShowMessage = showMessage,
            onOpenAlbum = { albumId ->
                activeTransitionSection = null
                onOpenAlbumById(albumId)
            },
            onOpenArtist = { artistId ->
                activeTransitionSection = null
                onOpenArtistById(artistId)
            },
        )
    }
}
