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

package dev.lscythe.app.timbre.feature.settings.sources

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.settings_bento_sources_eyebrow
import dev.lscythe.app.timbre.core.i18n.settings_sources_action_done
import dev.lscythe.app.timbre.core.i18n.settings_sources_action_edit_order
import dev.lscythe.app.timbre.core.i18n.settings_sources_action_review
import dev.lscythe.app.timbre.core.i18n.settings_sources_add_action
import dev.lscythe.app.timbre.core.i18n.settings_sources_always_on_section
import dev.lscythe.app.timbre.core.i18n.settings_sources_auto_sync_subtitle
import dev.lscythe.app.timbre.core.i18n.settings_sources_auto_sync_title
import dev.lscythe.app.timbre.core.i18n.settings_sources_duplicate_section
import dev.lscythe.app.timbre.core.i18n.settings_sources_duplicate_title
import dev.lscythe.app.timbre.core.i18n.settings_sources_extensions_subtitle
import dev.lscythe.app.timbre.core.i18n.settings_sources_extensions_title
import dev.lscythe.app.timbre.core.i18n.settings_sources_eyebrow
import dev.lscythe.app.timbre.core.i18n.settings_sources_intro
import dev.lscythe.app.timbre.core.i18n.settings_sources_live_radio_subtitle
import dev.lscythe.app.timbre.core.i18n.settings_sources_live_radio_title
import dev.lscythe.app.timbre.core.i18n.settings_sources_plain_http_section
import dev.lscythe.app.timbre.core.i18n.settings_sources_plain_http_title
import dev.lscythe.app.timbre.core.i18n.settings_sources_playing_from_header
import dev.lscythe.app.timbre.core.i18n.settings_sources_service_configs_empty_note
import dev.lscythe.app.timbre.core.i18n.settings_sources_service_configs_header
import dev.lscythe.app.timbre.core.i18n.settings_sources_service_configs_note
import dev.lscythe.app.timbre.core.i18n.settings_sources_sync_section
import dev.lscythe.app.timbre.core.model.PlainHttpPolicy
import dev.lscythe.app.timbre.core.model.SongPreference
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.resources.icons.Blocks
import dev.lscythe.app.timbre.core.resources.icons.Radio
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import dev.lscythe.app.timbre.core.resources.icons.Wifi
import dev.lscythe.app.timbre.core.ui.layout.LocalSnackbarBottomPadding
import dev.lscythe.app.timbre.core.ui.performance.TrackScrollJank
import dev.lscythe.app.timbre.feature.settings.common.SettingsSubScreenScaffold
import dev.lscythe.app.timbre.feature.settings.common.subScreenContentPadding
import dev.lscythe.app.timbre.feature.settings.hub.SettingsMonochromeSwitch
import dev.lscythe.app.timbre.feature.settings.hub.SettingsUiState
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import org.jetbrains.compose.resources.stringResource

@Immutable
data class SourcesScreenActions(
    val onOpenSource: (SourceRowUi) -> Unit,
    val onAddSource: () -> Unit,
    val onMoveSource: (SourceId, Int, List<SourceId>) -> Unit,
    val onToggleRemoteAutoSync: (Boolean) -> Unit,
    val onReviewConfigUpdate: () -> Unit,
    val onOpenServiceConfig: (String) -> Unit,
    val onSelectSongPreference: (SongPreference) -> Unit,
    val onSelectPlainHttpPolicy: (PlainHttpPolicy) -> Unit,
    val onOpenLiveRadio: () -> Unit,
    val onOpenExtensions: () -> Unit,
    val onOpenDuplicates: () -> Unit,
)

@Immutable
data class SourceMoveControls(
    val isUpEnabled: Boolean,
    val isDownEnabled: Boolean,
    val onMoveUp: () -> Unit,
    val onMoveDown: () -> Unit,
)

