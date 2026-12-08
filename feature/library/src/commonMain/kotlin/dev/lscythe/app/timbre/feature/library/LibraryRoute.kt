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

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import dev.lscythe.app.timbre.core.ui.CollectEffects
import dev.zacsweers.metrox.viewmodel.metroViewModel
import kotlinx.coroutines.launch

/**
 * Stateful Library route binding [LibraryViewModel], one-shot effects, and platform scan/folder
 * launchers to the stateless [LibraryScreen].
 */
@Composable
fun LibraryRoute(
    modifier: Modifier = Modifier,
    viewModel: LibraryViewModel = metroViewModel(),
) {
    val uiState by viewModel.uiState
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val scanActions =
        rememberPlatformScanActions(
            onPermissionResult = viewModel::onAudioPermissionResult,
            onFolderSelect = viewModel::onAddFolder,
        )

    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            LibraryEffect.RequestAudioPermission -> {
                scanActions.requestAudioPermission()
            }
            is LibraryEffect.ShowMessage -> {
                coroutineScope.launch { snackbarHostState.showSnackbar(effect.message) }
            }
        }
    }

    LibraryScreen(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onSelectTab = viewModel::onTabSelected,
        onSearchQueryChange = viewModel::onSearchQueryChanged,
        onRequestScan = viewModel::onScanRequested,
        onRequestPermission = scanActions.requestAudioPermission,
        onPickFolder = scanActions.pickFolder,
        onRemoveFolder = viewModel::onRemoveFolder,
        onTrackClick = viewModel::onTrackClicked,
        onAlbumClick = viewModel::onAlbumClicked,
        onArtistClick = viewModel::onArtistClicked,
        onClearFilter = viewModel::onClearFilter,
        modifier = modifier,
    )
}
