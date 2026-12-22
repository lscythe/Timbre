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

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.designsystem.component.PixelIcon
import dev.lscythe.app.timbre.core.designsystem.component.loading.DotProgressIndicator
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.settings_local_files_access_all_subtitle
import dev.lscythe.app.timbre.core.i18n.settings_local_files_access_folders_subtitle
import dev.lscythe.app.timbre.core.i18n.settings_local_files_access_mode_all
import dev.lscythe.app.timbre.core.i18n.settings_local_files_access_mode_folders
import dev.lscythe.app.timbre.core.i18n.settings_local_files_access_note
import dev.lscythe.app.timbre.core.i18n.settings_local_files_access_off_subtitle
import dev.lscythe.app.timbre.core.i18n.settings_local_files_access_section
import dev.lscythe.app.timbre.core.i18n.settings_local_files_access_title
import dev.lscythe.app.timbre.core.i18n.settings_local_files_action_add_folder_plus
import dev.lscythe.app.timbre.core.i18n.settings_local_files_action_remove
import dev.lscythe.app.timbre.core.i18n.settings_local_files_cd_remove_folder
import dev.lscythe.app.timbre.core.i18n.settings_local_files_cd_scan_now
import dev.lscythe.app.timbre.core.i18n.settings_local_files_folders_empty
import dev.lscythe.app.timbre.core.i18n.settings_local_files_library_section
import dev.lscythe.app.timbre.core.i18n.settings_local_files_local_library_subtitle
import dev.lscythe.app.timbre.core.i18n.settings_local_files_local_library_title
import dev.lscythe.app.timbre.core.i18n.settings_local_files_scan_now_title
import dev.lscythe.app.timbre.core.i18n.settings_local_files_service_subtitle
import dev.lscythe.app.timbre.core.i18n.settings_local_files_status_up_to_date
import dev.lscythe.app.timbre.core.i18n.settings_server_detail_service_title
import dev.lscythe.app.timbre.core.i18n.settings_server_detail_this_source_section
import dev.lscythe.app.timbre.core.i18n.settings_source_status_local_not_scanned
import dev.lscythe.app.timbre.core.i18n.settings_source_status_syncing
import dev.lscythe.app.timbre.core.resources.icons.Close
import dev.lscythe.app.timbre.core.resources.icons.Refresh
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import dev.lscythe.app.timbre.feature.settings.sources.SourceMark
import dev.lscythe.app.timbre.feature.settings.sources.SourceStatus
import dev.lscythe.app.timbre.feature.settings.sources.SourceStatusLine
import dev.lscythe.app.timbre.feature.settings.sources.SourceStatusTone
import dev.lscythe.app.timbre.feature.settings.sources.SourceTrust
import dev.lscythe.app.timbre.feature.settings.sources.SourcesBodyNote
import dev.lscythe.app.timbre.feature.settings.sources.SourcesChevron
import dev.lscythe.app.timbre.feature.settings.sources.SourcesOutlinedButton
import dev.lscythe.app.timbre.feature.settings.sources.SourcesSectionLabel
import dev.lscythe.app.timbre.feature.settings.sources.SourcesSegmentedChoice
import dev.lscythe.app.timbre.feature.settings.sources.SourcesSettingRow
import dev.lscythe.app.timbre.feature.settings.sources.TrustBadge
import dev.lscythe.app.timbre.feature.settings.sources.groupedShape
import dev.lscythe.app.timbre.feature.settings.sources.icon
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import org.jetbrains.compose.resources.stringResource

private const val DASH_SEGMENT_PX = 12f
private const val DASH_GAP_PX = 10f
private const val FOLDERS_EXPAND_MS = 220
private const val FOLDERS_FADE_IN_MS = 200
private const val FOLDERS_SHRINK_MS = 180
private const val FOLDERS_FADE_OUT_MS = 140

private val FolderItemRadius = 16.dp
private val DashedButtonRadius = 18.dp
private val DashedButtonMinHeight = 52.dp
private val CircleActionSize = 48.dp
private val FolderRemoveTouchSize = 48.dp
private val FolderRemoveVisualSize = 40.dp
private val FolderRemoveIconSize = 18.dp
private val ScanIconSize = 20.dp
private val DashedBorderWidth = 1.dp
private val AccessModeOptions: ImmutableList<LocalAccessMode> =
    LocalAccessMode.entries.toImmutableList()

