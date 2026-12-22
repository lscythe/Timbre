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

package dev.lscythe.app.timbre.feature.settings.localfiles

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import dev.lscythe.app.timbre.core.ui.state.CollectEffects
import dev.zacsweers.metrox.viewmodel.metroViewModel

@Composable
fun LocalLibrarySettingsRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: LocalLibrarySettingsViewModel = metroViewModel(),
) {
    val uiState by viewModel.uiState
    val releaseFolder = rememberReleaseFolder()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is LocalLibrarySettingsEffect.ReleaseFolder -> releaseFolder(effect.folder)
        }
    }
    val platformActions =
        rememberPlatformScanActions(
            onPermissionResult = {},
            onFolderSelect = viewModel::onSkippedFolderPicked,
        )
    val actions =
        remember(viewModel, platformActions) {
            LocalLibrarySettingsActions(
                onPickSkippedFolder = platformActions.pickFolder,
                onRemoveSkippedFolder = viewModel::onRemoveSkippedFolder,
                onSelectRescanSchedule = viewModel::onSelectRescanSchedule,
                onToggleFileType = viewModel::onToggleFileType,
                onSelectCoverArtPreference = viewModel::onSelectCoverArtPreference,
                onToggleImportM3uPlaylists = viewModel::onToggleImportM3uPlaylists,
            )
        }

    LocalLibrarySettingsScreen(
        uiState = uiState,
        actions = actions,
        onBack = onBack,
        modifier = modifier,
    )
}
