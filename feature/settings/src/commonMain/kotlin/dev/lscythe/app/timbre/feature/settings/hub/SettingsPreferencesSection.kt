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

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.designsystem.theme.TimbreShapeTokens
import dev.lscythe.app.timbre.core.designsystem.theme.TimbreSpacing
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.settings_appearance_artwork_style_section
import dev.lscythe.app.timbre.core.i18n.settings_distribution_extensions_status
import dev.lscythe.app.timbre.core.i18n.settings_quality_data_saver_subtitle
import dev.lscythe.app.timbre.core.i18n.settings_quality_data_saver_title
import dev.lscythe.app.timbre.core.i18n.settings_quality_effective_badge
import dev.lscythe.app.timbre.core.i18n.settings_quality_section_title
import dev.lscythe.app.timbre.core.i18n.settings_quality_stream_badge_preview
import dev.lscythe.app.timbre.core.i18n.settings_state_disabled
import dev.lscythe.app.timbre.core.i18n.settings_state_enabled
import dev.lscythe.app.timbre.core.model.ArtworkDisplayStyle
import dev.lscythe.app.timbre.core.model.AudioQuality
import dev.lscythe.app.timbre.core.ui.i18n.labelRes
import org.jetbrains.compose.resources.stringResource

private val ActivePillDotSize = 6.dp
private val HairlineWidth = 1.dp

@Composable
internal fun SettingsToggleCard(
    title: String,
    subtitle: String,
    isChecked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = TimbreShapeTokens.Medium,
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = shape,
        color = colorScheme.surfaceContainerLow,
        border = BorderStroke(HairlineWidth, colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier =
                Modifier.fillMaxWidth()
                    .clip(shape)
                    .toggleable(
                        value = isChecked,
                        role = Role.Switch,
                        onValueChange = onCheckedChange,
                    )
                    .padding(horizontal = TimbreSpacing.Medium, vertical = TimbreSpacing.Compact),
            horizontalArrangement = Arrangement.spacedBy(TimbreSpacing.Compact),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style =
                        MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colorScheme.onSurface,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant,
                )
            }
            SettingsMonochromeSwitch(
                isChecked = isChecked,
                onCheckedChange = null,
            )
        }
    }
}

@Composable
internal fun SettingsMonochromeSwitch(
    isChecked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    isEnabled: Boolean = true,
) {
    val colorScheme = MaterialTheme.colorScheme
    Switch(
        checked = isChecked,
        onCheckedChange = onCheckedChange,
        enabled = isEnabled,
        colors =
            SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = colorScheme.primary,
                uncheckedThumbColor = colorScheme.surfaceContainerLowest,
                uncheckedTrackColor = colorScheme.surfaceContainerHighest,
                uncheckedBorderColor = Color.Transparent,
            ),
        modifier = modifier,
    )
}

@Composable
internal fun SettingsChoicePill(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val containerColor = if (isSelected) colorScheme.onSurface else colorScheme.background
    val contentColor = if (isSelected) colorScheme.surface else colorScheme.onSurface
    val border = if (isSelected) null else BorderStroke(HairlineWidth, colorScheme.outlineVariant)

    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = containerColor,
        contentColor = contentColor,
        border = border,
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(TimbreSpacing.Small),
        ) {
            if (isSelected) {
                Box(
                    modifier =
                        Modifier.size(ActivePillDotSize)
                            .clip(CircleShape)
                            .background(colorScheme.primary),
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                maxLines = 1,
            )
        }
    }
}

@Composable
internal fun SettingsAudioQualitySection(
    selectedQuality: AudioQuality,
    effectiveQuality: AudioQuality,
    isDataSaverEnabled: Boolean,
    onSelectQuality: (AudioQuality) -> Unit,
    onToggleDataSaver: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val effectiveLabel = stringResource(effectiveQuality.labelRes()).uppercase()
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(TimbreSpacing.Compact),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(I18nRes.string.settings_quality_section_title),
                style = MaterialTheme.typography.titleSmall,
                color = colorScheme.onSurface,
            )
            Surface(
                shape = CircleShape,
                color = colorScheme.surfaceContainerLow,
                border = BorderStroke(HairlineWidth, colorScheme.outlineVariant),
            ) {
                Text(
                    text =
                        stringResource(
                            I18nRes.string.settings_quality_effective_badge,
                            effectiveLabel,
                        ),
                    style =
                        MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                        ),
                    color = colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(TimbreSpacing.Small),
            verticalArrangement = Arrangement.spacedBy(TimbreSpacing.Small),
        ) {
            AudioQuality.entries.forEach { quality ->
                SettingsChoicePill(
                    label = stringResource(quality.labelRes()).uppercase(),
                    isSelected = quality == selectedQuality,
                    onClick = { onSelectQuality(quality) },
                )
            }
        }
        SettingsToggleCard(
            title = stringResource(I18nRes.string.settings_quality_data_saver_title),
            subtitle = stringResource(I18nRes.string.settings_quality_data_saver_subtitle),
            isChecked = isDataSaverEnabled,
            onCheckedChange = onToggleDataSaver,
        )
    }
}

@Composable
internal fun SettingsArtworkStyleSection(
    selectedStyle: ArtworkDisplayStyle,
    onSelectStyle: (ArtworkDisplayStyle) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(TimbreSpacing.Compact),
    ) {
        Text(
            text = stringResource(I18nRes.string.settings_appearance_artwork_style_section),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(TimbreSpacing.Small),
            verticalArrangement = Arrangement.spacedBy(TimbreSpacing.Small),
        ) {
            ArtworkDisplayStyle.entries.forEach { style ->
                SettingsChoicePill(
                    label = stringResource(style.labelRes()),
                    isSelected = style == selectedStyle,
                    onClick = { onSelectStyle(style) },
                )
            }
        }
    }
}

@Composable
internal fun SettingsStreamAndDistributionCard(
    formattedStreamBadge: String,
    distributionLabel: String,
    isExternalExtensionsSupported: Boolean,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extensionsLabel =
        stringResource(
            if (isExternalExtensionsSupported) {
                I18nRes.string.settings_state_enabled
            } else {
                I18nRes.string.settings_state_disabled
            },
        )
    Surface(
        shape = TimbreShapeTokens.Medium,
        color = colorScheme.surfaceContainerLow,
        border = BorderStroke(HairlineWidth, colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(TimbreSpacing.Medium),
            verticalArrangement = Arrangement.spacedBy(TimbreSpacing.Compact),
        ) {
            Text(
                text = stringResource(I18nRes.string.settings_quality_stream_badge_preview),
                style =
                    MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                    ),
                color = colorScheme.onSurfaceVariant,
            )
            Surface(
                shape = CircleShape,
                color = colorScheme.background,
                border = BorderStroke(HairlineWidth, colorScheme.outlineVariant),
            ) {
                Text(
                    text = formattedStreamBadge.ifBlank { "FLAC · 24-BIT · 96 KHZ" },
                    style = MaterialTheme.typography.labelLarge,
                    color = colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
            HorizontalDivider(color = colorScheme.outlineVariant)
            Text(
                text =
                    stringResource(
                        I18nRes.string.settings_distribution_extensions_status,
                        distributionLabel,
                        extensionsLabel,
                    ),
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.6.sp),
                color = colorScheme.onSurfaceVariant,
            )
        }
    }
}
