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

package dev.lscythe.app.timbre.core.ui.playlist

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.maxLengthTrim
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.designsystem.component.PixelIcon
import dev.lscythe.app.timbre.core.designsystem.shape.PlaylistCoverColor
import dev.lscythe.app.timbre.core.designsystem.shape.PlaylistCoverPattern
import dev.lscythe.app.timbre.core.designsystem.shape.PlaylistCoverShape
import dev.lscythe.app.timbre.core.designsystem.theme.LocalTimbreBrandAccent
import dev.lscythe.app.timbre.core.designsystem.theme.LocalTimbreDarkTheme
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.common_character_counter
import dev.lscythe.app.timbre.core.i18n.common_playlist_description_placeholder
import dev.lscythe.app.timbre.core.i18n.common_playlist_field_colour
import dev.lscythe.app.timbre.core.i18n.common_playlist_field_description_optional
import dev.lscythe.app.timbre.core.i18n.common_playlist_field_name
import dev.lscythe.app.timbre.core.i18n.common_playlist_field_pattern
import dev.lscythe.app.timbre.core.i18n.common_playlist_field_shape
import dev.lscythe.app.timbre.core.i18n.common_playlist_name_helper
import dev.lscythe.app.timbre.core.i18n.common_playlist_name_placeholder
import dev.lscythe.app.timbre.core.i18n.common_playlist_pin_to_home_subtitle
import dev.lscythe.app.timbre.core.i18n.common_playlist_pin_to_home_title
import dev.lscythe.app.timbre.core.resources.icons.Check
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import dev.lscythe.app.timbre.core.ui.i18n.labelRes
import org.jetbrains.compose.resources.stringResource

internal const val MAX_PLAYLIST_NAME_LENGTH = 40
private const val PLACEHOLDER_ALPHA = 0.55f
private const val DESCRIPTION_MAX_LINES = 3
private val CardCornerRadius = 24.dp
private val ShapeTileSize = 56.dp
private val ShapeTileCorner = 16.dp
private val ShapeGlyphSize = 34.dp
private val PatternPillHeight = 40.dp
private val SwatchOuterSize = 52.dp
private val SwatchSelectedInnerSize = 42.dp
private val SwatchUnselectedSize = 46.dp
private val SwatchSelectedOuterCorner = 16.dp
private val SwatchSelectedInnerCorner = 12.dp
private val CheckIconSize = 18.dp
private val LightSwatchInk = Color(0xFF16161A)

@Composable
@ReadOnlyComposable
internal fun playlistFormCardColor(): Color =
    if (LocalTimbreDarkTheme.current) {
        MaterialTheme.colorScheme.surfaceContainerLow
    } else {
        MaterialTheme.colorScheme.surfaceContainerLowest
    }

@Composable
internal fun PlaylistFormNameCard(
    nameState: TextFieldState,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(CardCornerRadius))
                .background(playlistFormCardColor())
                .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(I18nRes.string.common_playlist_field_name),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.2.sp,
            color = colorScheme.onSurfaceVariant,
        )
        BasicTextField(
            state = nameState,
            inputTransformation = InputTransformation.maxLengthTrim(MAX_PLAYLIST_NAME_LENGTH),
            lineLimits = TextFieldLineLimits.SingleLine,
            textStyle = MaterialTheme.typography.displaySmall.copy(color = colorScheme.onSurface),
            cursorBrush = SolidColor(colorScheme.primary),
            modifier = Modifier.fillMaxWidth(),
            decorator = { innerTextField ->
                Box(modifier = Modifier.fillMaxWidth()) {
                    if (nameState.text.isEmpty()) {
                        Text(
                            text = stringResource(I18nRes.string.common_playlist_name_placeholder),
                            style = MaterialTheme.typography.displaySmall,
                            color = colorScheme.onSurfaceVariant.copy(alpha = PLACEHOLDER_ALPHA),
                        )
                    }
                    innerTextField()
                }
            },
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(I18nRes.string.common_playlist_name_helper),
                style = MaterialTheme.typography.labelSmall,
                letterSpacing = 0.8.sp,
                color = colorScheme.onSurfaceVariant,
            )
            Text(
                text =
                    stringResource(
                        I18nRes.string.common_character_counter,
                        nameState.text.length,
                        MAX_PLAYLIST_NAME_LENGTH,
                    ),
                style = MaterialTheme.typography.labelSmall,
                color = colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
internal fun PlaylistFormDescriptionCard(
    descriptionState: TextFieldState,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(CardCornerRadius))
                .background(playlistFormCardColor())
                .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(I18nRes.string.common_playlist_field_description_optional),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.2.sp,
            color = colorScheme.onSurfaceVariant,
        )
        BasicTextField(
            state = descriptionState,
            lineLimits = TextFieldLineLimits.MultiLine(maxHeightInLines = DESCRIPTION_MAX_LINES),
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = colorScheme.onSurface),
            cursorBrush = SolidColor(colorScheme.primary),
            modifier = Modifier.fillMaxWidth(),
            decorator = { innerTextField ->
                Box(modifier = Modifier.fillMaxWidth()) {
                    if (descriptionState.text.isEmpty()) {
                        Text(
                            text =
                                stringResource(
                                    I18nRes.string.common_playlist_description_placeholder,
                                ),
                            style = MaterialTheme.typography.bodyLarge,
                            color = colorScheme.onSurfaceVariant.copy(alpha = PLACEHOLDER_ALPHA),
                        )
                    }
                    innerTextField()
                }
            },
        )
    }
}

