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

package dev.lscythe.app.timbre.feature.settings

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import dev.lscythe.app.timbre.core.ui.CollectEffects
import dev.lscythe.app.timbre.core.ui.i18n.rememberUiTextMessageShower
import dev.zacsweers.metrox.viewmodel.metroViewModel

@Composable
fun LocalFilesRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: LocalFilesViewModel = metroViewModel(),
) {
    val uiState by viewModel.uiState
    val snackbarHostState = remember { SnackbarHostState() }
    val showMessage = rememberUiTextMessageShower(snackbarHostState)
    val platformActions =
        rememberPlatformScanActions(
            onPermissionResult = viewModel::onAudioPermissionResult,
            onFolderSelect = viewModel::onAddFolder,
        )
    val releaseFolder = rememberReleaseFolder()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            LocalFilesEffect.RequestAudioPermission -> platformActions.requestAudioPermission()
            is LocalFilesEffect.ShowMessage -> showMessage(effect.message)
        }
    }
    val actions =
        remember(viewModel, platformActions, releaseFolder) {
            LocalFilesScreenActions(
                onScan = viewModel::onScanRequested,
                onGrantAccess = platformActions.requestAudioPermission,
                onAddFolder = platformActions.pickFolder,
                onRemoveFolder = { folder ->
                    releaseFolder(folder)
                    viewModel.onRemoveFolder(folder)
                },
            )
        }

    LocalFilesScreen(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        actions = actions,
        onBack = onBack,
        modifier = modifier,
    )
}