@Composable
internal fun LocalAccessSection(
    uiState: LocalFilesUiState,
    onSelectAccessMode: (LocalAccessMode) -> Unit,
    onAddFolder: (() -> Unit)?,
    onRequestRemoveFolder: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isFoldersMode = uiState.accessMode == LocalAccessMode.PICKED_FOLDERS
    val modeCount = if (isFoldersMode) 2 else 1
    val subtitle =
        when {
            uiState.isPermissionRequired && !isFoldersMode ->
                stringResource(I18nRes.string.settings_local_files_access_off_subtitle)
            isFoldersMode ->
                stringResource(I18nRes.string.settings_local_files_access_folders_subtitle)
            else -> stringResource(I18nRes.string.settings_local_files_access_all_subtitle)
        }

    Column(
        modifier = modifier.fillMaxWidth().padding(top = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SourcesSectionLabel(
            text = stringResource(I18nRes.string.settings_local_files_access_section),
        )
        LocalAccessModeCard(
            subtitle = subtitle,
            selectedMode = uiState.accessMode,
            shape = groupedShape(0, modeCount),
            onSelectAccessMode = onSelectAccessMode,
        )
        AnimatedVisibility(
            visible = isFoldersMode,
            enter =
                expandVertically(animationSpec = tween(FOLDERS_EXPAND_MS)) +
                    fadeIn(animationSpec = tween(FOLDERS_FADE_IN_MS)),
            exit =
                shrinkVertically(animationSpec = tween(FOLDERS_SHRINK_MS)) +
                    fadeOut(animationSpec = tween(FOLDERS_FADE_OUT_MS)),
        ) {
            LocalFoldersCard(
                folders = uiState.folders,
                shape = groupedShape(1, 2),
                onAddFolder = onAddFolder,
                onRequestRemoveFolder = onRequestRemoveFolder,
            )
        }
        SourcesBodyNote(text = stringResource(I18nRes.string.settings_local_files_access_note))
    }
}

@Composable
private fun LocalAccessModeCard(
    subtitle: String,
    selectedMode: LocalAccessMode,
    shape: Shape,
    onSelectAccessMode: (LocalAccessMode) -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = shape,
        color = colorScheme.surfaceContainerLowest,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = stringResource(I18nRes.string.settings_local_files_access_title),
                    style =
                        MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colorScheme.onSurface,
                )
                Text(
                    text = subtitle,
                    style =
                        MaterialTheme.typography.bodySmall.copy(
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                        ),
                    color = colorScheme.onSurfaceVariant,
                )
            }
            SourcesSegmentedChoice(
                options = AccessModeOptions,
                selected = selectedMode,
                label = { mode ->
                    stringResource(
                        when (mode) {
                            LocalAccessMode.ALL_MUSIC ->
                                I18nRes.string.settings_local_files_access_mode_all
                            LocalAccessMode.PICKED_FOLDERS ->
                                I18nRes.string.settings_local_files_access_mode_folders
                        },
                    )
                },
                onSelect = onSelectAccessMode,
            )
        }
    }
}

@Composable
private fun LocalFoldersCard(
    folders: ImmutableList<String>,
    shape: Shape,
    onAddFolder: (() -> Unit)?,
    onRequestRemoveFolder: (String) -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = shape,
        color = colorScheme.surfaceContainerLowest,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (folders.isEmpty()) {
                SourcesBodyNote(
                    text = stringResource(I18nRes.string.settings_local_files_folders_empty),
                    modifier = Modifier.padding(vertical = 4.dp),
                )
            } else {
                folders.forEach { folder ->
                    LocalPickedFolderItem(
                        label = folderLabel(folder),
                        onRemove = { onRequestRemoveFolder(folder) },
                    )
                }
            }
            if (onAddFolder != null) {
                DashedAddFolderButton(onClick = onAddFolder)
            }
        }
    }
}

@Composable
private fun LocalPickedFolderItem(label: String, onRemove: () -> Unit) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier =
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(FolderItemRadius))
                .background(colorScheme.surfaceContainerHigh)
                .padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = label,
            style =
                MaterialTheme.typography.titleSmall.copy(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                ),
            color = colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Box(
            modifier =
                Modifier.size(FolderRemoveTouchSize)
                    .clickable(role = Role.Button, onClick = onRemove),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier =
                    Modifier.size(FolderRemoveVisualSize)
                        .clip(RoundedCornerShape(14.dp))
                        .background(colorScheme.surfaceContainerLowest),
                contentAlignment = Alignment.Center,
            ) {
                PixelIcon(
                    imageVector = TimbreIcons.Close,
                    contentDescription =
                        stringResource(I18nRes.string.settings_local_files_cd_remove_folder, label),
                    tint = colorScheme.onSurface,
                    modifier = Modifier.size(FolderRemoveIconSize),
                )
            }
        }
    }
}

