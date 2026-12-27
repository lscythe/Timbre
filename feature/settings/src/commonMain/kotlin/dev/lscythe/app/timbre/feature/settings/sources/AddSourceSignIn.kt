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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.settings_sign_in_action_open_browser
import dev.lscythe.app.timbre.core.i18n.settings_sign_in_api_key_label
import dev.lscythe.app.timbre.core.i18n.settings_sign_in_api_key_placeholder
import dev.lscythe.app.timbre.core.i18n.settings_sign_in_browser_note
import dev.lscythe.app.timbre.core.i18n.settings_sign_in_client_id_label
import dev.lscythe.app.timbre.core.i18n.settings_sign_in_client_id_note
import dev.lscythe.app.timbre.core.i18n.settings_sign_in_client_id_placeholder
import dev.lscythe.app.timbre.core.i18n.settings_sign_in_device_code_note
import dev.lscythe.app.timbre.core.i18n.settings_sign_in_display_name_label
import dev.lscythe.app.timbre.core.i18n.settings_sign_in_display_name_placeholder
import dev.lscythe.app.timbre.core.i18n.settings_sign_in_legacy_auth_subtitle
import dev.lscythe.app.timbre.core.i18n.settings_sign_in_legacy_auth_title
import dev.lscythe.app.timbre.core.i18n.settings_sign_in_none_note
import dev.lscythe.app.timbre.core.i18n.settings_sign_in_password_edit_placeholder
import dev.lscythe.app.timbre.core.i18n.settings_sign_in_password_label
import dev.lscythe.app.timbre.core.i18n.settings_sign_in_password_optional_label
import dev.lscythe.app.timbre.core.i18n.settings_sign_in_password_placeholder
import dev.lscythe.app.timbre.core.i18n.settings_sign_in_password_scheme_note
import dev.lscythe.app.timbre.core.i18n.settings_sign_in_redirect_address_title
import dev.lscythe.app.timbre.core.i18n.settings_sign_in_username_label
import dev.lscythe.app.timbre.core.i18n.settings_sign_in_username_placeholder
import dev.lscythe.app.timbre.core.resources.icons.Artist
import dev.lscythe.app.timbre.core.resources.icons.Key
import dev.lscythe.app.timbre.core.resources.icons.Link
import dev.lscythe.app.timbre.core.resources.icons.Lock
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import dev.lscythe.app.timbre.domain.server.ServerType
import dev.lscythe.app.timbre.feature.settings.hub.ServerEditorUiState
import dev.lscythe.app.timbre.feature.settings.hub.SettingsMonochromeSwitch
import org.jetbrains.compose.resources.stringResource

private val SignInSpacing = 8.dp
private const val DEVICE_CODE_PLACEHOLDER = "····-····"

@Composable
internal fun SignInStep(
    form: AddSourceForm,
    kind: SignInKind,
    editorState: ServerEditorUiState,
    onTest: () -> Unit,
    onStartBrowserSignIn: () -> Unit,
    modifier: Modifier = Modifier,
    serverType: ServerType = ServerType.OPENSUBSONIC,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(SignInSpacing)) {
        SourcesTextField(
            label = stringResource(I18nRes.string.settings_sign_in_display_name_label),
            placeholder = stringResource(I18nRes.string.settings_sign_in_display_name_placeholder),
            state = form.displayName,
            shape = groupedShape(0, 1),
        )
        when (kind) {
            SignInKind.NONE ->
                SourcesBodyNote(text = stringResource(I18nRes.string.settings_sign_in_none_note))
            SignInKind.API_KEY ->
                SourcesSecretField(
                    label = stringResource(I18nRes.string.settings_sign_in_api_key_label),
                    icon = TimbreIcons.Key,
                    placeholder =
                        stringResource(I18nRes.string.settings_sign_in_api_key_placeholder),
                    state = form.secret,
                    shape = groupedShape(0, 1),
                )
            SignInKind.PASSWORD -> PasswordSignIn(form, editorState, serverType, onTest)
            SignInKind.BROWSER -> BrowserSignIn(onStart = onStartBrowserSignIn)
            SignInKind.CLIENT_ID -> ClientIdSignIn(form = form, onStart = onStartBrowserSignIn)
            SignInKind.DEVICE_CODE -> DeviceCodeSignIn()
        }
        editorState.saveError?.let { error ->
            SourcesNotice(text = error, color = MaterialTheme.colorScheme.error)
        }
    }
}

