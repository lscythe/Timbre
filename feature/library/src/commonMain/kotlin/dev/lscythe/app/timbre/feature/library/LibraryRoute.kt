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
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.model.AlbumId
import dev.lscythe.app.timbre.core.model.ArtistId
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.navigation.SharedTransitionHost
import dev.lscythe.app.timbre.core.ui.CollectEffects
import dev.lscythe.app.timbre.core.ui.i18n.rememberUiTextMessageShower
import dev.lscythe.app.timbre.core.ui.model.AlbumUi
import dev.lscythe.app.timbre.core.ui.model.ArtistUi
import dev.lscythe.app.timbre.core.ui.model.PlaylistUi
import dev.lscythe.app.timbre.core.ui.model.TrackUi
import dev.lscythe.app.timbre.core.ui.playlist.CreateEditPlaylistSheet
import dev.lscythe.app.timbre.core.ui.playlist.PlaylistFormDraft
import dev.lscythe.app.timbre.feature.library.sheets.LibraryFilterBottomSheet
import dev.lscythe.app.timbre.feature.library.sheets.LibraryTrackOptionsHost
import dev.zacsweers.metrox.viewmodel.metroViewModel

/**
 * Stateful Library route binding [LibraryViewModel], one-shot effects, sort/create modal sheets,
 * track overflow options, and platform scan/folder launchers to the stateless [LibraryScreen].
 */
@Composable
fun LibraryRoute(
    modifier: Modifier = Modifier,
    sharedTransitionHost: SharedTransitionHost? = null,
    onOpenArtist: ((ArtistUi) -> Unit)? = null,
    onOpenAlbum: ((AlbumUi) -> Unit)? = null,
    onOpenPlaylist: ((PlaylistUi) -> Unit)? = null,
    onOpenLikedSongs: (() -> Unit)? = null,
    onOpenAllSongs: (() -> Unit)? = null,
    onOpenAllAlbums: (() -> Unit)? = null,
    onOpenAllArtists: (() -> Unit)? = null,
    onOpenArtistById: ((ArtistId) -> Unit)? = null,
    onOpenAlbumById: ((AlbumId) -> Unit)? = null,
    viewModel: LibraryViewModel = metroViewModel(),
) {
    val uiState by viewModel.uiState
    val snackbarHostState = remember { SnackbarHostState() }
    var isFilterSheetOpen by rememberSaveable { mutableStateOf(false) }
    var isCreatePlaylistOpen by rememberSaveable { mutableStateOf(false) }
    var selectedTrack by remember { mutableStateOf<TrackUi?>(null) }
    val showMessage = rememberUiTextMessageShower(snackbarHostState)
    val scanActions =
        rememberPlatformScanActions(
            onPermissionResult = viewModel::onAudioPermissionResult,
            onFolderSelect = viewModel::onAddFolder,
        )

    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            LibraryEffect.RequestAudioPermission -> scanActions.requestAudioPermission()
            is LibraryEffect.ShowMessage -> showMessage(effect.message)
        }
    }

    val actions =
        LibraryScreenActions(
            onSelectTab = viewModel::onTabSelected,
            onSearchQueryChange = viewModel::onSearchQueryChanged,
            onRequestScan = viewModel::onScanRequested,
            onRequestPermission = scanActions.requestAudioPermission,
            onPickFolder = scanActions.pickFolder,
            onRemoveFolder = viewModel::onRemoveFolder,
            onTrackClick = viewModel::onTrackClicked,
            onTrackMoreClick = { track -> selectedTrack = track },
            onRecentTrackClick = { id ->
                viewModel.onCatalogAction(LibraryCatalogAction.ClickRecentTrack(id))
            },
            onLikedSongsClick =
                onOpenLikedSongs
                    ?: {
                        viewModel.onCatalogAction(LibraryCatalogAction.ClickLikedSongs)
                    },
            onOpenAllSongs = onOpenAllSongs ?: { viewModel.onTabSelected(LibraryTab.TRACKS) },
            onOpenAllAlbums = onOpenAllAlbums ?: { viewModel.onTabSelected(LibraryTab.ALBUMS) },
            onOpenAllArtists = onOpenAllArtists ?: { viewModel.onTabSelected(LibraryTab.ARTISTS) },
            onAlbumClick = onOpenAlbum ?: viewModel::onAlbumClicked,
            onPlayAlbum = { album ->
                viewModel.onCatalogAction(LibraryCatalogAction.PlayAlbum(album))
            },
            onArtistClick = onOpenArtist ?: viewModel::onArtistClicked,
            onPlaylistClick =
                onOpenPlaylist
                    ?: { playlist ->
                        viewModel.onCatalogAction(LibraryCatalogAction.ClickPlaylist(playlist))
                    },
            onToggleGenreExpanded = { key ->
                viewModel.onCatalogAction(LibraryCatalogAction.ToggleGenreExpanded(key))
            },
            onClearFilter = viewModel::onClearFilter,
            onOpenFilterSheet = { isFilterSheetOpen = true },
            onOpenCreatePlaylist = { isCreatePlaylistOpen = true },
        )

    Box(modifier = modifier.fillMaxSize()) {
        LibraryScreen(
            uiState = uiState,
            snackbarHostState = snackbarHostState,
            actions = actions,
            sharedTransitionHost = sharedTransitionHost,
            modifier = Modifier.fillMaxSize(),
        )

        LibraryRouteModalSheets(
            uiState = uiState,
            isFilterSheetOpen = isFilterSheetOpen,
            isCreatePlaylistOpen = isCreatePlaylistOpen,
            selectedTrack = selectedTrack,
            onUpdateFilterConfig = { transform ->
                viewModel.onCatalogAction(LibraryCatalogAction.UpdateFilterConfig(transform))
            },
            onSelectSourceScope = viewModel::onSourceScopeSelected,
            onResetFilters = {
                viewModel.onCatalogAction(
                    LibraryCatalogAction.ResetFiltersForTab(uiState.selectedTab),
                )
            },
            onCreatePlaylist = { draft ->
                viewModel.onCatalogAction(
                    LibraryCatalogAction.CreatePlaylist(
                        name = draft.name,
                        description = draft.description,
                        artworkUri = draft.artworkUri,
                        primaryGenre = draft.primaryGenre,
                        subgenre = draft.subgenre,
                    ),
                )
            },
            onDismissFilter = { isFilterSheetOpen = false },
            onDismissCreate = { isCreatePlaylistOpen = false },
            onDismissTrackOptions = { selectedTrack = null },
            onShowMessage = showMessage,
            onOpenAlbumById = onOpenAlbumById,
            onOpenArtistById = onOpenArtistById,
        )
    }
}

