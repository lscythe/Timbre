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

package dev.lscythe.app.timbre.feature.search

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import dev.lscythe.app.timbre.core.model.AlbumId
import dev.lscythe.app.timbre.core.model.ArtistId
import dev.lscythe.app.timbre.core.model.PlaylistId
import dev.lscythe.app.timbre.core.navigation.SharedTransitionHost
import dev.lscythe.app.timbre.core.ui.i18n.rememberUiTextMessageShower
import dev.lscythe.app.timbre.core.ui.model.TrackUi
import dev.lscythe.app.timbre.core.ui.state.CollectEffects
import dev.lscythe.app.timbre.core.ui.trackoptions.TrackOptionsHost
import dev.zacsweers.metrox.viewmodel.metroViewModel

/** Stateful Search route binding [SearchViewModel], effects, and track options host. */
@Composable
fun SearchRoute(
    onBack: () -> Unit,
    onOpenAlbum: (AlbumId) -> Unit,
    onOpenArtist: (ArtistId) -> Unit,
    onOpenPlaylist: (PlaylistId) -> Unit,
    modifier: Modifier = Modifier,
    onOpenRadio: () -> Unit = {},
    sharedTransitionHost: SharedTransitionHost? = null,
    onPlayerOverlaySuppressedChange: (Boolean) -> Unit = {},
    viewModel: SearchViewModel = metroViewModel(),
) {
    val uiState by viewModel.uiState
    val isPlayerOverlaySuppressed =
        uiState.phase == SearchPhase.IDLE || uiState.phase == SearchPhase.SUGGESTING
    DisposableEffect(isPlayerOverlaySuppressed, onPlayerOverlaySuppressedChange) {
        onPlayerOverlaySuppressedChange(isPlayerOverlaySuppressed)
        onDispose { onPlayerOverlaySuppressedChange(false) }
    }
    val snackbarHostState = remember { SnackbarHostState() }
    val showMessage = rememberUiTextMessageShower(snackbarHostState)
    var selectedTrack by remember { mutableStateOf<TrackUi?>(null) }

    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is SearchEffect.ShowMessage -> showMessage(effect.message)
        }
    }

    val focusManager = LocalFocusManager.current
    val submitSearch: (String) -> Unit =
        remember(viewModel, focusManager) {
            { query ->
                focusManager.clearFocus()
                viewModel.onSubmitSearch(query)
            }
        }
    val actions =
        remember(viewModel, onBack, onOpenAlbum, onOpenArtist, onOpenPlaylist, onOpenRadio) {
            SearchScreenActions(
                onBackClick = onBack,
                onQueryChange = viewModel::onQueryChanged,
                onClearQuery = { viewModel.onQueryChanged("") },
                onSubmitSearch = submitSearch,
                onVoiceClick = { viewModel.onUpcomingFeatureClick(SearchUpcomingFeature.VOICE) },
                onRecentQueryClick = submitSearch,
                onRemoveRecentQuery = viewModel::onRemoveRecentQuery,
                onClearRecentQueries = viewModel::onClearRecentQueries,
                onSmartChipClick = submitSearch,
                onBrowseMoodClick = { mood -> submitSearch("mood:${mood.queryToken}") },
                onGenreMapClick = {
                    viewModel.onUpcomingFeatureClick(SearchUpcomingFeature.GENRE_MAP)
                },
                onRadioByCityClick = onOpenRadio,
                onSuggestionChipClick = submitSearch,
                onInstantMatchClick = { match ->
                    when (match) {
                        is SearchSuggestionMatchUi.Track -> viewModel.onPlayTrack(match.track.id)
                        is SearchSuggestionMatchUi.Artist -> onOpenArtist(match.artist.id)
                        is SearchSuggestionMatchUi.Album -> onOpenAlbum(match.album.id)
                        is SearchSuggestionMatchUi.Station ->
                            viewModel.onPlayStation(match.station.id)
                    }
                },
                onSelectCategory = viewModel::onSelectCategory,
                onRetryOfflineSource = viewModel::onRetryOfflineSource,
                onTopResultClick = { top ->
                    when (top) {
                        is SearchTopResultUi.Track -> viewModel.onPlayTrack(top.track.id)
                        is SearchTopResultUi.Artist -> onOpenArtist(top.artist.id)
                        is SearchTopResultUi.Album -> onOpenAlbum(top.album.id)
                        is SearchTopResultUi.Playlist -> onOpenPlaylist(top.playlist.id)
                    }
                },
                onTopResultPlayClick = viewModel::onPlayTopResult,
                onTrackClick = { track -> viewModel.onPlayTrack(track.id) },
                onTrackMoreClick = { track -> selectedTrack = track },
                onArtistClick = { artist -> onOpenArtist(artist.id) },
                onAlbumClick = { album -> onOpenAlbum(album.id) },
                onPlaylistClick = { playlist -> onOpenPlaylist(playlist.id) },
                onStationClick = { station -> viewModel.onPlayStation(station.id) },
                onDidYouMeanClick = submitSearch,
                onSearchInvidiousClick = {
                    viewModel.onUpcomingFeatureClick(SearchUpcomingFeature.INVIDIOUS)
                },
                onSearchRadioClick = onOpenRadio,
                onRescanMusicClick = viewModel::onRescanMusicClick,
            )
        }

    Box(modifier = modifier.fillMaxSize()) {
        SearchScreen(
            uiState = uiState,
            snackbarHostState = snackbarHostState,
            actions = actions,
            sharedTransitionHost = sharedTransitionHost,
            modifier = Modifier.fillMaxSize(),
        )

        TrackOptionsHost(
            selectedTrack = selectedTrack,
            onDismiss = { selectedTrack = null },
            onShowMessage = showMessage,
            onOpenAlbum = onOpenAlbum,
            onOpenArtist = onOpenArtist,
        )
    }
}
