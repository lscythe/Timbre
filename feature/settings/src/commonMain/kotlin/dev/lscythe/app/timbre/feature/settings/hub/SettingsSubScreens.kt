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

package dev.lscythe.app.timbre.feature.settings.hub

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dev.lscythe.app.timbre.core.designsystem.theme.TimbreSpacing
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.settings_appearance_language_section
import dev.lscythe.app.timbre.core.i18n.settings_appearance_theme_mode_section
import dev.lscythe.app.timbre.core.i18n.settings_bento_appearance_eyebrow
import dev.lscythe.app.timbre.core.i18n.settings_header_title
import dev.lscythe.app.timbre.core.i18n.settings_language_code_english
import dev.lscythe.app.timbre.core.i18n.settings_language_code_system
import dev.lscythe.app.timbre.core.i18n.settings_language_english
import dev.lscythe.app.timbre.core.i18n.settings_language_system
import dev.lscythe.app.timbre.core.i18n.settings_quality_title
import dev.lscythe.app.timbre.core.i18n.settings_theme_mode_dark
import dev.lscythe.app.timbre.core.i18n.settings_theme_mode_light
import dev.lscythe.app.timbre.core.i18n.settings_theme_mode_system
import dev.lscythe.app.timbre.core.preferences.AppLanguage
import dev.lscythe.app.timbre.core.preferences.ThemeMode
import dev.lscythe.app.timbre.feature.settings.common.SettingsSubScreenScaffold
import dev.lscythe.app.timbre.feature.settings.common.subScreenContentPadding
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

internal fun ThemeMode.labelRes(): StringResource =
    when (this) {
        ThemeMode.SYSTEM -> I18nRes.string.settings_theme_mode_system
        ThemeMode.LIGHT -> I18nRes.string.settings_theme_mode_light
        ThemeMode.DARK -> I18nRes.string.settings_theme_mode_dark
    }

internal fun AppLanguage.labelRes(): StringResource =
    when (this) {
        AppLanguage.SYSTEM -> I18nRes.string.settings_language_system
        AppLanguage.ENGLISH -> I18nRes.string.settings_language_english
    }

internal fun AppLanguage.codeRes(): StringResource =
    when (this) {
        AppLanguage.SYSTEM -> I18nRes.string.settings_language_code_system
        AppLanguage.ENGLISH -> I18nRes.string.settings_language_code_english
    }

@Composable
internal fun SettingsAppearanceScreen(
    uiState: SettingsUiState,
    actions: SettingsScreenActions,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SettingsSubScreenScaffold(
        eyebrow = stringResource(I18nRes.string.settings_header_title),
        title = stringResource(I18nRes.string.settings_bento_appearance_eyebrow),
        onBack = onBack,
        modifier = modifier,
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = subScreenContentPadding(),
            verticalArrangement = Arrangement.spacedBy(TimbreSpacing.Large),
        ) {
            appearanceItems(uiState = uiState, actions = actions)
        }
    }
}

private fun LazyListScope.appearanceItems(
    uiState: SettingsUiState,
    actions: SettingsScreenActions,
) {
    item(key = "theme_mode", contentType = "choice_section") {
        ThemeModeSection(
            selectedMode = uiState.themeMode,
            onSelectMode = actions.onSelectThemeMode,
        )
    }

    item(key = "divider_language", contentType = "divider") {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }

    item(key = "app_language", contentType = "choice_section") {
        AppLanguageSection(
            selectedLanguage = uiState.appLanguage,
            onSelectLanguage = actions.onSelectAppLanguage,
        )
    }

    item(key = "divider_artwork", contentType = "divider") {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }

    item(key = "artwork_style", contentType = "artwork_style") {
        SettingsArtworkStyleSection(
            selectedStyle = uiState.artworkDisplayStyle,
            onSelectStyle = actions.onSelectArtworkStyle,
        )
    }
}

@Composable
private fun ThemeModeSection(
    selectedMode: ThemeMode,
    onSelectMode: (ThemeMode) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(TimbreSpacing.Compact),
    ) {
        Text(
            text = stringResource(I18nRes.string.settings_appearance_theme_mode_section),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(TimbreSpacing.Small),
            verticalArrangement = Arrangement.spacedBy(TimbreSpacing.Small),
        ) {
            ThemeMode.entries.forEach { mode ->
                SettingsChoicePill(
                    label = stringResource(mode.labelRes()),
                    isSelected = selectedMode == mode,
                    onClick = { onSelectMode(mode) },
                )
            }
        }
    }
}

@Composable
private fun AppLanguageSection(
    selectedLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(TimbreSpacing.Compact),
    ) {
        Text(
            text = stringResource(I18nRes.string.settings_appearance_language_section),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(TimbreSpacing.Small),
            verticalArrangement = Arrangement.spacedBy(TimbreSpacing.Small),
        ) {
            AppLanguage.entries.forEach { language ->
                SettingsChoicePill(
                    label = stringResource(language.labelRes()),
                    isSelected = selectedLanguage == language,
                    onClick = { onSelectLanguage(language) },
                )
            }
        }
    }
}

@Composable
internal fun SettingsQualityScreen(
    uiState: SettingsUiState,
    actions: SettingsScreenActions,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SettingsSubScreenScaffold(
        eyebrow = stringResource(I18nRes.string.settings_header_title),
        title = stringResource(I18nRes.string.settings_quality_title),
        onBack = onBack,
        modifier = modifier,
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = subScreenContentPadding(),
            verticalArrangement = Arrangement.spacedBy(TimbreSpacing.Large),
        ) {
            item(key = "audio_quality", contentType = "audio_quality") {
                SettingsAudioQualitySection(
                    selectedQuality = uiState.streamingQuality,
                    effectiveQuality = uiState.effectiveQuality,
                    isDataSaverEnabled = uiState.isDataSaverEnabled,
                    onSelectQuality = actions.onSelectStreamingQuality,
                    onToggleDataSaver = actions.onToggleDataSaver,
                )
            }

            item(key = "stream_preview", contentType = "info_card") {
                SettingsStreamAndDistributionCard(
                    formattedStreamBadge = uiState.formattedStreamBadge,
                    distributionLabel = uiState.distributionLabel,
                    isExternalExtensionsSupported = uiState.isExternalExtensionsSupported,
                )
            }
        }
    }
}