@Composable
internal fun PlaylistShapePickerSection(
    selectedShape: PlaylistCoverShape,
    onSelectShape: (PlaylistCoverShape) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = stringResource(I18nRes.string.common_playlist_field_shape),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.2.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            PlaylistCoverShape.entries.forEach { shape ->
                PlaylistShapeTile(
                    shape = shape,
                    isSelected = shape == selectedShape,
                    onClick = { onSelectShape(shape) },
                )
            }
        }
    }
}

@Composable
private fun PlaylistShapeTile(
    shape: PlaylistCoverShape,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val containerColor = if (isSelected) colorScheme.onSurface else colorScheme.surfaceContainer
    val glyphColor = if (isSelected) colorScheme.surfaceContainerLowest else colorScheme.onSurface
    val shapeLabel = stringResource(shape.labelRes())
    Box(
        modifier =
            Modifier.size(ShapeTileSize)
                .clip(RoundedCornerShape(ShapeTileCorner))
                .background(containerColor)
                .semantics {
                    contentDescription = shapeLabel
                    selected = isSelected
                }
                .clickable(role = Role.RadioButton, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier =
                Modifier.size(ShapeGlyphSize).clip(shape.toComposeShape()).background(glyphColor),
        )
    }
}

@Composable
internal fun PlaylistPatternPickerSection(
    selectedPattern: PlaylistCoverPattern,
    onSelectPattern: (PlaylistCoverPattern) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = stringResource(I18nRes.string.common_playlist_field_pattern),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.2.sp,
            color = colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PlaylistCoverPattern.entries.forEach { pattern ->
                val isSelected = pattern == selectedPattern
                val fillColor = if (isSelected) colorScheme.onSurface else Color.Transparent
                val labelColor =
                    if (isSelected) colorScheme.surfaceContainerLowest else colorScheme.onSurface
                Box(
                    modifier =
                        Modifier.height(PatternPillHeight)
                            .clip(CircleShape)
                            .background(fillColor)
                            .then(
                                if (isSelected) {
                                    Modifier
                                } else {
                                    Modifier.border(1.dp, colorScheme.outline, CircleShape)
                                },
                            )
                            .semantics { selected = isSelected }
                            .clickable(role = Role.RadioButton) { onSelectPattern(pattern) }
                            .padding(horizontal = 18.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(pattern.labelRes()),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        color = labelColor,
                    )
                }
            }
        }
    }
}

@Composable
internal fun PlaylistColorPickerSection(
    selectedColor: PlaylistCoverColor,
    onSelectColor: (PlaylistCoverColor) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = stringResource(I18nRes.string.common_playlist_field_colour),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.2.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PlaylistCoverColor.entries.forEach { swatch ->
                PlaylistColorSwatchItem(
                    swatch = swatch,
                    isSelected = swatch == selectedColor,
                    onClick = { onSelectColor(swatch) },
                )
            }
        }
    }
}

@Composable
private fun PlaylistColorSwatchItem(
    swatch: PlaylistCoverColor,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val outerShape = if (isSelected) RoundedCornerShape(SwatchSelectedOuterCorner) else CircleShape
    val outerBorder =
        if (isSelected) Modifier.border(2.dp, colorScheme.onSurface, outerShape) else Modifier
    val swatchLabel = stringResource(swatch.labelRes(LocalTimbreBrandAccent.current))

    Box(
        modifier =
            Modifier.size(SwatchOuterSize)
                .then(outerBorder)
                .clip(outerShape)
                .semantics {
                    contentDescription = swatchLabel
                    selected = isSelected
                }
                .clickable(role = Role.RadioButton, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        PlaylistColorSwatchFill(swatch = swatch, isSelected = isSelected)
    }
}

@Composable
private fun PlaylistColorSwatchFill(
    swatch: PlaylistCoverColor,
    isSelected: Boolean,
) {
    val innerShape = if (isSelected) RoundedCornerShape(SwatchSelectedInnerCorner) else CircleShape
    val innerSize = if (isSelected) SwatchSelectedInnerSize else SwatchUnselectedSize
    val strokeModifier =
        if (!swatch.isDarkSwatch && !isSelected) {
            Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, innerShape)
        } else {
            Modifier
        }

    Box(
        modifier =
            Modifier.size(innerSize)
                .clip(innerShape)
                .background(swatch.containerColor(LocalTimbreBrandAccent.current))
                .then(strokeModifier),
        contentAlignment = Alignment.Center,
    ) {
        if (isSelected) {
            PixelIcon(
                imageVector = TimbreIcons.Check,
                contentDescription = null,
                tint = if (swatch.isDarkSwatch) Color.White else LightSwatchInk,
                modifier = Modifier.size(CheckIconSize),
            )
        }
    }
}

@Composable
internal fun PlaylistPinToHomeCard(
    isPinnedToHome: Boolean,
    onPinnedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(CardCornerRadius))
                .background(playlistFormCardColor())
                .clickable(role = Role.Switch) { onPinnedChange(!isPinnedToHome) }
                .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = stringResource(I18nRes.string.common_playlist_pin_to_home_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = colorScheme.onSurface,
            )
            Text(
                text = stringResource(I18nRes.string.common_playlist_pin_to_home_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = isPinnedToHome,
            onCheckedChange = onPinnedChange,
            colors =
                SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = colorScheme.primary,
                    uncheckedThumbColor = colorScheme.surfaceContainerLowest,
                    uncheckedTrackColor = colorScheme.surfaceContainerHighest,
                    uncheckedBorderColor = Color.Transparent,
                ),
        )
    }
}