@Composable
private fun PasswordSignIn(
    form: AddSourceForm,
    editorState: ServerEditorUiState,
    serverType: ServerType,
    onTest: () -> Unit,
) {
    Column(
        modifier = Modifier.padding(top = SignInSpacing),
        verticalArrangement = Arrangement.spacedBy(SignInSpacing),
    ) {
        SourcesTextField(
            label = stringResource(I18nRes.string.settings_sign_in_username_label),
            icon = TimbreIcons.Artist,
            placeholder = stringResource(I18nRes.string.settings_sign_in_username_placeholder),
            state = form.username,
            shape = groupedShape(0, 2),
        )
        SourcesSecretField(
            label =
                stringResource(
                    if (editorState.isEditMode || serverType == ServerType.JELLYFIN) {
                        I18nRes.string.settings_sign_in_password_optional_label
                    } else {
                        I18nRes.string.settings_sign_in_password_label
                    },
                ),
            icon = TimbreIcons.Lock,
            placeholder =
                stringResource(
                    if (editorState.isEditMode) {
                        I18nRes.string.settings_sign_in_password_edit_placeholder
                    } else {
                        I18nRes.string.settings_sign_in_password_placeholder
                    },
                ),
            state = form.password,
            shape = groupedShape(1, 2),
        )
        SourcesBodyNote(
            text = stringResource(I18nRes.string.settings_sign_in_password_scheme_note),
        )
        if (serverType == ServerType.OPENSUBSONIC) {
            SourcesSettingRow(
                title = stringResource(I18nRes.string.settings_sign_in_legacy_auth_title),
                subtitle = stringResource(I18nRes.string.settings_sign_in_legacy_auth_subtitle),
                shape = groupedShape(0, 1),
                onClick = { form.isLegacyAuth = !form.isLegacyAuth },
            ) {
                SettingsMonochromeSwitch(isChecked = form.isLegacyAuth, onCheckedChange = null)
            }
            serverConnectionWarning(form.baseUrl.text.toString(), form.isLegacyAuth)?.let { warning
                ->
                SourcesNotice(
                    text = stringResource(warning.messageRes),
                    color = SourcesWarningToneOnDark,
                )
            }
        }
        ConnectionTestRow(
            state = editorState.connectionTest,
            isEnabled = form.canFinish(SignInKind.PASSWORD, editorState.isEditMode, serverType),
            onTest = onTest,
            shape = groupedShape(0, 1),
        )
    }
}

@Composable
private fun BrowserSignIn(onStart: () -> Unit) {
    Column(
        modifier = Modifier.padding(top = SignInSpacing),
        verticalArrangement = Arrangement.spacedBy(SignInSpacing),
    ) {
        SourcesBodyNote(text = stringResource(I18nRes.string.settings_sign_in_browser_note))
        SourcesPrimaryButton(
            text = stringResource(I18nRes.string.settings_sign_in_action_open_browser),
            onClick = onStart,
        )
    }
}

@Composable
private fun ClientIdSignIn(form: AddSourceForm, onStart: () -> Unit) {
    Column(
        modifier = Modifier.padding(top = SignInSpacing),
        verticalArrangement = Arrangement.spacedBy(SignInSpacing),
    ) {
        SourcesTextField(
            label = stringResource(I18nRes.string.settings_sign_in_client_id_label),
            icon = TimbreIcons.Key,
            placeholder = stringResource(I18nRes.string.settings_sign_in_client_id_placeholder),
            state = form.secret,
            shape = groupedShape(0, 2),
            isMonospace = true,
        )
        SourcesSettingRow(
            title = stringResource(I18nRes.string.settings_sign_in_redirect_address_title),
            icon = TimbreIcons.Link,
            subtitle = "timbre://oauth/callback",
            isSubtitleMonospace = true,
            shape = groupedShape(1, 2),
        )
        SourcesBodyNote(text = stringResource(I18nRes.string.settings_sign_in_client_id_note))
        SourcesPrimaryButton(
            text = stringResource(I18nRes.string.settings_sign_in_action_open_browser),
            onClick = onStart,
        )
    }
}

@Composable
private fun DeviceCodeSignIn() {
    Column(
        modifier = Modifier.padding(top = SignInSpacing),
        verticalArrangement = Arrangement.spacedBy(SignInSpacing),
    ) {
        Surface(
            shape = groupedShape(0, 1),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(
                modifier = Modifier.padding(vertical = 28.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = DEVICE_CODE_PLACEHOLDER,
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
        SourcesBodyNote(
            text = stringResource(I18nRes.string.settings_sign_in_device_code_note),
        )
    }
}