@Composable
private fun LibraryRouteModalSheets(
    uiState: LibraryUiState,
    isFilterSheetOpen: Boolean,
    isCreatePlaylistOpen: Boolean,
    selectedTrack: TrackUi?,
    onUpdateFilterConfig: ((LibraryFilterConfig) -> LibraryFilterConfig) -> Unit,
    onSelectSourceScope: (SourceId?) -> Unit,
    onResetFilters: () -> Unit,
    onCreatePlaylist: (PlaylistFormDraft) -> Unit,
    onDismissFilter: () -> Unit,
    onDismissCreate: () -> Unit,
    onDismissTrackOptions: () -> Unit,
    onShowMessage: (UiText) -> Unit,
    onOpenAlbumById: ((AlbumId) -> Unit)?,
    onOpenArtistById: ((ArtistId) -> Unit)?,
) {
    if (isFilterSheetOpen) {
        LibraryFilterBottomSheet(
            uiState = uiState,
            onUpdateFilterConfig = onUpdateFilterConfig,
            onSelectSourceScope = onSelectSourceScope,
            onReset = onResetFilters,
            onDismiss = onDismissFilter,
        )
    }

    if (isCreatePlaylistOpen) {
        CreateEditPlaylistSheet(
            onDismiss = onDismissCreate,
            onSubmit = { draft ->
                onDismissCreate()
                onCreatePlaylist(draft)
            },
        )
    }

    LibraryTrackOptionsHost(
        selectedTrack = selectedTrack,
        onDismiss = onDismissTrackOptions,
        onShowMessage = onShowMessage,
        onOpenAlbum = onOpenAlbumById,
        onOpenArtist = onOpenArtistById,
    )
}
