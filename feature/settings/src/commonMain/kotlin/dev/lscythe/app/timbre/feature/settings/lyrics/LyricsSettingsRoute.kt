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

package dev.lscythe.app.timbre.feature.settings.lyrics

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import dev.lscythe.app.timbre.core.designsystem.component.sheet.TimbreConfirmSheet
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.settings_lyrics_clear
import dev.lscythe.app.timbre.core.i18n.settings_lyrics_clear_body
import dev.lscythe.app.timbre.core.i18n.settings_lyrics_clear_title
import dev.lscythe.app.timbre.core.ui.i18n.rememberUiTextMessageShower
import dev.lscythe.app.timbre.core.ui.state.CollectEffects
import dev.zacsweers.metrox.viewmodel.metroViewModel
import org.jetbrains.compose.resources.stringResource

@Composable
fun SettingsLyricsRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: LyricsSettingsViewModel = metroViewModel(),
) {
    val uiState by viewModel.uiState
    val snackbarHostState = remember { SnackbarHostState() }
    val showMessage = rememberUiTextMessageShower(snackbarHostState)
    var isConfirmingClear by rememberSaveable { mutableStateOf(false) }
    CollectEffects(viewModel.messages, showMessage)
    val actions =
        remember(viewModel) {
            LyricsSettingsActions(
                onSetOnlineLookup = viewModel::onSetOnlineLookup,
                onSetSourceEnabled = viewModel::onSetSourceEnabled,
                onMoveSource = viewModel::onMoveSource,
                onClear = { isConfirmingClear = true },
            )
        }

    LyricsSettingsScreen(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        actions = actions,
        onBack = onBack,
        modifier = modifier.fillMaxSize(),
    )

    if (isConfirmingClear) {
        TimbreConfirmSheet(
            title = stringResource(I18nRes.string.settings_lyrics_clear_title),
            body = stringResource(I18nRes.string.settings_lyrics_clear_body),
            confirmLabel = stringResource(I18nRes.string.settings_lyrics_clear),
            isDestructive = true,
            onConfirm = {
                isConfirmingClear = false
                viewModel.onClearSaved()
            },
            onDismiss = { isConfirmingClear = false },
        )
    }
}
