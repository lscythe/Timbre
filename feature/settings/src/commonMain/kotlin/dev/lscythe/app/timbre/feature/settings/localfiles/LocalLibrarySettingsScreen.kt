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

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.designsystem.component.PixelIcon
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.settings_local_library_action_add
import dev.lscythe.app.timbre.core.i18n.settings_local_library_cd_remove_skipped
import dev.lscythe.app.timbre.core.i18n.settings_local_library_cover_art_section
import dev.lscythe.app.timbre.core.i18n.settings_local_library_cover_both
import dev.lscythe.app.timbre.core.i18n.settings_local_library_cover_both_desc
import dev.lscythe.app.timbre.core.i18n.settings_local_library_cover_none
import dev.lscythe.app.timbre.core.i18n.settings_local_library_cover_none_desc
import dev.lscythe.app.timbre.core.i18n.settings_local_library_eyebrow
import dev.lscythe.app.timbre.core.i18n.settings_local_library_file_type_aac
import dev.lscythe.app.timbre.core.i18n.settings_local_library_file_type_flac
import dev.lscythe.app.timbre.core.i18n.settings_local_library_file_type_mp3
import dev.lscythe.app.timbre.core.i18n.settings_local_library_file_type_ogg
import dev.lscythe.app.timbre.core.i18n.settings_local_library_file_type_other
import dev.lscythe.app.timbre.core.i18n.settings_local_library_file_type_wav
import dev.lscythe.app.timbre.core.i18n.settings_local_library_file_types_note
import dev.lscythe.app.timbre.core.i18n.settings_local_library_file_types_section
import dev.lscythe.app.timbre.core.i18n.settings_local_library_import_m3u_subtitle
import dev.lscythe.app.timbre.core.i18n.settings_local_library_import_m3u_title
import dev.lscythe.app.timbre.core.i18n.settings_local_library_playlists_section
import dev.lscythe.app.timbre.core.i18n.settings_local_library_rescan_manual
import dev.lscythe.app.timbre.core.i18n.settings_local_library_rescan_manual_desc
import dev.lscythe.app.timbre.core.i18n.settings_local_library_rescan_on_change
import dev.lscythe.app.timbre.core.i18n.settings_local_library_rescan_on_change_desc
import dev.lscythe.app.timbre.core.i18n.settings_local_library_rescan_on_launch
import dev.lscythe.app.timbre.core.i18n.settings_local_library_rescan_on_launch_desc
import dev.lscythe.app.timbre.core.i18n.settings_local_library_rescan_section
import dev.lscythe.app.timbre.core.i18n.settings_local_library_screen_title
import dev.lscythe.app.timbre.core.i18n.settings_local_library_skipped_note
import dev.lscythe.app.timbre.core.i18n.settings_local_library_skipped_section
import dev.lscythe.app.timbre.core.preferences.LocalAudioFileType
import dev.lscythe.app.timbre.core.preferences.LocalCoverArtPreference
import dev.lscythe.app.timbre.core.preferences.LocalRescanSchedule
import dev.lscythe.app.timbre.core.resources.icons.Close
import dev.lscythe.app.timbre.core.resources.icons.Folder
import dev.lscythe.app.timbre.core.resources.icons.PlaylistAdd
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import dev.lscythe.app.timbre.core.ui.performance.TrackScrollJank
import dev.lscythe.app.timbre.feature.settings.common.SettingsSubScreenScaffold
import dev.lscythe.app.timbre.feature.settings.common.subScreenContentPadding
import dev.lscythe.app.timbre.feature.settings.hub.SettingsMonochromeSwitch
import dev.lscythe.app.timbre.feature.settings.sources.SourcesBodyNote
import dev.lscythe.app.timbre.feature.settings.sources.SourcesOutlinedButton
import dev.lscythe.app.timbre.feature.settings.sources.SourcesSectionLabel
import dev.lscythe.app.timbre.feature.settings.sources.SourcesSegmentedChoice
import dev.lscythe.app.timbre.feature.settings.sources.SourcesSettingRow
import dev.lscythe.app.timbre.feature.settings.sources.groupedShape
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.toImmutableList
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private val RemoveIconTouchSize = 48.dp
private val RemoveIconSize = 18.dp
private val RescanOptions: ImmutableList<LocalRescanSchedule> =
    LocalRescanSchedule.entries.toImmutableList()
