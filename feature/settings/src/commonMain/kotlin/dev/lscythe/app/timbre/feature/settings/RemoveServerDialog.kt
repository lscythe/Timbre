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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.designsystem.theme.TimbreShapeTokens
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.common_action_cancel
import dev.lscythe.app.timbre.core.i18n.settings_remove_server_dialog_body
import dev.lscythe.app.timbre.core.i18n.settings_remove_server_dialog_title
import dev.lscythe.app.timbre.core.i18n.settings_server_action_remove
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun RemoveServerDialog(
    server: ServerAccountUi,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = TimbreShapeTokens.Large,
        containerColor = colorScheme.surfaceContainerLow,
        titleContentColor = colorScheme.onSurface,
        textContentColor = colorScheme.onSurfaceVariant,
        title = {
            Text(
                text =
                    stringResource(
                        I18nRes.string.settings_remove_server_dialog_title,
                        server.displayName.uppercase(),
                    ),
                style = MaterialTheme.typography.titleSmall,
                color = colorScheme.onSurface,
            )
        },
        text = {
            Text(
                text =
                    pluralStringResource(
                        I18nRes.plurals.settings_remove_server_dialog_body,
                        server.trackCount,
                        server.trackCount,
                    ),
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurfaceVariant,
            )
        },
        dismissButton = {
            Surface(
                onClick = onDismiss,
                shape = CircleShape,
                color = colorScheme.background,
                contentColor = colorScheme.onSurface,
                border = BorderStroke(1.dp, colorScheme.outlineVariant),
            ) {
                Text(
                    text = stringResource(I18nRes.string.common_action_cancel).uppercase(),
                    style =
                        MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                        ),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                )
            }
        },
        confirmButton = {
            Surface(
                onClick = onConfirm,
                shape = CircleShape,
                color = colorScheme.error,
                contentColor = colorScheme.onError,
            ) {
                Text(
                    text = stringResource(I18nRes.string.settings_server_action_remove),
                    style =
                        MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                        ),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                )
            }
        },
        modifier = modifier,
    )
}
