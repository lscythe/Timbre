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

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.lscythe.app.timbre.core.designsystem.component.PixelIcon
import dev.lscythe.app.timbre.core.designsystem.theme.TimbreSpacing
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.settings_local_files_action_add_folder
import dev.lscythe.app.timbre.core.i18n.settings_local_files_action_scan
import dev.lscythe.app.timbre.core.i18n.settings_local_files_action_scanning
import dev.lscythe.app.timbre.core.i18n.settings_local_files_cd_remove_folder
import dev.lscythe.app.timbre.core.i18n.settings_local_files_folders_empty
import dev.lscythe.app.timbre.core.i18n.settings_local_files_folders_section
import dev.lscythe.app.timbre.core.i18n.settings_local_files_last_scan
import dev.lscythe.app.timbre.core.i18n.settings_local_files_not_scanned
import dev.lscythe.app.timbre.core.i18n.settings_local_files_permission_action
import dev.lscythe.app.timbre.core.i18n.settings_local_files_permission_body
import dev.lscythe.app.timbre.core.i18n.settings_local_files_permission_title
import dev.lscythe.app.timbre.core.i18n.settings_local_files_scan_failed
import dev.lscythe.app.timbre.core.i18n.settings_local_files_scan_section
import dev.lscythe.app.timbre.core.i18n.settings_sources_local_files_name
import dev.lscythe.app.timbre.core.i18n.settings_sources_sub_eyebrow
import dev.lscythe.app.timbre.core.resources.icons.Close
import dev.lscythe.app.timbre.core.resources.icons.Folder
import dev.lscythe.app.timbre.core.resources.icons.Scan
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import dev.lscythe.app.timbre.core.ui.LocalSnackbarBottomPadding
import dev.lscythe.app.timbre.core.ui.TrackScrollJank
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private val LocalFilesBottomClearance = 140.dp
private const val SECTION_LABEL = "section_label"

@Immutable
data class LocalFilesScreenActions(
    val onScan: () -> Unit,
    val onGrantAccess: () -> Unit,
    val onAddFolder: (() -> Unit)?,
    val onRemoveFolder: (String) -> Unit,
)

@Composable
internal fun LocalFilesScreen(
    uiState: LocalFilesUiState,
    snackbarHostState: SnackbarHostState,
    actions: LocalFilesScreenActions,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    TrackScrollJank(scrollableState = listState, stateName = "settings:local-files")
    SettingsSubScreenScaffold(
        eyebrow = stringResource(I18nRes.string.settings_sources_sub_eyebrow),
        title = stringResource(I18nRes.string.settings_sources_local_files_name).uppercase(),
        onBack = onBack,
        modifier = modifier,
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding =
                PaddingValues(
                    start = TimbreSpacing.Medium,
                    end = TimbreSpacing.Medium,
                    top = TimbreSpacing.Small,
                    bottom = LocalFilesBottomClearance,
                ),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            scanSection(uiState = uiState, actions = actions)
            if (uiState.isPermissionRequired) {
                item(key = "permission", contentType = "permission") {
                    PermissionCard(onGrantAccess = actions.onGrantAccess)
                }
            }
            foldersSection(uiState = uiState, actions = actions)
        }
        SnackbarHost(
            hostState = snackbarHostState,
            modifier =
                Modifier.align(Alignment.BottomCenter)
                    .padding(bottom = LocalSnackbarBottomPadding.current),
        )
    }
}

private fun LazyListScope.scanSection(
    uiState: LocalFilesUiState,
    actions: LocalFilesScreenActions,
) {
    item(key = "scan_label", contentType = SECTION_LABEL) {
        SourcesSectionLabel(text = stringResource(I18nRes.string.settings_local_files_scan_section))
    }
    item(key = "scan_button", contentType = "scan_button") {
        ScanButtonRow(isScanning = uiState.isScanning, onScan = actions.onScan)
    }
    item(key = "last_scan", contentType = "body_note") {
        SourcesBodyNote(text = lastScanText(uiState.lastScan))
    }
    uiState.scanError?.let { error ->
        item(key = "scan_error", contentType = "notice") {
            SourcesNotice(
                text = stringResource(I18nRes.string.settings_local_files_scan_failed, error),
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Composable
private fun lastScanText(lastScan: LastLocalScanUi?): String =
    if (lastScan == null) {
        stringResource(I18nRes.string.settings_local_files_not_scanned)
    } else {
        pluralStringResource(
            I18nRes.plurals.settings_local_files_last_scan,
            lastScan.trackCount,
            lastScan.trackCount,
            lastScan.date,
        )
    }

@Composable
private fun ScanButtonRow(isScanning: Boolean, onScan: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.padding(horizontal = 8.dp),
    ) {
        SourcesPillButton(
            text =
                stringResource(
                    if (isScanning) {
                        I18nRes.string.settings_local_files_action_scanning
                    } else {
                        I18nRes.string.settings_local_files_action_scan
                    },
                ),
            onClick = onScan,
            isProminent = true,
            isEnabled = !isScanning,
        )
        if (isScanning) {
            CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
        }
    }
}

@Composable
private fun PermissionCard(onGrantAccess: () -> Unit) {
    Surface(
        shape = groupedShape(0, 1),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PermissionExplanation()
            SourcesPillButton(
                text = stringResource(I18nRes.string.settings_local_files_permission_action),
                onClick = onGrantAccess,
                isProminent = true,
            )
        }
    }
}

@Composable
private fun PermissionExplanation() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SourcesLeadingIcon(icon = TimbreIcons.Scan)
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = stringResource(I18nRes.string.settings_local_files_permission_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(I18nRes.string.settings_local_files_permission_body),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun LazyListScope.foldersSection(
    uiState: LocalFilesUiState,
    actions: LocalFilesScreenActions,
) {
    item(key = "folders_label", contentType = SECTION_LABEL) {
        SourcesSectionLabel(
            text = stringResource(I18nRes.string.settings_local_files_folders_section),
            modifier = Modifier.padding(top = 16.dp),
        )
    }
    if (uiState.folders.isEmpty()) {
        item(key = "folders_empty", contentType = "body_note") {
            SourcesBodyNote(
                text = stringResource(I18nRes.string.settings_local_files_folders_empty),
            )
        }
    }
    items(
        items = uiState.folders,
        key = { folder -> "folder_$folder" },
        contentType = { "folder" },
    ) { folder ->
        val index = uiState.folders.indexOf(folder)
        FolderRow(
            label = folderLabel(folder),
            shapeIndex = index,
            count = uiState.folders.size,
            onRemove = { actions.onRemoveFolder(folder) },
        )
    }
    actions.onAddFolder?.let { onAddFolder ->
        item(key = "add_folder", contentType = "add_folder") {
            SourcesOutlinedButton(
                text = stringResource(I18nRes.string.settings_local_files_action_add_folder),
                onClick = onAddFolder,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}

@Composable
private fun FolderRow(label: String, shapeIndex: Int, count: Int, onRemove: () -> Unit) {
    SourcesSettingRow(
        title = label,
        icon = TimbreIcons.Folder,
        shape = groupedShape(shapeIndex, count),
    ) {
        Box(
            modifier = Modifier.size(40.dp).clickable(role = Role.Button, onClick = onRemove),
            contentAlignment = Alignment.Center,
        ) {
            PixelIcon(
                imageVector = TimbreIcons.Close,
                contentDescription =
                    stringResource(I18nRes.string.settings_local_files_cd_remove_folder, label),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