private val CoverArtOptions: ImmutableList<LocalCoverArtPreference> =
    LocalCoverArtPreference.entries.toImmutableList()

@Composable
internal fun LocalLibrarySettingsScreen(
    uiState: LocalLibrarySettingsUiState,
    actions: LocalLibrarySettingsActions,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    TrackScrollJank(scrollableState = listState, stateName = "settings:local-library")
    SettingsSubScreenScaffold(
        eyebrow = stringResource(I18nRes.string.settings_local_library_eyebrow),
        title = stringResource(I18nRes.string.settings_local_library_screen_title),
        onBack = onBack,
        modifier = modifier,
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = subScreenContentPadding(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "skipped", contentType = "skipped") {
                SkippedFoldersSection(
                    skippedFolders = uiState.skippedFolders,
                    onPickFolder = actions.onPickSkippedFolder,
                    onRemove = actions.onRemoveSkippedFolder,
                )
            }
            item(key = "rescan", contentType = "choice") {
                ChoicePreferenceCard(
                    sectionRes = I18nRes.string.settings_local_library_rescan_section,
                    options = RescanOptions,
                    selected = uiState.rescanSchedule,
                    labelRes = LocalRescanSchedule::labelRes,
                    descriptionRes = uiState.rescanSchedule.descriptionRes(),
                    onSelect = actions.onSelectRescanSchedule,
                )
            }
            item(key = "file_types", contentType = "file_types") {
                FileTypesSection(
                    enabledTypes = uiState.enabledFileTypes,
                    onToggle = actions.onToggleFileType,
                )
            }
            item(key = "cover_art", contentType = "choice") {
                ChoicePreferenceCard(
                    sectionRes = I18nRes.string.settings_local_library_cover_art_section,
                    options = CoverArtOptions,
                    selected = uiState.coverArtPreference,
                    labelRes = LocalCoverArtPreference::labelRes,
                    descriptionRes = uiState.coverArtPreference.descriptionRes(),
                    onSelect = actions.onSelectCoverArtPreference,
                )
            }
            item(key = "playlists", contentType = "playlists") {
                PlaylistsSection(
                    isEnabled = uiState.isImportM3uPlaylistsEnabled,
                    onToggle = actions.onToggleImportM3uPlaylists,
                )
            }
        }
    }
}

