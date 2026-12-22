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

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dev.lscythe.app.timbre.core.designsystem.component.dialog.TimbreConfirmDialog
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.settings_remove_server_dialog_body
import dev.lscythe.app.timbre.core.i18n.settings_remove_server_dialog_title
import dev.lscythe.app.timbre.core.i18n.settings_server_action_remove
import dev.lscythe.app.timbre.feature.settings.hub.ServerAccountUi
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun RemoveServerDialog(
    server: ServerAccountUi,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TimbreConfirmDialog(
        title =
            stringResource(
                I18nRes.string.settings_remove_server_dialog_title,
                server.displayName.uppercase(),
            ),
        body =
            pluralStringResource(
                I18nRes.plurals.settings_remove_server_dialog_body,
                server.trackCount,
                server.trackCount,
            ),
        confirmLabel = stringResource(I18nRes.string.settings_server_action_remove),
        onConfirm = onConfirm,
        onDismiss = onDismiss,
        modifier = modifier,
    )
}
