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

package dev.lscythe.app.timbre.feature.player.lyrics

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.lscythe.app.timbre.core.designsystem.component.PixelIcon
import dev.lscythe.app.timbre.core.designsystem.component.sheet.SheetCloseButton
import dev.lscythe.app.timbre.core.designsystem.component.sheet.TimbreBottomSheet
import dev.lscythe.app.timbre.core.designsystem.theme.TimbreRadius
import dev.lscythe.app.timbre.core.designsystem.theme.TimbreSpacing
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.asString
import dev.lscythe.app.timbre.core.i18n.lyrics_cd_earlier
import dev.lscythe.app.timbre.core.i18n.lyrics_cd_later
import dev.lscythe.app.timbre.core.i18n.lyrics_sheet_remember
import dev.lscythe.app.timbre.core.i18n.lyrics_sheet_title
import dev.lscythe.app.timbre.core.i18n.lyrics_timing
import dev.lscythe.app.timbre.core.model.LyricsSource
import dev.lscythe.app.timbre.core.model.LyricsSync
import dev.lscythe.app.timbre.core.resources.icons.Minus
import dev.lscythe.app.timbre.core.resources.icons.Plus
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import kotlinx.collections.immutable.ImmutableList
import org.jetbrains.compose.resources.stringResource

private val SheetHorizontalPadding = 20.dp
private val RowMinHeight = 68.dp
private val RowGap = 3.dp
private val InnerCorner = 6.dp
private val TimingButtonWidth = 64.dp
private val TimingButtonHeight = 48.dp
private val TimingIconSize = 20.dp
private val EarlierButtonShape =
    RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp, topEnd = 8.dp, bottomEnd = 8.dp)
private val LaterButtonShape =
    RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp, topEnd = 24.dp, bottomEnd = 24.dp)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LyricsSourceSheet(
    uiState: LyricsUiState,
    onChooseSource: (LyricsSource) -> Unit,
    onStepOffset: (Int) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TimbreBottomSheet(onDismissRequest = onDismiss, modifier = modifier) {
        Column(
            modifier =
                Modifier.fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = SheetHorizontalPadding)
                    .padding(bottom = TimbreSpacing.Medium),
            verticalArrangement = Arrangement.spacedBy(TimbreSpacing.Compact),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(I18nRes.string.lyrics_sheet_title),
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.weight(1f),
                )
                SheetCloseButton(onClick = onDismiss)
            }
            SourceRows(rows = uiState.sourceRows, onChooseSource = onChooseSource)
            Text(
                text = stringResource(I18nRes.string.lyrics_sheet_remember),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val content = uiState.content
            if (content is LyricsContent.Found && content.sync != LyricsSync.NONE) {
                TimingRow(offsetMs = uiState.offsetMs, onStepOffset = onStepOffset)
            }
        }
    }
}

@Composable
private fun SourceRows(
    rows: ImmutableList<LyricsSourceRowUi>,
    onChooseSource: (LyricsSource) -> Unit,
) {
    Column(
        modifier = Modifier.selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(RowGap),
    ) {
        rows.forEachIndexed { index, row ->
            SourceRow(
                row = row,
                topCorner = if (index == 0) TimbreRadius.Large else InnerCorner,
                bottomCorner = if (index == rows.lastIndex) TimbreRadius.Large else InnerCorner,
                onClick = { onChooseSource(row.source) },
            )
        }
    }
}

@Composable
private fun SourceRow(
    row: LyricsSourceRowUi,
    topCorner: Dp,
    bottomCorner: Dp,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val isSelected = row.isSelected
    val contentColor = if (isSelected) colors.inverseOnSurface else colors.onSurface
    val detailColor = if (isSelected) colors.inverseOnSurface else colors.onSurfaceVariant
    val shape =
        if (isSelected) {
            RoundedCornerShape(TimbreRadius.Large)
        } else {
            RoundedCornerShape(
                topStart = topCorner,
                topEnd = topCorner,
                bottomStart = bottomCorner,
                bottomEnd = bottomCorner,
            )
        }
    Surface(
        shape = shape,
        color = if (isSelected) colors.inverseSurface else colors.surfaceContainerHighest,
        contentColor = contentColor,
    ) {
        Row(
            modifier =
                Modifier.fillMaxWidth()
                    .selectable(
                        selected = isSelected,
                        enabled = row.isSelectable,
                        role = Role.RadioButton,
                        onClick = onClick,
                    )
                    .heightIn(min = RowMinHeight)
                    .padding(horizontal = TimbreSpacing.Medium, vertical = TimbreSpacing.Small),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(TimbreSpacing.Compact),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(row.source.titleRes),
                    style =
                        MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                )
                Text(
                    text = row.detail.asString(),
                    style = MaterialTheme.typography.bodySmall,
                    color = detailColor,
                )
            }
            row.sync?.let { sync ->
                Text(
                    text = stringResource(sync.labelRes).uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                )
            }
        }
    }
}

@Composable
private fun TimingRow(offsetMs: Long, onStepOffset: (Int) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(TimbreSpacing.Small),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(I18nRes.string.lyrics_timing),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            )
            Text(
                text = offsetLabel(offsetMs).asString(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(RowGap)) {
            TimingButton(
                icon = TimbreIcons.Minus,
                contentDescription = stringResource(I18nRes.string.lyrics_cd_earlier),
                shape = EarlierButtonShape,
                onClick = { onStepOffset(-1) },
            )
            TimingButton(
                icon = TimbreIcons.Plus,
                contentDescription = stringResource(I18nRes.string.lyrics_cd_later),
                shape = LaterButtonShape,
                onClick = { onStepOffset(1) },
            )
        }
    }
}

@Composable
private fun TimingButton(
    icon: ImageVector,
    contentDescription: String,
    shape: Shape,
    onClick: () -> Unit,
) {
    FilledTonalButton(
        onClick = onClick,
        shape = shape,
        modifier = Modifier.width(TimingButtonWidth).heightIn(min = TimingButtonHeight),
    ) {
        PixelIcon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.size(TimingIconSize),
        )
    }
}