@Composable
private fun SkippedFoldersSection(
    skippedFolders: ImmutableList<String>,
    onPickFolder: (() -> Unit)?,
    onRemove: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SourcesSectionLabel(
            text = stringResource(I18nRes.string.settings_local_library_skipped_section),
        )
        skippedFolders.forEachIndexed { index, folder ->
            SourcesSettingRow(
                title = folder,
                icon = TimbreIcons.Folder,
                shape = groupedShape(index, skippedFolders.size),
            ) {
                Box(
                    modifier =
                        Modifier.size(RemoveIconTouchSize)
                            .clickable(role = Role.Button, onClick = { onRemove(folder) }),
                    contentAlignment = Alignment.Center,
                ) {
                    PixelIcon(
                        imageVector = TimbreIcons.Close,
                        contentDescription =
                            stringResource(
                                I18nRes.string.settings_local_library_cd_remove_skipped,
                                folder,
                            ),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(RemoveIconSize),
                    )
                }
            }
        }
        onPickFolder?.let { pickFolder ->
            SourcesOutlinedButton(
                text = stringResource(I18nRes.string.settings_local_library_action_add),
                onClick = pickFolder,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        SourcesBodyNote(text = stringResource(I18nRes.string.settings_local_library_skipped_note))
    }
}

@Composable
private fun <T> ChoicePreferenceCard(
    sectionRes: StringResource,
    options: ImmutableList<T>,
    selected: T,
    labelRes: (T) -> StringResource,
    descriptionRes: StringResource,
    onSelect: (T) -> Unit,
) {
    Column(
        modifier = Modifier.padding(top = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SourcesSectionLabel(text = stringResource(sectionRes))
        Surface(
            shape = groupedShape(0, 1),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SourcesSegmentedChoice(
                    options = options,
                    selected = selected,
                    label = { option -> stringResource(labelRes(option)) },
                    onSelect = onSelect,
                )
                Text(
                    text = stringResource(descriptionRes),
                    style =
                        MaterialTheme.typography.bodySmall.copy(
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                        ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun FileTypesSection(
    enabledTypes: ImmutableSet<LocalAudioFileType>,
    onToggle: (LocalAudioFileType) -> Unit,
) {
    val entries = LocalAudioFileType.entries
    Column(
        modifier = Modifier.padding(top = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SourcesSectionLabel(
            text = stringResource(I18nRes.string.settings_local_library_file_types_section),
        )
        entries.forEachIndexed { index, fileType ->
            val isChecked = fileType in enabledTypes
            SourcesSettingRow(
                title = stringResource(fileType.labelRes()),
                shape = groupedShape(index, entries.size),
                onClick = { onToggle(fileType) },
            ) {
                SettingsMonochromeSwitch(isChecked = isChecked, onCheckedChange = null)
            }
        }
        SourcesBodyNote(
            text = stringResource(I18nRes.string.settings_local_library_file_types_note),
        )
    }
}

@Composable
private fun PlaylistsSection(isEnabled: Boolean, onToggle: (Boolean) -> Unit) {
    Column(
        modifier = Modifier.padding(top = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SourcesSectionLabel(
            text = stringResource(I18nRes.string.settings_local_library_playlists_section),
        )
        SourcesSettingRow(
            title = stringResource(I18nRes.string.settings_local_library_import_m3u_title),
            icon = TimbreIcons.PlaylistAdd,
            subtitle = stringResource(I18nRes.string.settings_local_library_import_m3u_subtitle),
            shape = groupedShape(0, 1),
            onClick = { onToggle(!isEnabled) },
        ) {
            SettingsMonochromeSwitch(isChecked = isEnabled, onCheckedChange = null)
        }
    }
}

private fun LocalRescanSchedule.labelRes(): StringResource =
    when (this) {
        LocalRescanSchedule.ON_CHANGE -> I18nRes.string.settings_local_library_rescan_on_change
        LocalRescanSchedule.ON_LAUNCH -> I18nRes.string.settings_local_library_rescan_on_launch
        LocalRescanSchedule.MANUAL_ONLY -> I18nRes.string.settings_local_library_rescan_manual
    }

private fun LocalRescanSchedule.descriptionRes(): StringResource =
    when (this) {
        LocalRescanSchedule.ON_CHANGE -> I18nRes.string.settings_local_library_rescan_on_change_desc
        LocalRescanSchedule.ON_LAUNCH -> I18nRes.string.settings_local_library_rescan_on_launch_desc
        LocalRescanSchedule.MANUAL_ONLY -> I18nRes.string.settings_local_library_rescan_manual_desc
    }

private fun LocalAudioFileType.labelRes(): StringResource =
    when (this) {
        LocalAudioFileType.MP3 -> I18nRes.string.settings_local_library_file_type_mp3
        LocalAudioFileType.FLAC -> I18nRes.string.settings_local_library_file_type_flac
        LocalAudioFileType.WAV -> I18nRes.string.settings_local_library_file_type_wav
        LocalAudioFileType.AAC -> I18nRes.string.settings_local_library_file_type_aac
        LocalAudioFileType.OGG -> I18nRes.string.settings_local_library_file_type_ogg
        LocalAudioFileType.OTHER -> I18nRes.string.settings_local_library_file_type_other
    }

private fun LocalCoverArtPreference.labelRes(): StringResource =
    when (this) {
        LocalCoverArtPreference.EMBEDDED_AND_FOLDER ->
            I18nRes.string.settings_local_library_cover_both
        LocalCoverArtPreference.NONE -> I18nRes.string.settings_local_library_cover_none
    }

private fun LocalCoverArtPreference.descriptionRes(): StringResource =
    when (this) {
        LocalCoverArtPreference.EMBEDDED_AND_FOLDER ->
            I18nRes.string.settings_local_library_cover_both_desc
        LocalCoverArtPreference.NONE -> I18nRes.string.settings_local_library_cover_none_desc
    }
