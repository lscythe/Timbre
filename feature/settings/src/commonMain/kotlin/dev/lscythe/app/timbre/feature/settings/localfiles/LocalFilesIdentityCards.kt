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

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.designsystem.component.PixelIcon
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.settings_local_files_action_open_settings
import dev.lscythe.app.timbre.core.i18n.settings_local_files_cd_pick_folders
import dev.lscythe.app.timbre.core.i18n.settings_local_files_folders_count
import dev.lscythe.app.timbre.core.i18n.settings_local_files_monogram
import dev.lscythe.app.timbre.core.i18n.settings_local_files_no_access_body_with_tracks
import dev.lscythe.app.timbre.core.i18n.settings_local_files_no_access_eyebrow
import dev.lscythe.app.timbre.core.i18n.settings_local_files_permission_body
import dev.lscythe.app.timbre.core.i18n.settings_local_files_songs_count
import dev.lscythe.app.timbre.core.i18n.settings_local_files_status_no_access
import dev.lscythe.app.timbre.core.i18n.settings_local_files_status_songs_and_folders
import dev.lscythe.app.timbre.core.i18n.settings_source_status_local_not_scanned
import dev.lscythe.app.timbre.core.i18n.settings_source_status_syncing
import dev.lscythe.app.timbre.core.i18n.settings_sources_local_files_kind
import dev.lscythe.app.timbre.core.i18n.settings_sources_local_files_name
import dev.lscythe.app.timbre.core.resources.icons.Folder
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import dev.lscythe.app.timbre.feature.settings.sources.SourceStatus
import dev.lscythe.app.timbre.feature.settings.sources.SourceStatusTone
import dev.lscythe.app.timbre.feature.settings.sources.SourceTitleBlock
import dev.lscythe.app.timbre.feature.settings.sources.SourceTrust
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private val LocalBadgeContainerColor = Color(0xFFE4E1DA)
private val LocalBadgeContentColor = Color(0xFF1C1B1F)
private val IdentityCardRadius = 28.dp
private val NoAccessCardRadius = 24.dp
private val BadgeSize = 52.dp
private val NoAccessActionHeight = 52.dp
private val PickFolderIconSize = 20.dp

@Composable
internal fun LocalIdentityCard(
    uiState: LocalFilesUiState,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(IdentityCardRadius),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier = modifier.fillMaxWidth().padding(top = 8.dp),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            LocalMonogramBadge()
            SourceTitleBlock(
                name = stringResource(I18nRes.string.settings_sources_local_files_name),
                trust = SourceTrust.BUILT_IN,
                kindLabel = stringResource(I18nRes.string.settings_sources_local_files_kind),
                status = localIdentityStatus(uiState),
                isLarge = true,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun LocalMonogramBadge(modifier: Modifier = Modifier) {
    Box(
        modifier =
            modifier
                .size(BadgeSize)
                .background(LocalBadgeContainerColor, MaterialShapes.Cookie12Sided.toShape()),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(I18nRes.string.settings_local_files_monogram),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = LocalBadgeContentColor,
            maxLines = 1,
        )
    }
}

private fun localIdentityStatus(uiState: LocalFilesUiState): SourceStatus =
    when {
        uiState.isPermissionRequired -> {
            SourceStatus(
                text = UiText.Resource(I18nRes.string.settings_local_files_status_no_access),
                tone = SourceStatusTone.WARNING,
            )
        }
        uiState.isScanning -> {
            SourceStatus(
                text = UiText.Resource(I18nRes.string.settings_source_status_syncing),
                tone = SourceStatusTone.SYNCING,
            )
        }
        uiState.lastScan != null -> {
            val songs =
                UiText.Plural(
                    res = I18nRes.plurals.settings_local_files_songs_count,
                    quantity = uiState.lastScan.trackCount,
                    uiState.lastScan.trackCount,
                )
            val text =
                if (uiState.folders.isNotEmpty()) {
                    val folders =
                        UiText.Plural(
                            res = I18nRes.plurals.settings_local_files_folders_count,
                            quantity = uiState.folders.size,
                            uiState.folders.size,
                        )
                    UiText.Resource(
                        I18nRes.string.settings_local_files_status_songs_and_folders,
                        songs,
                        folders,
                    )
                } else {
                    songs
                }
            SourceStatus(text = text, tone = SourceStatusTone.OK)
        }
        else -> {
            SourceStatus(
                text = UiText.Resource(I18nRes.string.settings_source_status_local_not_scanned),
                tone = SourceStatusTone.NEUTRAL,
            )
        }
    }

@Composable
internal fun LocalNoAccessCard(
    trackCount: Int?,
    onOpenSettings: () -> Unit,
    onPickFolders: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(NoAccessCardRadius),
        color = colorScheme.surfaceContainerLowest,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(I18nRes.string.settings_local_files_no_access_eyebrow),
                style =
                    MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp,
                    ),
                color = colorScheme.error,
            )
            Text(
                text =
                    if (trackCount != null && trackCount > 0) {
                        pluralStringResource(
                            I18nRes.plurals.settings_local_files_no_access_body_with_tracks,
                            trackCount,
                            trackCount,
                        )
                    } else {
                        stringResource(I18nRes.string.settings_local_files_permission_body)
                    },
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurface,
            )
            LocalNoAccessActions(onOpenSettings = onOpenSettings, onPickFolders = onPickFolders)
        }
    }
}

@Composable
private fun LocalNoAccessActions(
    onOpenSettings: () -> Unit,
    onPickFolders: (() -> Unit)?,
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            onClick = onOpenSettings,
            shape = CircleShape,
            color = colorScheme.error,
            contentColor = colorScheme.onError,
            modifier = Modifier.weight(1f).height(NoAccessActionHeight),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = stringResource(I18nRes.string.settings_local_files_action_open_settings),
                    style =
                        MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                        ),
                    maxLines = 1,
                )
            }
        }
        if (onPickFolders != null) {
            val pickFoldersCd = stringResource(I18nRes.string.settings_local_files_cd_pick_folders)
            Surface(
                onClick = onPickFolders,
                shape = CircleShape,
                color = colorScheme.surfaceContainerHigh,
                contentColor = colorScheme.onSurface,
                modifier =
                    Modifier.size(NoAccessActionHeight).semantics {
                        contentDescription = pickFoldersCd
                    },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    PixelIcon(
                        imageVector = TimbreIcons.Folder,
                        contentDescription = null,
                        tint = colorScheme.onSurface,
                        modifier = Modifier.size(PickFolderIconSize),
                    )
                }
            }
        }
    }
}
