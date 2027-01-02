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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.lscythe.app.timbre.core.designsystem.theme.TimbreShapeTokens
import dev.lscythe.app.timbre.core.designsystem.theme.TimbreSpacing
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.settings_header_title
import dev.lscythe.app.timbre.core.i18n.settings_lyrics_clear
import dev.lscythe.app.timbre.core.i18n.settings_lyrics_online_body
import dev.lscythe.app.timbre.core.i18n.settings_lyrics_online_title
import dev.lscythe.app.timbre.core.i18n.settings_lyrics_preferred_body
import dev.lscythe.app.timbre.core.i18n.settings_lyrics_preferred_title
import dev.lscythe.app.timbre.core.i18n.settings_lyrics_saved_count
import dev.lscythe.app.timbre.core.i18n.settings_lyrics_saved_none
import dev.lscythe.app.timbre.core.i18n.settings_lyrics_saved_title
import dev.lscythe.app.timbre.core.i18n.settings_lyrics_title
import dev.lscythe.app.timbre.core.model.LyricsSource
import dev.lscythe.app.timbre.feature.settings.common.SettingsSubScreenScaffold
import dev.lscythe.app.timbre.feature.settings.common.subScreenContentPadding
import dev.lscythe.app.timbre.feature.settings.hub.SettingsToggleCard
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private val ClearButtonShape = RoundedCornerShape(14.dp)
private val ClearButtonHeight = 40.dp

@Immutable
internal data class LyricsSettingsActions(
    val onSetOnlineLookup: (Boolean) -> Unit,
    val onSetSourceEnabled: (LyricsSource, Boolean) -> Unit,
    val onMoveSource: (LyricsSource, Int) -> Unit,
    val onClear: () -> Unit,
)

@Composable
internal fun LyricsSettingsScreen(
    uiState: LyricsSettingsUiState,
    snackbarHostState: SnackbarHostState,
    actions: LyricsSettingsActions,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SettingsSubScreenScaffold(
        eyebrow = stringResource(I18nRes.string.settings_header_title),
        title = stringResource(I18nRes.string.settings_lyrics_title),
        onBack = onBack,
        modifier = modifier,
    ) {
        Column(
            modifier =
                Modifier.fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(subScreenContentPadding()),
            verticalArrangement = Arrangement.spacedBy(TimbreSpacing.Small),
        ) {
            SettingsToggleCard(
                title = stringResource(I18nRes.string.settings_lyrics_online_title),
                subtitle = stringResource(I18nRes.string.settings_lyrics_online_body),
                isChecked = uiState.isOnlineLookupEnabled,
                onCheckedChange = actions.onSetOnlineLookup,
                shape = TimbreShapeTokens.Large,
            )
            PreferredSourcesHeading()
            LyricsSourceRows(rows = uiState.rows, actions = actions)
            SavedLyricsCard(count = uiState.savedSongCount, onClear = actions.onClear)
        }
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

@Composable
private fun PreferredSourcesHeading() {
    Column(
        modifier =
            Modifier.padding(horizontal = TimbreSpacing.ExtraSmall)
                .padding(top = TimbreSpacing.Medium, bottom = TimbreSpacing.ExtraSmall),
        verticalArrangement = Arrangement.spacedBy(TimbreSpacing.ExtraSmall),
    ) {
        Text(
            text = stringResource(I18nRes.string.settings_lyrics_preferred_title).uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = stringResource(I18nRes.string.settings_lyrics_preferred_body),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SavedLyricsCard(count: Int, onClear: () -> Unit) {
    Surface(
        shape = TimbreShapeTokens.Large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(TimbreSpacing.Medium),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(TimbreSpacing.Medium),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(I18nRes.string.settings_lyrics_saved_title),
                    style =
                        MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                )
                Text(
                    text =
                        if (count == 0) {
                            stringResource(I18nRes.string.settings_lyrics_saved_none)
                        } else {
                            pluralStringResource(
                                I18nRes.plurals.settings_lyrics_saved_count,
                                count,
                                count,
                            )
                        },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            OutlinedButton(
                onClick = onClear,
                enabled = count > 0,
                shape = ClearButtonShape,
                modifier = Modifier.heightIn(min = ClearButtonHeight),
            ) {
                Text(
                    text = stringResource(I18nRes.string.settings_lyrics_clear).uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                )
            }
        }
    }
}
