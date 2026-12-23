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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.settings_plain_http_allow_subtitle
import dev.lscythe.app.timbre.core.i18n.settings_plain_http_allow_title
import dev.lscythe.app.timbre.core.i18n.settings_server_action_remove
import dev.lscythe.app.timbre.core.i18n.settings_server_detail_action_sign_in_again
import dev.lscythe.app.timbre.core.i18n.settings_server_detail_action_sign_out
import dev.lscythe.app.timbre.core.i18n.settings_server_detail_action_sync
import dev.lscythe.app.timbre.core.i18n.settings_server_detail_address_title
import dev.lscythe.app.timbre.core.i18n.settings_server_detail_auth_legacy
import dev.lscythe.app.timbre.core.i18n.settings_server_detail_connection_section
import dev.lscythe.app.timbre.core.i18n.settings_server_detail_pause_subtitle
import dev.lscythe.app.timbre.core.i18n.settings_server_detail_pause_title
import dev.lscythe.app.timbre.core.i18n.settings_server_detail_plain_http_blocked_notice
import dev.lscythe.app.timbre.core.i18n.settings_server_detail_plain_http_off_subtitle
import dev.lscythe.app.timbre.core.i18n.settings_server_detail_plain_http_off_title
import dev.lscythe.app.timbre.core.i18n.settings_server_detail_remove_note
import dev.lscythe.app.timbre.core.i18n.settings_server_detail_service_subtitle
import dev.lscythe.app.timbre.core.i18n.settings_server_detail_service_title
import dev.lscythe.app.timbre.core.i18n.settings_server_detail_sign_in_section
import dev.lscythe.app.timbre.core.i18n.settings_server_detail_signed_in_as
import dev.lscythe.app.timbre.core.i18n.settings_server_detail_sync_now_subtitle
import dev.lscythe.app.timbre.core.i18n.settings_server_detail_sync_now_title
import dev.lscythe.app.timbre.core.i18n.settings_server_detail_this_source_section
import dev.lscythe.app.timbre.core.i18n.settings_sign_in_password_label
import dev.lscythe.app.timbre.core.i18n.settings_source_status_syncing
import dev.lscythe.app.timbre.core.i18n.settings_sources_sub_eyebrow
import dev.lscythe.app.timbre.core.model.PlainHttpAvailability
import dev.lscythe.app.timbre.core.resources.icons.Key
import dev.lscythe.app.timbre.core.resources.icons.Link
import dev.lscythe.app.timbre.core.resources.icons.Lock
import dev.lscythe.app.timbre.core.resources.icons.Pause
import dev.lscythe.app.timbre.core.resources.icons.Refresh
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import dev.lscythe.app.timbre.core.ui.layout.LocalSnackbarBottomPadding
import dev.lscythe.app.timbre.core.ui.performance.TrackScrollJank
import dev.lscythe.app.timbre.feature.settings.common.SettingsSubScreenScaffold
import dev.lscythe.app.timbre.feature.settings.common.subScreenContentPadding
import dev.lscythe.app.timbre.feature.settings.hub.ConnectionTestState
import dev.lscythe.app.timbre.feature.settings.hub.ServerAccountUi
import dev.lscythe.app.timbre.feature.settings.hub.SettingsMonochromeSwitch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private const val SECTION_LABEL = "section_label"
private const val SETTING_ROW = "setting_row"
private const val THIS_SOURCE_ROW_COUNT = 3
private const val CONNECTION_ROWS_WITH_HTTP = 3

private fun signInMethodLabelRes(server: ServerAccountUi): StringResource =
    if (server.isLegacyAuthEnabled) {
        I18nRes.string.settings_server_detail_auth_legacy
    } else {
        I18nRes.string.settings_sign_in_password_label
    }

@Immutable
data class ServerDetailActions(
    val onTest: () -> Unit,
    val onEditAddress: () -> Unit,
    val onSetPlainHttpAllowed: (Boolean) -> Unit,
    val onSignInAgain: () -> Unit,
    val onSignOut: () -> Unit,
    val onSetPaused: (Boolean) -> Unit,
    val onSync: () -> Unit,
    val onRemove: () -> Unit,
)