@Composable
internal fun SettingsSourcesScreen(
    uiState: SettingsUiState,
    snackbarHostState: SnackbarHostState,
    actions: SourcesScreenActions,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    TrackScrollJank(scrollableState = listState, stateName = "settings:sources")
    var isEditingOrder by rememberSaveable { mutableStateOf(false) }
    val upcoming = uiState.upcomingSources
    val preferences = uiState.sourcePreferences
    val rows =
        remember(uiState.servers, preferences.sourceOrder, uiState.lastLocalScan) {
            buildSourceRows(uiState.servers, preferences.sourceOrder, uiState.lastLocalScan)
                .toImmutableList()
        }

    SettingsSubScreenScaffold(
        eyebrow = stringResource(I18nRes.string.settings_sources_eyebrow),
        title = stringResource(I18nRes.string.settings_bento_sources_eyebrow),
        onBack = onBack,
        modifier = modifier,
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = subScreenContentPadding(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            sourcesHeader(upcoming = upcoming, actions = actions)
            playingFromSection(
                rows = rows,
                isEditingOrder = isEditingOrder,
                onToggleEditOrder = { isEditingOrder = !isEditingOrder },
                actions = actions,
            )
            possibleDuplicatesRow(
                count = uiState.possibleDuplicateCount,
                onOpen = actions.onOpenDuplicates,
            )
            syncSection(uiState = uiState, actions = actions)
            serviceConfigsSection(configs = upcoming.serviceConfigs, actions = actions)
            preferenceSections(preferences = preferences, actions = actions)
            alwaysOnSection(
                isExtensionsSupported = uiState.isExternalExtensionsSupported,
                actions = actions,
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier =
                Modifier.align(Alignment.BottomCenter)
                    .padding(bottom = LocalSnackbarBottomPadding.current),
        )
    }
}

private fun LazyListScope.sourcesHeader(
    upcoming: UpcomingSourcesUiState,
    actions: SourcesScreenActions,
) {
    item(key = "intro", contentType = "intro") {
        Text(
            text = stringResource(I18nRes.string.settings_sources_intro),
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, lineHeight = 22.sp),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 8.dp),
        )
    }
    upcoming.pendingConfigUpdate?.let { update ->
        item(key = "update_banner", contentType = "banner") {
            ConfigUpdateBanner(update = update, onReview = actions.onReviewConfigUpdate)
        }
    }
}

