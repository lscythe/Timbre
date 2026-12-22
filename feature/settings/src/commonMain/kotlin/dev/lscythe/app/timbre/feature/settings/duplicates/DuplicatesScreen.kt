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

package dev.lscythe.app.timbre.feature.settings.duplicates

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.designsystem.theme.TimbreSpacing
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.asString
import dev.lscythe.app.timbre.core.i18n.settings_duplicates_action_merge
import dev.lscythe.app.timbre.core.i18n.settings_duplicates_action_not_same
import dev.lscythe.app.timbre.core.i18n.settings_duplicates_empty
import dev.lscythe.app.timbre.core.i18n.settings_duplicates_no_album
import dev.lscythe.app.timbre.core.i18n.settings_duplicates_title
import dev.lscythe.app.timbre.core.i18n.settings_sources_sub_eyebrow
import dev.lscythe.app.timbre.core.ui.layout.LocalSnackbarBottomPadding
import dev.lscythe.app.timbre.core.ui.performance.TrackScrollJank
import dev.lscythe.app.timbre.feature.settings.common.SettingsSubScreenScaffold
import dev.lscythe.app.timbre.feature.settings.common.subScreenContentPadding
import dev.lscythe.app.timbre.feature.settings.sources.SourcesPillButton
import dev.lscythe.app.timbre.feature.settings.sources.groupedShape
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun DuplicatesScreen(
    uiState: DuplicatesUiState,
    snackbarHostState: SnackbarHostState,
    actions: DuplicatesActions,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    TrackScrollJank(scrollableState = listState, stateName = "settings:duplicates")

    SettingsSubScreenScaffold(
        eyebrow = stringResource(I18nRes.string.settings_sources_sub_eyebrow),
        title = stringResource(I18nRes.string.settings_duplicates_title),
        onBack = onBack,
        modifier = modifier,
    ) {
        if (uiState.pairs.isEmpty()) {
            DuplicatesEmptyState(modifier = Modifier.fillMaxSize())
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = subScreenContentPadding(),
                verticalArrangement = Arrangement.spacedBy(TimbreSpacing.Small),
            ) {
                items(
                    items = uiState.pairs,
                    key = { pair -> pair.key },
                    contentType = { "duplicate_pair" },
                ) { pair ->
                    DuplicatePairCard(pair = pair, actions = actions)
                }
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
private fun DuplicatesEmptyState(modifier: Modifier = Modifier) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Text(
            text = stringResource(I18nRes.string.settings_duplicates_empty),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun DuplicatePairCard(
    pair: DuplicatePairUi,
    actions: DuplicatesActions,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = groupedShape(0, 1),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            DuplicateTrackBlock(track = pair.first)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            DuplicateTrackBlock(track = pair.second)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SourcesPillButton(
                    text = stringResource(I18nRes.string.settings_duplicates_action_not_same),
                    onClick = { actions.onNotTheSame(pair) },
                )
                SourcesPillButton(
                    text = stringResource(I18nRes.string.settings_duplicates_action_merge),
                    onClick = { actions.onMerge(pair) },
                    isProminent = true,
                )
            }
        }
    }
}

@Composable
private fun DuplicateTrackBlock(track: DuplicateTrackUi, modifier: Modifier = Modifier) {
    val albumText = track.album ?: stringResource(I18nRes.string.settings_duplicates_no_album)
    val sources = UiText.Joined(parts = track.sourceLabels).asString().uppercase()
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
            text = track.title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = "${track.artist} · $albumText · ${track.formattedDuration}",
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = sources,
            style =
                MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp,
                ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
