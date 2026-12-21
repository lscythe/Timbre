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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.lscythe.app.timbre.core.designsystem.component.TimbrePullToRefreshBox
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.settings_local_files_action_remove
import dev.lscythe.app.timbre.core.i18n.settings_local_files_remove_folder_body
import dev.lscythe.app.timbre.core.i18n.settings_local_files_remove_folder_confirm
import dev.lscythe.app.timbre.core.i18n.settings_local_files_remove_folder_title
import dev.lscythe.app.timbre.core.i18n.settings_local_files_remove_sheet_body_empty
import dev.lscythe.app.timbre.core.i18n.settings_local_files_remove_sheet_body_with_tracks
import dev.lscythe.app.timbre.core.i18n.settings_local_files_remove_sheet_title
import dev.lscythe.app.timbre.core.i18n.settings_local_files_screen_title
import dev.lscythe.app.timbre.core.i18n.settings_sources_sub_eyebrow
import dev.lscythe.app.timbre.core.ui.LocalSnackbarBottomPadding
import dev.lscythe.app.timbre.core.ui.TimbreConfirmSheet
import dev.lscythe.app.timbre.core.ui.TrackScrollJank
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LocalFilesScreen(
    uiState: LocalFilesUiState,
    snackbarHostState: SnackbarHostState,
    actions: LocalFilesScreenActions,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    var pendingRemoveFolder by rememberSaveable { mutableStateOf<String?>(null) }
    var isRemoveLocalSheetOpen by rememberSaveable { mutableStateOf(false) }
    TrackScrollJank(scrollableState = listState, stateName = "settings:local-files")
    SettingsSubScreenScaffold(
        eyebrow = stringResource(I18nRes.string.settings_sources_sub_eyebrow),
        title = stringResource(I18nRes.string.settings_local_files_screen_title),
        onBack = onBack,
        modifier = modifier,
    ) {
        TimbrePullToRefreshBox(
            isRefreshing = uiState.isScanning,
            onRefresh = actions.onScan,
            modifier = Modifier.fillMaxSize(),
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = subScreenContentPadding(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item(key = "identity", contentType = "identity") {
                    LocalIdentityCard(uiState = uiState)
                }
                if (uiState.isPermissionRequired) {
                    item(key = "no_access", contentType = "no_access") {
                        LocalNoAccessCard(
                            trackCount = uiState.lastScan?.trackCount,
                            onOpenSettings = actions.onOpenAppSettings ?: actions.onGrantAccess,
                            onPickFolders = actions.onAddFolder,
                        )
                    }
                }
                item(key = "access", contentType = "access") {
                    LocalAccessSection(
                        uiState = uiState,
                        onSelectAccessMode = actions.onSelectAccessMode,
                        onAddFolder = actions.onAddFolder,
                        onRequestRemoveFolder = { folder -> pendingRemoveFolder = folder },
                    )
                }
                item(key = "library", contentType = "library") {
                    LocalLibrarySection(
                        uiState = uiState,
                        onScan = actions.onScan,
                        onOpenLocalLibrary = actions.onOpenLocalLibrary,
                    )
                }
                item(key = "this_source", contentType = "this_source") {
                    LocalThisSourceSection(
                        onRequestRemoveLocalFiles = { isRemoveLocalSheetOpen = true },
                    )
                }
            }
        }
        SnackbarHost(
            hostState = snackbarHostState,
            modifier =
                Modifier.align(Alignment.BottomCenter)
                    .padding(bottom = LocalSnackbarBottomPadding.current),
        )
    }

    val folderToRemove = pendingRemoveFolder
    if (folderToRemove != null) {
        TimbreConfirmSheet(
            title = stringResource(I18nRes.string.settings_local_files_remove_folder_title),
            body =
                stringResource(
                    I18nRes.string.settings_local_files_remove_folder_body,
                    folderLabel(folderToRemove),
                ),
            confirmLabel =
                stringResource(I18nRes.string.settings_local_files_remove_folder_confirm),
            onConfirm = {
                pendingRemoveFolder = null
                actions.onRemoveFolder(folderToRemove)
            },
            onDismiss = { pendingRemoveFolder = null },
        )
    }

    if (isRemoveLocalSheetOpen) {
        val trackCount = uiState.lastScan?.trackCount
        val body =
            if (trackCount != null && trackCount > 0) {
                pluralStringResource(
                    I18nRes.plurals.settings_local_files_remove_sheet_body_with_tracks,
                    trackCount,
                    trackCount,
                )
            } else {
                stringResource(I18nRes.string.settings_local_files_remove_sheet_body_empty)
            }
        TimbreConfirmSheet(
            title = stringResource(I18nRes.string.settings_local_files_remove_sheet_title),
            body = body,
            confirmLabel = stringResource(I18nRes.string.settings_local_files_action_remove),
            isDestructive = true,
            onConfirm = {
                isRemoveLocalSheetOpen = false
                actions.onRemoveLocalFiles()
            },
            onDismiss = { isRemoveLocalSheetOpen = false },
        )
    }
}
