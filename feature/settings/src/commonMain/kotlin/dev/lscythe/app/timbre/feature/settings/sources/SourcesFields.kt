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

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicSecureTextField
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.designsystem.component.PixelIcon
import dev.lscythe.app.timbre.core.designsystem.component.loading.DotProgressIndicator
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.asString
import dev.lscythe.app.timbre.core.i18n.settings_cd_hide_field
import dev.lscythe.app.timbre.core.i18n.settings_cd_show_field
import dev.lscythe.app.timbre.core.i18n.settings_connection_action_test
import dev.lscythe.app.timbre.core.i18n.settings_connection_not_tested
import dev.lscythe.app.timbre.core.i18n.settings_connection_testing
import dev.lscythe.app.timbre.core.resources.icons.Eye
import dev.lscythe.app.timbre.core.resources.icons.EyeOff
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import dev.lscythe.app.timbre.core.resources.icons.WarningDiamond
import dev.lscythe.app.timbre.feature.settings.hub.ConnectionTestState
import org.jetbrains.compose.resources.stringResource

private const val PLACEHOLDER_ALPHA = 0.55f

internal val SourcesWarningTone = Color(0xFFC77700)
internal val SourcesWarningToneOnDark = Color(0xFFFFB74D)
internal val SourcesOkToneOnDark = Color(0xFF81C995)

@Composable
internal fun SourcesTextField(
    label: String,
    placeholder: String,
    state: TextFieldState,
    shape: Shape,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    isMonospace: Boolean = false,
) {
    SourcesFieldCard(label = label, shape = shape, icon = icon, modifier = modifier) {
        val colorScheme = MaterialTheme.colorScheme
        val textStyle =
            MaterialTheme.typography.bodyLarge.copy(
                color = colorScheme.onSurface,
                fontFamily = if (isMonospace) FontFamily.Monospace else null,
            )
        BasicTextField(
            state = state,
            lineLimits = TextFieldLineLimits.SingleLine,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            textStyle = textStyle,
            cursorBrush = SolidColor(colorScheme.onSurface),
            modifier = Modifier.fillMaxWidth(),
            decorator = { innerTextField ->
                FieldPlaceholder(isEmpty = state.text.isEmpty(), placeholder = placeholder) {
                    innerTextField()
                }
            },
        )
    }
}

@Composable
internal fun SourcesSecretField(
    label: String,
    placeholder: String,
    state: TextFieldState,
    shape: Shape,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
) {
    var isVisible by remember { mutableStateOf(false) }
    SourcesFieldCard(label = label, shape = shape, icon = icon, modifier = modifier) {
        val colorScheme = MaterialTheme.colorScheme
        Row(verticalAlignment = Alignment.CenterVertically) {
            BasicSecureTextField(
                state = state,
                textObfuscationMode =
                    if (isVisible) TextObfuscationMode.Visible else TextObfuscationMode.Hidden,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = colorScheme.onSurface),
                cursorBrush = SolidColor(colorScheme.onSurface),
                modifier = Modifier.weight(1f),
                decorator = { innerTextField ->
                    FieldPlaceholder(isEmpty = state.text.isEmpty(), placeholder = placeholder) {
                        innerTextField()
                    }
                },
            )
            Box(
                modifier =
                    Modifier.size(48.dp).clip(CircleShape).clickable(role = Role.Button) {
                        isVisible = !isVisible
                    },
                contentAlignment = Alignment.Center,
            ) {
                PixelIcon(
                    imageVector = if (isVisible) TimbreIcons.EyeOff else TimbreIcons.Eye,
                    contentDescription =
                        stringResource(
                            if (isVisible) {
                                I18nRes.string.settings_cd_hide_field
                            } else {
                                I18nRes.string.settings_cd_show_field
                            },
                            label,
                        ),
                    tint = colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun SourcesFieldCard(
    label: String,
    shape: Shape,
    icon: ImageVector?,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            icon?.let { SourcesLeadingIcon(icon = it) }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = label,
                    style =
                        MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.5.sp,
                        ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                content()
            }
        }
    }
}

@Composable
private fun FieldPlaceholder(
    isEmpty: Boolean,
    placeholder: String,
    innerTextField: @Composable () -> Unit,
) {
    Box(modifier = Modifier.fillMaxWidth()) {
        if (isEmpty) {
            Text(
                text = placeholder,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = PLACEHOLDER_ALPHA),
            )
        }
        innerTextField()
    }
}

@Composable
internal fun ConnectionTestRow(
    state: ConnectionTestState,
    isEnabled: Boolean,
    onTest: () -> Unit,
    shape: Shape,
    modifier: Modifier = Modifier,
) {
    val status =
        when (state) {
            ConnectionTestState.Idle ->
                SourceStatus(
                    UiText.Resource(I18nRes.string.settings_connection_not_tested),
                    SourceStatusTone.NEUTRAL,
                )
            ConnectionTestState.Testing ->
                SourceStatus(
                    UiText.Resource(I18nRes.string.settings_connection_testing),
                    SourceStatusTone.SYNCING,
                )
            is ConnectionTestState.Success ->
                SourceStatus(
                    UiText.Dynamic(state.summary.asString().uppercase()),
                    SourceStatusTone.OK,
                )
            is ConnectionTestState.Failure ->
                SourceStatus(
                    UiText.Dynamic(state.message.uppercase()),
                    SourceStatusTone.WARNING,
                )
        }
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column {
            Row(
                modifier =
                    Modifier.padding(start = 16.dp, top = 12.dp, end = 12.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SourceStatusLine(status = status, maxLines = 3, modifier = Modifier.weight(1f))
                SourcesPillButton(
                    text =
                        stringResource(
                            if (state is ConnectionTestState.Testing) {
                                I18nRes.string.settings_connection_testing
                            } else {
                                I18nRes.string.settings_connection_action_test
                            },
                        ),
                    onClick = onTest,
                    isEnabled = isEnabled && state !is ConnectionTestState.Testing,
                )
            }
            if (state is ConnectionTestState.Testing) {
                DotProgressIndicator(
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                )
            }
        }
    }
}

@Composable
internal fun SourcesNotice(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        PixelIcon(
            imageVector = TimbreIcons.WarningDiamond,
            contentDescription = null,
            tint = color,
            modifier = Modifier.padding(top = 1.dp).size(WarningIconSize),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp),
            color = color,
        )
    }
}
