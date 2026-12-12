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

package dev.lscythe.app.timbre.feature.detail.artist

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import dev.lscythe.app.timbre.core.model.AlbumId
import dev.lscythe.app.timbre.core.model.ArtistId
import dev.lscythe.app.timbre.core.navigation.SharedTransitionHost
import dev.lscythe.app.timbre.core.ui.CollectEffects
import dev.lscythe.app.timbre.core.ui.TrackOptionsConfig
import dev.lscythe.app.timbre.core.ui.model.ArtistUi
import dev.lscythe.app.timbre.core.ui.model.TrackUi
import dev.lscythe.app.timbre.feature.detail.artist.component.ArtistOptionsBottomSheet
import dev.lscythe.app.timbre.feature.detail.common.DetailTrackOptionsHost
import dev.zacsweers.metrox.viewmodel.metroViewModel
import kotlinx.coroutines.launch

@Composable
fun ArtistDetailRoute(
    artistId: ArtistId,
    onNavigateBack: () -> Unit,
    onOpenArtist: (ArtistUi) -> Unit,
    onOpenAlbum: (AlbumId) -> Unit,
    modifier: Modifier = Modifier,
    onOpenAllSongs: () -> Unit = {},
    onOpenAllAlbums: () -> Unit = {},
    sharedTransitionHost: SharedTransitionHost? = null,
    viewModel: ArtistDetailViewModel = metroViewModel(),
) {
    SideEffect { viewModel.bindArtist(artistId) }

    val uiState by viewModel.uiState
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    var isOptionsOpen by remember { mutableStateOf(false) }
    var selectedTrack by remember { mutableStateOf<TrackUi?>(null) }

    val showMessage: (String) -> Unit = { message ->
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is ArtistDetailEffect.ShowMessage -> showMessage(effect.message)
        }
    }

    val actions =
        ArtistDetailScreenActions(
            onNavigateBack = onNavigateBack,
            onAction = viewModel::onAction,
            onOpenOptions = { isOptionsOpen = true },
            onOpenTrackOptions = { track -> selectedTrack = track },
            onOpenArtist = onOpenArtist,
            onOpenAlbum = onOpenAlbum,
            onOpenAllSongs = onOpenAllSongs,
            onOpenAllAlbums = onOpenAllAlbums,
        )

    Box(modifier = modifier.fillMaxSize()) {
        ArtistDetailScreen(
            uiState = uiState,
            snackbarHostState = snackbarHostState,
            actions = actions,
            sharedTransitionHost = sharedTransitionHost,
            modifier = Modifier.fillMaxSize(),
        )

        if (isOptionsOpen && uiState.isFound) {
            ArtistOptionsBottomSheet(
                uiState = uiState,
                onAction = viewModel::onAction,
                onDismiss = { isOptionsOpen = false },
            )
        }
    }

    DetailTrackOptionsHost(
        selectedTrack = selectedTrack,
        config = TrackOptionsConfig(isGoToArtistVisible = false),
        onDismiss = { selectedTrack = null },
        onShowMessage = showMessage,
        onOpenAlbum = onOpenAlbum,
    )
}
