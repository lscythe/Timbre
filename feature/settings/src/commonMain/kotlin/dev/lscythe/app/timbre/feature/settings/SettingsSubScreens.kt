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

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.designsystem.component.PixelIcon
import dev.lscythe.app.timbre.core.designsystem.theme.TimbreShapeTokens
import dev.lscythe.app.timbre.core.designsystem.theme.TimbreSpacing
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.common_action_back
import dev.lscythe.app.timbre.core.i18n.settings_about_description
import dev.lscythe.app.timbre.core.i18n.settings_about_version_license
import dev.lscythe.app.timbre.core.i18n.settings_appearance_language_section
import dev.lscythe.app.timbre.core.i18n.settings_appearance_theme_mode_section
import dev.lscythe.app.timbre.core.i18n.settings_bento_about_eyebrow
import dev.lscythe.app.timbre.core.i18n.settings_bento_appearance_eyebrow
import dev.lscythe.app.timbre.core.i18n.settings_distribution_extensions_status
import dev.lscythe.app.timbre.core.i18n.settings_header_title
import dev.lscythe.app.timbre.core.i18n.settings_language_code_english
import dev.lscythe.app.timbre.core.i18n.settings_language_code_system
import dev.lscythe.app.timbre.core.i18n.settings_language_english
import dev.lscythe.app.timbre.core.i18n.settings_language_system
import dev.lscythe.app.timbre.core.i18n.settings_quality_title
import dev.lscythe.app.timbre.core.i18n.settings_state_disabled
import dev.lscythe.app.timbre.core.i18n.settings_state_enabled
import dev.lscythe.app.timbre.core.i18n.settings_theme_mode_dark
import dev.lscythe.app.timbre.core.i18n.settings_theme_mode_light
import dev.lscythe.app.timbre.core.i18n.settings_theme_mode_system
import dev.lscythe.app.timbre.core.preferences.AppLanguage
import dev.lscythe.app.timbre.core.preferences.ThemeMode
import dev.lscythe.app.timbre.core.resources.icons.ChevronLeft
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private val SubScreenBottomClearance = 112.dp
internal val SubScreenContentPadding =
    PaddingValues(
        start = TimbreSpacing.Medium,
        end = TimbreSpacing.Medium,
        top = TimbreSpacing.Small,
        bottom = SubScreenBottomClearance,
    )
private val BackButtonSize = 42.dp
private val BackIconSize = 20.dp
private val HairlineWidth = 1.dp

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
            contentPadding = SubScreenContentPadding,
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
            contentPadding = SubScreenContentPadding,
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

@Composable
internal fun SettingsAboutScreen(
    uiState: SettingsUiState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SettingsSubScreenScaffold(
        eyebrow = stringResource(I18nRes.string.settings_header_title),
        title = stringResource(I18nRes.string.settings_bento_about_eyebrow),
        onBack = onBack,
        modifier = modifier,
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = SubScreenContentPadding,
            verticalArrangement = Arrangement.spacedBy(TimbreSpacing.Medium),
        ) {
            item(key = "about_hero", contentType = "about_hero") { AboutHeroCard(uiState) }
        }
    }
}

@Composable
private fun AboutHeroCard(uiState: SettingsUiState) {
    val colorScheme = MaterialTheme.colorScheme
    val extensionsLabel =
        stringResource(
            if (uiState.isExternalExtensionsSupported) {
                I18nRes.string.settings_state_enabled
            } else {
                I18nRes.string.settings_state_disabled
            },
        )
    Surface(
        shape = TimbreShapeTokens.Large,
        color = colorScheme.surfaceContainerLow,
        border = BorderStroke(HairlineWidth, colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(TimbreSpacing.Large),
            verticalArrangement = Arrangement.spacedBy(TimbreSpacing.Compact),
        ) {
            TimbreAppIconBadge(cornerRadius = 16.dp, modifier = Modifier.size(56.dp))
            Text(
                text = "TIMBRE",
                style = MaterialTheme.typography.displaySmall,
                color = colorScheme.onSurface,
            )
            Text(
                text = stringResource(I18nRes.string.settings_about_description),
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurfaceVariant,
            )
            HorizontalDivider(color = colorScheme.outlineVariant)
            Text(
                text = stringResource(I18nRes.string.settings_about_version_license),
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                color = colorScheme.onSurfaceVariant,
            )
            Text(
                text =
                    stringResource(
                        I18nRes.string.settings_distribution_extensions_status,
                        uiState.distributionLabel,
                        extensionsLabel,
                    ),
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.6.sp),
                color = colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
internal fun SettingsSubScreenScaffold(
    eyebrow: String,
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Column(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SettingsSubScreenTopBar(eyebrow = eyebrow, title = title, onBack = onBack)
        Box(modifier = Modifier.weight(1f).fillMaxWidth(), content = content)
    }
}

@Composable
private fun SettingsSubScreenTopBar(
    eyebrow: String,
    title: String,
    onBack: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier =
            Modifier.fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = TimbreSpacing.Medium, vertical = TimbreSpacing.Small),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(TimbreSpacing.Compact),
    ) {
        Box(
            modifier =
                Modifier.size(BackButtonSize)
                    .clip(CircleShape)
                    .border(HairlineWidth, colorScheme.outlineVariant, CircleShape)
                    .clickable(role = Role.Button, onClick = onBack),
            contentAlignment = Alignment.Center,
        ) {
            PixelIcon(
                imageVector = TimbreIcons.ChevronLeft,
                contentDescription = stringResource(I18nRes.string.common_action_back),
                tint = colorScheme.onSurface,
                modifier = Modifier.size(BackIconSize),
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = eyebrow,
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                color = colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
            Text(
                text = title,
                style = MaterialTheme.typography.displaySmall,
                color = colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
