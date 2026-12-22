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

package dev.lscythe.app.timbre.feature.settings.about

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import dev.lscythe.app.timbre.core.ui.i18n.rememberUiTextMessageShower
import dev.lscythe.app.timbre.core.ui.state.CollectEffects
import dev.lscythe.app.timbre.core.ui.webview.rememberTimbreUrlOpener
import dev.zacsweers.metrox.viewmodel.metroViewModel

@Composable
fun SettingsAboutRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AboutViewModel = metroViewModel(),
) {
    val uiState by viewModel.uiState
    val snackbarHostState = remember { SnackbarHostState() }
    val showMessage = rememberUiTextMessageShower(snackbarHostState)
    val openUrl = rememberTimbreUrlOpener()
    var isChangelogSheetOpen by remember { mutableStateOf(false) }
    var isLicenseSheetOpen by remember { mutableStateOf(false) }
    var selectedLibrary by remember { mutableStateOf<AboutLibraryItem?>(null) }

    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is AboutEffect.ShowMessage -> showMessage(effect.message)
            is AboutEffect.OpenUrl -> openUrl(effect.url)
        }
    }

    val openChangelog = {
        isChangelogSheetOpen = true
        viewModel.onLoadChangelog()
    }
    val actions =
        remember(viewModel) {
            AboutScreenActions(
                onCheckForUpdates = viewModel::onCheckForUpdates,
                onOpenChangelog = openChangelog,
                onOpenSourceCode = { viewModel.onOpenUrl(TIMBRE_SOURCE_URL) },
                onReportBug = { viewModel.onOpenUrl(TIMBRE_ISSUES_URL) },
                onOpenPrivacyPolicy = { viewModel.onOpenUrl(TIMBRE_PRIVACY_URL) },
                onHelpTranslate = viewModel::onHelpTranslate,
                onSupportProject = viewModel::onSupportProject,
                onReadFullLicense = { isLicenseSheetOpen = true },
                onSelectLibraryCategory = viewModel::onSelectLibraryCategory,
                onLibraryClick = { library -> selectedLibrary = library },
            )
        }

    AboutScreen(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        actions = actions,
        onBack = onBack,
        modifier = modifier.fillMaxSize(),
    )

    if (isChangelogSheetOpen) {
        AboutChangelogSheet(
            releases = uiState.releases,
            isLoading = uiState.isChangelogLoading,
            hasError = uiState.hasChangelogError,
            onRetry = { viewModel.onLoadChangelog(forceRefresh = true) },
            onOpenUrl = viewModel::onOpenUrl,
            onOpenAllReleases = { viewModel.onOpenUrl(TIMBRE_RELEASES_URL) },
            onDismiss = { isChangelogSheetOpen = false },
        )
    }

    if (isLicenseSheetOpen) {
        AboutLicenseSheet(
            licenseText = uiState.licenseText,
            onDismiss = { isLicenseSheetOpen = false },
        )
    }

    val activeLibrary = selectedLibrary
    if (activeLibrary != null) {
        AboutLibraryDetailSheet(
            library = activeLibrary,
            onOpenWebsite = viewModel::onOpenUrl,
            onDismiss = { selectedLibrary = null },
        )
    }
}
