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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.settings_config_update_action_install
import dev.lscythe.app.timbre.core.i18n.settings_config_update_action_not_now
import dev.lscythe.app.timbre.core.i18n.settings_config_update_auto_install
import dev.lscythe.app.timbre.core.i18n.settings_config_update_changes_section
import dev.lscythe.app.timbre.core.i18n.settings_config_update_title
import dev.lscythe.app.timbre.core.i18n.settings_extensions_action_add_repo
import dev.lscythe.app.timbre.core.i18n.settings_extensions_installed_empty
import dev.lscythe.app.timbre.core.i18n.settings_extensions_installed_header
import dev.lscythe.app.timbre.core.i18n.settings_extensions_intro
import dev.lscythe.app.timbre.core.i18n.settings_extensions_repos_empty
import dev.lscythe.app.timbre.core.i18n.settings_extensions_repos_header
import dev.lscythe.app.timbre.core.i18n.settings_extensions_title
import dev.lscythe.app.timbre.core.i18n.settings_sources_sub_eyebrow
import dev.lscythe.app.timbre.core.ui.PixelSheetDragHandle
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ConfigUpdateSheet(
    update: ConfigUpdateUi,
    onDismiss: () -> Unit,
    onInstall: (isAutoInstallOn: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isAutoInstallOn by rememberSaveable { mutableStateOf(false) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState =
            rememberBottomSheetState(
                initialValue = SheetValue.Hidden,
                enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
            ),
        containerColor = MaterialTheme.colorScheme.background,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { PixelSheetDragHandle() },
        modifier = modifier,
    ) {
        Column(
            modifier =
                Modifier.fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SourcesSectionLabel(text = stringResource(I18nRes.string.settings_config_update_title))
            Text(
                text = update.detail,
                style =
                    MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, lineHeight = 22.sp),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
            SourcesSectionLabel(
                text = stringResource(I18nRes.string.settings_config_update_changes_section),
                modifier = Modifier.padding(top = 8.dp),
            )
            update.changes.forEachIndexed { index, change ->
                SourcesSettingRow(title = change, shape = groupedShape(index, update.changes.size))
            }
            SourcesSettingRow(
                title = stringResource(I18nRes.string.settings_config_update_auto_install),
                shape = groupedShape(0, 1),
                onClick = { isAutoInstallOn = !isAutoInstallOn },
                modifier = Modifier.padding(top = 8.dp),
            ) {
                SettingsMonochromeSwitch(isChecked = isAutoInstallOn, onCheckedChange = null)
            }
            Row(
                modifier = Modifier.padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SourcesOutlinedButton(
                    text = stringResource(I18nRes.string.settings_config_update_action_not_now),
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                )
                SourcesPrimaryButton(
                    text = stringResource(I18nRes.string.settings_config_update_action_install),
                    onClick = { onInstall(isAutoInstallOn) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
internal fun ExtensionsScreen(
    onBack: () -> Unit,
    onAddRepo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SettingsSubScreenScaffold(
        eyebrow = stringResource(I18nRes.string.settings_sources_sub_eyebrow),
        title = stringResource(I18nRes.string.settings_extensions_title),
        onBack = onBack,
        modifier = modifier,
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = subScreenContentPadding(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            extensionsItems(onAddRepo = onAddRepo)
        }
    }
}

private fun LazyListScope.extensionsItems(onAddRepo: () -> Unit) {
    item(key = "intro", contentType = "intro") {
        Text(
            text = stringResource(I18nRes.string.settings_extensions_intro),
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, lineHeight = 22.sp),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 8.dp),
        )
    }
    item(key = "repos", contentType = "section") {
        Column(
            modifier = Modifier.padding(top = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SourcesSectionLabel(
                text = stringResource(I18nRes.string.settings_extensions_repos_header, 0),
            )
            SourcesBodyNote(text = stringResource(I18nRes.string.settings_extensions_repos_empty))
            SourcesPrimaryButton(
                text = stringResource(I18nRes.string.settings_extensions_action_add_repo),
                onClick = onAddRepo,
            )
        }
    }
    item(key = "installed", contentType = "section") {
        Column(
            modifier = Modifier.padding(top = 16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            SourcesSectionLabel(
                text = stringResource(I18nRes.string.settings_extensions_installed_header, 0),
            )
            SourcesBodyNote(
                text = stringResource(I18nRes.string.settings_extensions_installed_empty),
            )
        }
    }
}