private fun LazyListScope.playingFromSection(
    rows: ImmutableList<SourceRowUi>,
    isEditingOrder: Boolean,
    onToggleEditOrder: () -> Unit,
    actions: SourcesScreenActions,
) {
    val serverOrder = rows.mapNotNull(SourceRowUi::sourceId)
    item(key = "playing_from_header", contentType = "section_header") {
        PlayingFromHeader(
            count = rows.size,
            canReorder = serverOrder.size > 1,
            isEditingOrder = isEditingOrder,
            onToggleEditOrder = onToggleEditOrder,
        )
    }
    itemsIndexed(
        items = rows,
        key = { _, row -> row.key },
        contentType = { _, _ -> "source_row" },
    ) { index, row ->
        SourceRow(
            row = row,
            position = index + 1,
            shape = groupedShape(index, rows.size),
            moveControls =
                row.sourceId
                    ?.takeIf { isEditingOrder }
                    ?.let { sourceId -> moveControlsFor(sourceId, serverOrder, actions) },
            onClick = { actions.onOpenSource(row) },
        )
    }
    item(key = "add_source", contentType = "primary_button") {
        SourcesPrimaryButton(
            text = stringResource(I18nRes.string.settings_sources_add_action),
            onClick = actions.onAddSource,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

private fun moveControlsFor(
    sourceId: SourceId,
    serverOrder: List<SourceId>,
    actions: SourcesScreenActions,
): SourceMoveControls {
    val position = serverOrder.indexOf(sourceId)
    return SourceMoveControls(
        isUpEnabled = position > 0,
        isDownEnabled = position in 0 until serverOrder.lastIndex,
        onMoveUp = { actions.onMoveSource(sourceId, -1, serverOrder) },
        onMoveDown = { actions.onMoveSource(sourceId, 1, serverOrder) },
    )
}

@Composable
private fun PlayingFromHeader(
    count: Int,
    canReorder: Boolean,
    isEditingOrder: Boolean,
    onToggleEditOrder: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        SourcesSectionLabel(
            text = stringResource(I18nRes.string.settings_sources_playing_from_header, count),
        )
        if (canReorder) {
            SourcesPillButton(
                text =
                    stringResource(
                        if (isEditingOrder) {
                            I18nRes.string.settings_sources_action_done
                        } else {
                            I18nRes.string.settings_sources_action_edit_order
                        },
                    ),
                onClick = onToggleEditOrder,
                isProminent = isEditingOrder,
            )
        }
    }
}

private fun LazyListScope.syncSection(uiState: SettingsUiState, actions: SourcesScreenActions) {
    item(key = "sync_label", contentType = "section_label") {
        SourcesSectionLabel(
            text = stringResource(I18nRes.string.settings_sources_sync_section),
            modifier = Modifier.padding(top = 16.dp),
        )
    }
    item(key = "auto_sync", contentType = "setting_row") {
        SourcesSettingRow(
            title = stringResource(I18nRes.string.settings_sources_auto_sync_title),
            icon = TimbreIcons.Wifi,
            subtitle = stringResource(I18nRes.string.settings_sources_auto_sync_subtitle),
            shape = groupedShape(0, 1),
            onClick = { actions.onToggleRemoteAutoSync(!uiState.isRemoteAutoSyncEnabled) },
        ) {
            SettingsMonochromeSwitch(
                isChecked = uiState.isRemoteAutoSyncEnabled,
                onCheckedChange = null,
            )
        }
    }
}

private fun LazyListScope.serviceConfigsSection(
    configs: ImmutableList<ServiceConfigUi>,
    actions: SourcesScreenActions,
) {
    item(key = "configs_label", contentType = "section_label") {
        Column(
            modifier = Modifier.padding(top = 16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            SourcesSectionLabel(
                text =
                    stringResource(
                        I18nRes.string.settings_sources_service_configs_header,
                        configs.size,
                    ),
            )
            SourcesBodyNote(
                text =
                    stringResource(
                        if (configs.isEmpty()) {
                            I18nRes.string.settings_sources_service_configs_empty_note
                        } else {
                            I18nRes.string.settings_sources_service_configs_note
                        },
                    ),
            )
        }
    }
    itemsIndexed(
        items = configs,
        key = { _, config -> "config_${config.id}" },
        contentType = { _, _ -> "config_row" },
    ) { index, config ->
        ServiceConfigRow(
            config = config,
            shape = groupedShape(index, configs.size),
            onClick = { actions.onOpenServiceConfig(config.id) },
        )
    }
}

private fun LazyListScope.preferenceSections(
    preferences: SourcePreferencesUi,
    actions: SourcesScreenActions,
) {
    item(key = "prefer", contentType = "choice_section") {
        ChoiceSection(
            label = stringResource(I18nRes.string.settings_sources_duplicate_section),
            title = stringResource(I18nRes.string.settings_sources_duplicate_title),
            description = stringResource(preferences.songPreference.descriptionRes),
        ) {
            SourcesSegmentedChoice(
                options = SongPreference.entries.toImmutableList(),
                selected = preferences.songPreference,
                label = { preference -> stringResource(preference.labelRes) },
                onSelect = actions.onSelectSongPreference,
            )
        }
    }
    item(key = "plain_http", contentType = "choice_section") {
        ChoiceSection(
            label = stringResource(I18nRes.string.settings_sources_plain_http_section),
            title = stringResource(I18nRes.string.settings_sources_plain_http_title),
            description = stringResource(preferences.plainHttpPolicy.descriptionRes),
        ) {
            SourcesSegmentedChoice(
                options = PlainHttpPolicy.entries.toImmutableList(),
                selected = preferences.plainHttpPolicy,
                label = { policy -> stringResource(policy.labelRes) },
                onSelect = actions.onSelectPlainHttpPolicy,
            )
        }
    }
}

private fun LazyListScope.alwaysOnSection(
    isExtensionsSupported: Boolean,
    actions: SourcesScreenActions,
) {
    item(key = "always_on_label", contentType = "section_label") {
        SourcesSectionLabel(
            text = stringResource(I18nRes.string.settings_sources_always_on_section),
            modifier = Modifier.padding(top = 16.dp),
        )
    }
    val count = if (isExtensionsSupported) 2 else 1
    item(key = "live_radio", contentType = "setting_row") {
        SourcesSettingRow(
            title = stringResource(I18nRes.string.settings_sources_live_radio_title),
            icon = TimbreIcons.Radio,
            subtitle = stringResource(I18nRes.string.settings_sources_live_radio_subtitle),
            shape = groupedShape(0, count),
            onClick = actions.onOpenLiveRadio,
        ) {
            TrustBadge(trust = SourceTrust.BUILT_IN)
        }
    }
    if (isExtensionsSupported) {
        item(key = "extensions", contentType = "setting_row") {
            SourcesSettingRow(
                title = stringResource(I18nRes.string.settings_sources_extensions_title),
                icon = TimbreIcons.Blocks,
                subtitle = stringResource(I18nRes.string.settings_sources_extensions_subtitle),
                shape = groupedShape(1, count),
                onClick = actions.onOpenExtensions,
            ) {
                SourcesChevron()
            }
        }
    }
}

@Composable
private fun ChoiceSection(
    label: String,
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    choices: @Composable () -> Unit,
) {
    Column(
        modifier = modifier.padding(top = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SourcesSectionLabel(text = label)
        Surface(
            shape = groupedShape(0, 1),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = title,
                    style =
                        MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                choices()
                Text(
                    text = description,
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
private fun ConfigUpdateBanner(
    update: ConfigUpdateUi,
    onReview: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = groupedShape(0, 1),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier.fillMaxWidth().padding(top = 8.dp),
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, top = 14.dp, end = 14.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = update.headline,
                    style =
                        MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.5.sp,
                        ),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = update.detail,
                    style =
                        MaterialTheme.typography.bodySmall.copy(
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                        ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            SourcesPillButton(
                text = stringResource(I18nRes.string.settings_sources_action_review),
                onClick = onReview,
                isProminent = true,
            )
        }
    }
}

@Composable
internal fun ServiceConfigRow(
    config: ServiceConfigUi,
    shape: Shape,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showsUpdateRule: Boolean = true,
) {
    Surface(
        onClick = onClick,
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, top = 12.dp, end = 14.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SourceGlyph(mark = SourceMark.SERVICE_CONFIG, size = 40.dp)
            SourceTitleBlock(
                name = config.name,
                trust = config.trust,
                kindLabel = config.summary,
                footnote = config.updateRule.takeIf { showsUpdateRule },
                modifier = Modifier.weight(1f),
            )
            SourcesChevron()
        }
    }
}
