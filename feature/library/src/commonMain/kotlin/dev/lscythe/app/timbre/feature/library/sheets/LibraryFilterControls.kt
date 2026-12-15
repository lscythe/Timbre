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

package dev.lscythe.app.timbre.feature.library.sheets

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.designsystem.component.PixelIcon
import dev.lscythe.app.timbre.core.designsystem.theme.LocalTimbreDarkTheme
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.library_filter_downloaded_only_subtitle
import dev.lscythe.app.timbre.core.i18n.library_filter_downloaded_only_title
import dev.lscythe.app.timbre.core.resources.icons.Check
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import kotlinx.collections.immutable.ImmutableList
import org.jetbrains.compose.resources.stringResource

private const val SELECTED_SEGMENT_WEIGHT = 1.35f
private val SegmentHeight = 48.dp
private val SegmentOuterRadius = 24.dp
private val SegmentInnerRadius = 8.dp
private val SegmentGap = 3.dp
private val ToggleCardRadius = 20.dp

@Composable
internal fun FilterSectionBlock(
    eyebrow: String,
    labels: ImmutableList<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = eyebrow,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(SegmentGap),
        ) {
            labels.forEachIndexed { index, label ->
                val isSelected = index == selectedIndex
                ExpressiveConnectedSegment(
                    label = label,
                    isSelected = isSelected,
                    isFirst = index == 0,
                    isLast = index == labels.lastIndex,
                    onClick = { onSelect(index) },
                    modifier = Modifier.weight(if (isSelected) SELECTED_SEGMENT_WEIGHT else 1f),
                )
            }
        }
    }
}

@Composable
private fun ExpressiveConnectedSegment(
    label: String,
    isSelected: Boolean,
    isFirst: Boolean,
    isLast: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val startRadius by
        animateDpAsState(
            targetValue = if (isSelected || isFirst) SegmentOuterRadius else SegmentInnerRadius,
            label = "segment_start_radius",
        )
    val endRadius by
        animateDpAsState(
            targetValue = if (isSelected || isLast) SegmentOuterRadius else SegmentInnerRadius,
            label = "segment_end_radius",
        )
    val shape =
        RoundedCornerShape(
            topStart = startRadius,
            bottomStart = startRadius,
            topEnd = endRadius,
            bottomEnd = endRadius,
        )
    val containerColor =
        if (isSelected) {
            MaterialTheme.colorScheme.onSurface
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        }
    val contentColor =
        if (isSelected) {
            MaterialTheme.colorScheme.surface
        } else {
            MaterialTheme.colorScheme.onSurface
        }

    Surface(
        onClick = onClick,
        shape = shape,
        color = containerColor,
        contentColor = contentColor,
        modifier = modifier.height(SegmentHeight),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
        ) {
            if (isSelected) {
                PixelIcon(
                    imageVector = TimbreIcons.Check,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                )
            }
            Text(
                text = label,
                style =
                    MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                    ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
internal fun DownloadedOnlyToggleCard(
    isChecked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val cardColor =
        if (LocalTimbreDarkTheme.current) {
            MaterialTheme.colorScheme.surfaceContainerHigh
        } else {
            MaterialTheme.colorScheme.surface
        }
    Surface(
        shape = RoundedCornerShape(ToggleCardRadius),
        color = cardColor,
        modifier =
            Modifier.fillMaxWidth().clip(RoundedCornerShape(ToggleCardRadius)).clickable(
                role = Role.Switch,
            ) {
                onCheckedChange(!isChecked)
            },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = stringResource(I18nRes.string.library_filter_downloaded_only_title),
                    style =
                        MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(I18nRes.string.library_filter_downloaded_only_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(checked = isChecked, onCheckedChange = onCheckedChange)
        }
    }
}
