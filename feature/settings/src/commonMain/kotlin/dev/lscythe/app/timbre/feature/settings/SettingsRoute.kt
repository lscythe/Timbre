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

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import dev.lscythe.app.timbre.core.ui.i18n.rememberUiTextMessageShower
import dev.zacsweers.metrox.viewmodel.metroViewModel

@Composable
fun SettingsRoute(
    onOpenSources: () -> Unit,
    onOpenAppearance: () -> Unit,
    onOpenQuality: () -> Unit,
    onOpenAbout: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = metroViewModel(),
) {
    val uiState by viewModel.uiState
    val snackbarHostState = remember { SnackbarHostState() }
    val showMessage = rememberUiTextMessageShower(snackbarHostState)

    val hubActions =
        SettingsHubActions(
            onOpenSources = onOpenSources,
            onOpenAppearance = onOpenAppearance,
            onOpenQuality = onOpenQuality,
            onOpenAbout = onOpenAbout,
            onShowComingSoon = showMessage,
        )

    SettingsScreen(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        hubActions = hubActions,
        modifier = modifier.fillMaxSize(),
    )
}

@Composable
fun SettingsAppearanceRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = metroViewModel(),
) {
    val uiState by viewModel.uiState
    SettingsAppearanceScreen(
        uiState = uiState,
        actions = rememberSettingsScreenActions(viewModel),
        onBack = onBack,
        modifier = modifier.fillMaxSize(),
    )
}

@Composable
fun SettingsQualityRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = metroViewModel(),
) {
    val uiState by viewModel.uiState
    SettingsQualityScreen(
        uiState = uiState,
        actions = rememberSettingsScreenActions(viewModel),
        onBack = onBack,
        modifier = modifier.fillMaxSize(),
    )
}

@Composable
fun SettingsAboutRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = metroViewModel(),
) {
    val uiState by viewModel.uiState
    SettingsAboutScreen(
        uiState = uiState,
        onBack = onBack,
        modifier = modifier.fillMaxSize(),
    )
}

@Composable
private fun rememberSettingsScreenActions(viewModel: SettingsViewModel): SettingsScreenActions =
    remember(viewModel) {
        SettingsScreenActions(
            onSelectStreamingQuality = { quality ->
                viewModel.onPreferenceAction(
                    SettingsPreferenceAction.SetStreamingQuality(quality = quality),
                )
            },
            onToggleDataSaver = { enabled ->
                viewModel.onPreferenceAction(
                    SettingsPreferenceAction.SetDataSaver(isEnabled = enabled),
                )
            },
            onSelectThemeMode = { mode ->
                viewModel.onPreferenceAction(
                    SettingsPreferenceAction.SetThemeMode(mode = mode),
                )
            },
            onSelectAppLanguage = viewModel::onSelectAppLanguage,
            onSelectArtworkStyle = { style ->
                viewModel.onPreferenceAction(
                    SettingsPreferenceAction.SetArtworkDisplayStyle(style = style),
                )
            },
        )
    }