@Immutable
data class ServerDetailUiState(
    val server: ServerAccountUi,
    val connectionTest: ConnectionTestState,
    val plainHttp: PlainHttpAvailability,
    val isPlainHttpAllowed: Boolean,
) {
    val isConnectionRefused: Boolean
        get() =
            when (plainHttp) {
                PlainHttpAvailability.NOT_NEEDED -> false
                PlainHttpAvailability.CAN_ALLOW -> !isPlainHttpAllowed
                PlainHttpAvailability.BLOCKED_BY_POLICY -> true
            }
}

@Composable
internal fun ServerDetailScreen(
    uiState: ServerDetailUiState,
    snackbarHostState: SnackbarHostState,
    actions: ServerDetailActions,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    TrackScrollJank(scrollableState = listState, stateName = "settings:server-detail")
    SettingsSubScreenScaffold(
        eyebrow = stringResource(I18nRes.string.settings_sources_sub_eyebrow),
        title = uiState.server.displayName.uppercase(),
        onBack = onBack,
        modifier = modifier,
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = subScreenContentPadding(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "identity", contentType = "identity") {
                ServerIdentityCard(uiState.server)
            }
            connectionSection(uiState = uiState, actions = actions)
            signInSection(server = uiState.server, actions = actions)
            thisSourceSection(server = uiState.server, actions = actions)
            item(key = "remove", contentType = "remove") {
                Column(
                    modifier = Modifier.padding(top = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SourcesOutlinedButton(
                        text = stringResource(I18nRes.string.settings_server_action_remove),
                        onClick = actions.onRemove,
                        contentColor = MaterialTheme.colorScheme.error,
                    )
                    SourcesBodyNote(
                        text = stringResource(I18nRes.string.settings_server_detail_remove_note),
                    )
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

private fun LazyListScope.connectionSection(
    uiState: ServerDetailUiState,
    actions: ServerDetailActions,
) {
    val isPlainHttpAddress = uiState.plainHttp != PlainHttpAvailability.NOT_NEEDED
    val count = if (isPlainHttpAddress) CONNECTION_ROWS_WITH_HTTP else CONNECTION_ROWS_WITH_HTTP - 1
    item(key = "connection_label", contentType = SECTION_LABEL) {
        SourcesSectionLabel(
            text = stringResource(I18nRes.string.settings_server_detail_connection_section),
            modifier = Modifier.padding(top = 16.dp),
        )
    }
    item(key = "address", contentType = SETTING_ROW) {
        SourcesSettingRow(
            title = stringResource(I18nRes.string.settings_server_detail_address_title),
            icon = TimbreIcons.Link,
            subtitle = uiState.server.baseUrl,
            isSubtitleMonospace = true,
            shape = groupedShape(0, count),
            onClick = actions.onEditAddress,
        ) {
            SourcesChevron()
        }
    }
    if (isPlainHttpAddress) {
        item(key = "plain_http", contentType = SETTING_ROW) {
            PlainHttpRow(uiState = uiState, shape = groupedShape(1, count), actions = actions)
        }
    }
    item(key = "test", contentType = "test_row") {
        ConnectionTestRow(
            state = uiState.connectionTest,
            isEnabled = true,
            onTest = actions.onTest,
            shape = groupedShape(count - 1, count),
        )
    }
    if (uiState.isConnectionRefused) {
        item(key = "plain_http_warning", contentType = "notice") {
            SourcesNotice(
                text =
                    stringResource(
                        I18nRes.string.settings_server_detail_plain_http_blocked_notice,
                    ),
                color = SourcesWarningTone,
            )
        }
    }
}

@Composable
private fun PlainHttpRow(
    uiState: ServerDetailUiState,
    shape: Shape,
    actions: ServerDetailActions,
) {
    if (uiState.plainHttp == PlainHttpAvailability.CAN_ALLOW) {
        SourcesSettingRow(
            title = stringResource(I18nRes.string.settings_plain_http_allow_title),
            icon = TimbreIcons.Lock,
            subtitle = stringResource(I18nRes.string.settings_plain_http_allow_subtitle),
            shape = shape,
            onClick = { actions.onSetPlainHttpAllowed(!uiState.isPlainHttpAllowed) },
        ) {
            SettingsMonochromeSwitch(isChecked = uiState.isPlainHttpAllowed, onCheckedChange = null)
        }
    } else {
        SourcesSettingRow(
            title = stringResource(I18nRes.string.settings_server_detail_plain_http_off_title),
            icon = TimbreIcons.Lock,
            subtitle =
                stringResource(I18nRes.string.settings_server_detail_plain_http_off_subtitle),
            shape = shape,
        )
    }
}

private fun LazyListScope.signInSection(server: ServerAccountUi, actions: ServerDetailActions) {
    item(key = "sign_in_label", contentType = SECTION_LABEL) {
        SourcesSectionLabel(
            text = stringResource(I18nRes.string.settings_server_detail_sign_in_section),
            modifier = Modifier.padding(top = 16.dp),
        )
    }
    item(key = "sign_in", contentType = "sign_in") {
        Surface(
            shape = groupedShape(0, 1),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SignedInAs(server = server)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SourcesPillButton(
                        text =
                            stringResource(
                                I18nRes.string.settings_server_detail_action_sign_in_again,
                            ),
                        onClick = actions.onSignInAgain,
                        isProminent = true,
                    )
                    SourcesPillButton(
                        text =
                            stringResource(I18nRes.string.settings_server_detail_action_sign_out),
                        onClick = actions.onSignOut,
                    )
                }
            }
        }
    }
}

@Composable
private fun SignedInAs(server: ServerAccountUi) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SourcesLeadingIcon(icon = TimbreIcons.Key)
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text =
                    stringResource(
                        I18nRes.string.settings_server_detail_signed_in_as,
                        server.username,
                    ),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(signInMethodLabelRes(server)),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun LazyListScope.thisSourceSection(server: ServerAccountUi, actions: ServerDetailActions) {
    item(key = "this_source_label", contentType = SECTION_LABEL) {
        SourcesSectionLabel(
            text = stringResource(I18nRes.string.settings_server_detail_this_source_section),
            modifier = Modifier.padding(top = 16.dp),
        )
    }
    item(key = "pause", contentType = SETTING_ROW) {
        SourcesSettingRow(
            title = stringResource(I18nRes.string.settings_server_detail_pause_title),
            icon = TimbreIcons.Pause,
            subtitle = stringResource(I18nRes.string.settings_server_detail_pause_subtitle),
            shape = groupedShape(0, THIS_SOURCE_ROW_COUNT),
            onClick = { actions.onSetPaused(server.isEnabled) },
        ) {
            SettingsMonochromeSwitch(isChecked = !server.isEnabled, onCheckedChange = null)
        }
    }
    item(key = "sync", contentType = SETTING_ROW) {
        SyncNowRow(
            server = server,
            shape = groupedShape(1, THIS_SOURCE_ROW_COUNT),
            onSync = actions.onSync,
        )
    }
    item(key = "service", contentType = SETTING_ROW) {
        SourcesSettingRow(
            title = stringResource(I18nRes.string.settings_server_detail_service_title),
            icon = SourceMark.OPENSUBSONIC.icon,
            subtitle = stringResource(I18nRes.string.settings_server_detail_service_subtitle),
            shape = groupedShape(THIS_SOURCE_ROW_COUNT - 1, THIS_SOURCE_ROW_COUNT),
        ) {
            TrustBadge(trust = SourceTrust.BUILT_IN)
        }
    }
}

@Composable
private fun SyncNowRow(server: ServerAccountUi, shape: Shape, onSync: () -> Unit) {
    SourcesSettingRow(
        title = stringResource(I18nRes.string.settings_server_detail_sync_now_title),
        icon = TimbreIcons.Refresh,
        subtitle =
            server.lastSyncError
                ?: stringResource(I18nRes.string.settings_server_detail_sync_now_subtitle),
        isLoading = server.isSyncing,
        shape = shape,
    ) {
        SourcesPillButton(
            text =
                stringResource(
                    if (server.isSyncing) {
                        I18nRes.string.settings_source_status_syncing
                    } else {
                        I18nRes.string.settings_server_detail_action_sync
                    },
                ),
            onClick = onSync,
            isEnabled = server.isEnabled && !server.isSyncing,
        )
    }
}

@Composable
private fun ServerIdentityCard(server: ServerAccountUi, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier = modifier.fillMaxWidth().padding(top = 8.dp),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            SourceGlyph(mark = SourceMark.OPENSUBSONIC, size = 52.dp)
            SourceTitleBlock(
                name = server.displayName,
                trust = SourceTrust.BUILT_IN,
                kindLabel = server.serverTypeLabel,
                status = sourceStatus(server),
                isLarge = true,
                modifier = Modifier.weight(1f),
            )
        }
    }
}
