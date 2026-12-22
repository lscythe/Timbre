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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.lscythe.app.timbre.core.designsystem.component.PixelIcon
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.asString
import dev.lscythe.app.timbre.core.i18n.settings_cd_move_source_down
import dev.lscythe.app.timbre.core.i18n.settings_cd_move_source_up
import dev.lscythe.app.timbre.core.i18n.settings_cd_source_row
import dev.lscythe.app.timbre.core.resources.icons.ChevronDown
import dev.lscythe.app.timbre.core.resources.icons.ChevronRight
import dev.lscythe.app.timbre.core.resources.icons.ChevronUp
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun SourceRow(
    row: SourceRowUi,
    position: Int,
    shape: Shape,
    moveControls: SourceMoveControls?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val rowName = row.name.asString()
    val rowKind = row.kindLabel.asString()
    val rowStatusText = row.status.text.asString()
    val rowContent: @Composable () -> Unit = {
        Row(
            modifier =
                Modifier.fillMaxWidth()
                    .padding(start = 10.dp, top = 12.dp, end = 14.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = position.toString(),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(18.dp),
            )
            SourceGlyph(mark = row.mark, size = 44.dp)
            SourceTitleBlock(
                name = rowName,
                trust = row.trust,
                kindLabel = rowKind,
                status = row.status,
                modifier = Modifier.weight(1f),
            )
            if (moveControls != null) {
                SourceMoveButtons(name = rowName, controls = moveControls)
            } else {
                SourcesChevron()
            }
        }
    }
    val description =
        stringResource(
            I18nRes.string.settings_cd_source_row,
            rowName,
            rowKind.lowercase(),
            rowStatusText.lowercase(),
        )
    if (moveControls == null) {
        Surface(
            onClick = onClick,
            shape = shape,
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            modifier = modifier.fillMaxWidth().semantics { contentDescription = description },
            content = rowContent,
        )
    } else {
        Surface(
            shape = shape,
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            modifier = modifier.fillMaxWidth(),
            content = rowContent,
        )
    }
}

@Composable
private fun SourceMoveButtons(name: String, controls: SourceMoveControls) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        MoveButton(
            icon = TimbreIcons.ChevronUp,
            label = stringResource(I18nRes.string.settings_cd_move_source_up, name),
            isEnabled = controls.isUpEnabled,
            shape =
                RoundedCornerShape(
                    topStart = 14.dp,
                    topEnd = 14.dp,
                    bottomStart = 4.dp,
                    bottomEnd = 4.dp,
                ),
            onClick = controls.onMoveUp,
        )
        MoveButton(
            icon = TimbreIcons.ChevronDown,
            label = stringResource(I18nRes.string.settings_cd_move_source_down, name),
            isEnabled = controls.isDownEnabled,
            shape =
                RoundedCornerShape(
                    topStart = 4.dp,
                    topEnd = 4.dp,
                    bottomStart = 14.dp,
                    bottomEnd = 14.dp,
                ),
            onClick = controls.onMoveDown,
        )
    }
}

@Composable
private fun MoveButton(
    icon: ImageVector,
    label: String,
    isEnabled: Boolean,
    shape: Shape,
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        enabled = isEnabled,
        shape = shape,
        color = colorScheme.surfaceContainerHigh,
        contentColor = colorScheme.onSurface.copy(alpha = if (isEnabled) 1f else DISABLED_ALPHA),
        modifier = Modifier.size(width = 44.dp, height = 28.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            PixelIcon(
                imageVector = icon,
                contentDescription = label,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
internal fun SourcesChevron(
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    PixelIcon(
        imageVector = TimbreIcons.ChevronRight,
        contentDescription = null,
        tint = tint,
        modifier = modifier.size(18.dp),
    )
}
