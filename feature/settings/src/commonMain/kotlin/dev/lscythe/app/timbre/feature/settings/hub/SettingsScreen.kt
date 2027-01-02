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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.lscythe.app.timbre.core.designsystem.theme.TimbreSpacing
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.settings_coming_soon_audio_labs
import dev.lscythe.app.timbre.core.i18n.settings_coming_soon_rewind
import dev.lscythe.app.timbre.core.i18n.settings_coming_soon_visualizer
import dev.lscythe.app.timbre.core.i18n.settings_header_title
import dev.lscythe.app.timbre.core.ui.layout.LocalSnackbarBottomPadding
import dev.lscythe.app.timbre.core.ui.performance.TrackScrollJank
import dev.lscythe.app.timbre.feature.settings.common.SettingsBottomExtraPadding
import org.jetbrains.compose.resources.stringResource

private val BentoGap = 12.dp

@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    snackbarHostState: SnackbarHostState,
    hubActions: SettingsHubActions,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    TrackScrollJank(scrollableState = listState, stateName = "settings:hub")

    Box(modifier = modifier.fillMaxSize().statusBarsPadding()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding =
                PaddingValues(
                    start = TimbreSpacing.Medium,
                    end = TimbreSpacing.Medium,
                    top = TimbreSpacing.Medium,
                    bottom = LocalSnackbarBottomPadding.current + SettingsBottomExtraPadding,
                ),
            verticalArrangement = Arrangement.spacedBy(BentoGap),
        ) {
            item(key = "header", contentType = "header") {
                Text(
                    text = stringResource(I18nRes.string.settings_header_title),
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    modifier = Modifier.padding(bottom = TimbreSpacing.ExtraSmall),
                )
            }

            item(key = "profile_hero", contentType = "hero") {
                SettingsProfileHeroCard(
                    onRewindClick = {
                        hubActions.onShowComingSoon(
                            UiText.Resource(I18nRes.string.settings_coming_soon_rewind),
                        )
                    },
                )
            }

            item(key = "bento_row_1", contentType = "bento_row") {
                SettingsBentoTopRow(uiState = uiState, hubActions = hubActions)
            }

            item(key = "bento_row_2", contentType = "bento_row") {
                SettingsBentoBottomRow(uiState = uiState, hubActions = hubActions)
            }

            item(key = "lyrics_card", contentType = "lyrics") {
                SettingsLyricsCard(onClick = hubActions.onOpenLyrics)
            }

            item(key = "about_card", contentType = "about") {
                SettingsAboutCard(
                    distributionLabel = uiState.distributionLabel,
                    onClick = hubActions.onOpenAbout,
                )
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier =
                Modifier.align(Alignment.BottomCenter)
                    .padding(bottom = LocalSnackbarBottomPadding.current),
        )
    }
}

@Composable
private fun SettingsBentoTopRow(
    uiState: SettingsUiState,
    hubActions: SettingsHubActions,
) {
    Row(
        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(BentoGap),
    ) {
        SettingsAudioLabsCard(
            onClick = {
                hubActions.onShowComingSoon(
                    UiText.Resource(I18nRes.string.settings_coming_soon_audio_labs),
                )
            },
            modifier = Modifier.weight(1f).fillMaxHeight(),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(BentoGap),
        ) {
            SettingsSourcesCard(
                servers = uiState.servers,
                upcoming = uiState.upcomingSources,
                onClick = hubActions.onOpenSources,
            )
            SettingsAppearanceCard(
                themeMode = uiState.themeMode,
                appLanguage = uiState.appLanguage,
                onClick = hubActions.onOpenAppearance,
            )
        }
    }
}

@Composable
private fun SettingsBentoBottomRow(
    uiState: SettingsUiState,
    hubActions: SettingsHubActions,
) {
    Row(
        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(BentoGap),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(BentoGap),
        ) {
            SettingsDownloadsCard(
                effectiveQuality = uiState.effectiveQuality,
                isDataSaverEnabled = uiState.isDataSaverEnabled,
                onClick = hubActions.onOpenQuality,
            )
            SettingsVisualizerCard(
                onClick = {
                    hubActions.onShowComingSoon(
                        UiText.Resource(I18nRes.string.settings_coming_soon_visualizer),
                    )
                },
            )
        }
        SettingsRadioHomeCard(
            homeCityName = uiState.radioHomeCity?.name,
            onClick = hubActions.onOpenRadioHomePicker,
            modifier = Modifier.weight(1f).fillMaxHeight(),
        )
    }
}