@Composable
private fun DashedAddFolderButton(onClick: () -> Unit) {
    val colorScheme = MaterialTheme.colorScheme
    val borderColor = colorScheme.outlineVariant
    Box(
        modifier =
            Modifier.fillMaxWidth()
                .heightIn(min = DashedButtonMinHeight)
                .clip(RoundedCornerShape(DashedButtonRadius))
                .drawBehind {
                    val strokePx = DashedBorderWidth.toPx()
                    drawRoundRect(
                        color = borderColor,
                        cornerRadius = CornerRadius(DashedButtonRadius.toPx()),
                        style =
                            Stroke(
                                width = strokePx,
                                pathEffect =
                                    PathEffect.dashPathEffect(
                                        floatArrayOf(DASH_SEGMENT_PX, DASH_GAP_PX),
                                    ),
                            ),
                    )
                }
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(I18nRes.string.settings_local_files_action_add_folder_plus),
            style =
                MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                ),
            color = colorScheme.onSurface,
        )
    }
}

@Composable
internal fun LocalLibrarySection(
    uiState: LocalFilesUiState,
    onScan: () -> Unit,
    onOpenLocalLibrary: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(top = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SourcesSectionLabel(
            text = stringResource(I18nRes.string.settings_local_files_library_section),
        )
        LocalScanNowRow(uiState = uiState, shape = groupedShape(0, 2), onScan = onScan)
        SourcesSettingRow(
            title = stringResource(I18nRes.string.settings_local_files_local_library_title),
            subtitle = stringResource(I18nRes.string.settings_local_files_local_library_subtitle),
            shape = groupedShape(1, 2),
            onClick = onOpenLocalLibrary,
        ) {
            SourcesChevron()
        }
    }
}

@Composable
private fun LocalScanNowRow(
    uiState: LocalFilesUiState,
    shape: Shape,
    onScan: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val status = localScanRowStatus(uiState)
    Surface(
        shape = shape,
        color = colorScheme.surfaceContainerLowest,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            LocalScanNowHeader(uiState = uiState, status = status, onScan = onScan)
            AnimatedVisibility(visible = uiState.isScanning) {
                DotProgressIndicator(
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                )
            }
        }
    }
}

@Composable
private fun LocalScanNowHeader(
    uiState: LocalFilesUiState,
    status: SourceStatus,
    onScan: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Text(
                text = stringResource(I18nRes.string.settings_local_files_scan_now_title),
                style =
                    MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                    ),
                color = colorScheme.onSurface,
            )
            SourceStatusLine(status = status)
        }
        LocalScanActionButton(isScanning = uiState.isScanning, onScan = onScan)
    }
}

@Composable
private fun LocalScanActionButton(isScanning: Boolean, onScan: () -> Unit) {
    val colorScheme = MaterialTheme.colorScheme
    val scanCd = stringResource(I18nRes.string.settings_local_files_cd_scan_now)
    Surface(
        onClick = onScan,
        enabled = !isScanning,
        shape = CircleShape,
        color = colorScheme.surfaceContainerHigh,
        contentColor = colorScheme.onSurface,
        modifier = Modifier.size(CircleActionSize).semantics { contentDescription = scanCd },
    ) {
        Box(contentAlignment = Alignment.Center) {
            PixelIcon(
                imageVector = TimbreIcons.Refresh,
                contentDescription = null,
                tint = if (isScanning) colorScheme.onSurfaceVariant else colorScheme.onSurface,
                modifier = Modifier.size(ScanIconSize),
            )
        }
    }
}

private fun localScanRowStatus(uiState: LocalFilesUiState): SourceStatus =
    when {
        uiState.isScanning ->
            SourceStatus(
                text = UiText.Resource(I18nRes.string.settings_source_status_syncing),
                tone = SourceStatusTone.SYNCING,
            )
        uiState.scanError != null ->
            SourceStatus(text = UiText.Dynamic(uiState.scanError), tone = SourceStatusTone.WARNING)
        uiState.lastScan != null ->
            SourceStatus(
                text =
                    UiText.Resource(
                        I18nRes.string.settings_local_files_status_up_to_date,
                        uiState.lastScan.date,
                    ),
                tone = SourceStatusTone.OK,
            )
        else ->
            SourceStatus(
                text = UiText.Resource(I18nRes.string.settings_source_status_local_not_scanned),
                tone = SourceStatusTone.NEUTRAL,
            )
    }

@Composable
internal fun LocalThisSourceSection(
    onRequestRemoveLocalFiles: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(top = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SourcesSectionLabel(
            text = stringResource(I18nRes.string.settings_server_detail_this_source_section),
        )
        SourcesSettingRow(
            title = stringResource(I18nRes.string.settings_server_detail_service_title),
            icon = SourceMark.LOCAL_FILES.icon,
            subtitle = stringResource(I18nRes.string.settings_local_files_service_subtitle),
            shape = groupedShape(0, 1),
        ) {
            TrustBadge(trust = SourceTrust.BUILT_IN)
        }
        SourcesOutlinedButton(
            text = stringResource(I18nRes.string.settings_local_files_action_remove),
            onClick = onRequestRemoveLocalFiles,
            contentColor = MaterialTheme.colorScheme.error,
            modifier = Modifier.padding(top = 12.dp),
        )
    }
}
