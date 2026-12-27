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

package dev.lscythe.app.timbre.feature.library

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
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.library_message_coming_soon
import dev.lscythe.app.timbre.core.model.AlbumId
import dev.lscythe.app.timbre.core.model.ArtistId
import dev.lscythe.app.timbre.core.ui.i18n.rememberUiTextMessageShower
import dev.lscythe.app.timbre.core.ui.model.AlbumUi
import dev.lscythe.app.timbre.core.ui.model.ArtistUi
import dev.lscythe.app.timbre.core.ui.model.PlaylistUi
import dev.lscythe.app.timbre.core.ui.model.TrackUi
import dev.lscythe.app.timbre.core.ui.playlist.CreateEditPlaylistSheet
import dev.lscythe.app.timbre.core.ui.state.CollectEffects
import dev.lscythe.app.timbre.core.ui.trackoptions.TrackOptionsHost
import dev.zacsweers.metrox.viewmodel.metroViewModel

@Composable
fun LibraryRoute(
    modifier: Modifier = Modifier,
    onOpenArtist: (ArtistUi) -> Unit = {},
    onOpenAlbum: (AlbumUi) -> Unit = {},
    onOpenPlaylist: (PlaylistUi) -> Unit = {},
    onOpenLikedSongs: () -> Unit = {},
    onOpenHistory: () -> Unit = {},
    onOpenArtistById: ((ArtistId) -> Unit)? = null,
    onOpenAlbumById: ((AlbumId) -> Unit)? = null,
    onOpenSources: () -> Unit = {},
    onOpenLocalFiles: () -> Unit = {},
    viewModel: LibraryViewModel = metroViewModel(),
) {
    val uiState by viewModel.uiState
    val snackbarHostState = remember { SnackbarHostState() }
    var isCreatePlaylistOpen by rememberSaveable { mutableStateOf(false) }
    var selectedTrack by remember { mutableStateOf<TrackUi?>(null) }
    val showMessage = rememberUiTextMessageShower(snackbarHostState)
    val showComingSoon = {
        showMessage(UiText.Resource(I18nRes.string.library_message_coming_soon))
    }

    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is LibraryEffect.ShowMessage -> showMessage(effect.message)
            is LibraryEffect.OpenAlbum -> onOpenAlbumById?.invoke(effect.albumId)
            is LibraryEffect.OpenArtist -> onOpenArtistById?.invoke(effect.artistId)
        }
    }

    val actions =
        LibraryScreenActions(
            onSearchQueryChange = viewModel::onSearchQueryChanged,
            onOpenHistory = onOpenHistory,
            onChipSelected = viewModel::onChipSelected,
            onChipCleared = viewModel::onChipCleared,
            onSubChipSelected = viewModel::onSubChipSelected,
            onSortSelected = viewModel::onSortSelected,
            onLayoutSelected = viewModel::onLayoutSelected,
            onSourceSelected = viewModel::onSourceSelected,
            onTrackClick = viewModel::onTrackClicked,
            onTrackMoreClick = { track -> selectedTrack = track },
            onLikedSongsClick = onOpenLikedSongs,
            onPlaylistClick = onOpenPlaylist,
            onAlbumClick = onOpenAlbum,
            onArtistClick = onOpenArtist,
            onShuffleAll = viewModel::onShuffleAll,
            onNewPlaylist = { isCreatePlaylistOpen = true },
            onTasteMatch = showComingSoon,
            onMix = showComingSoon,
            onAddSource = onOpenSources,
            onScanDevice = onOpenLocalFiles,
            onRefresh = viewModel::onRefresh,
        )

    Box(modifier = modifier.fillMaxSize()) {
        LibraryScreen(
            uiState = uiState,
            snackbarHostState = snackbarHostState,
            actions = actions,
            modifier = Modifier.fillMaxSize(),
        )

        if (isCreatePlaylistOpen) {
            CreateEditPlaylistSheet(
                onDismiss = { isCreatePlaylistOpen = false },
                onSubmit = { draft ->
                    isCreatePlaylistOpen = false
                    viewModel.onCreatePlaylist(draft)
                },
            )
        }

        TrackOptionsHost(
            selectedTrack = selectedTrack,
            onDismiss = { selectedTrack = null },
            onShowMessage = showMessage,
            onOpenAlbum = onOpenAlbumById,
            onOpenArtist = onOpenArtistById,
        )
    }
}
