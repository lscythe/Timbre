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

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.designsystem.component.PixelIcon
import dev.lscythe.app.timbre.core.designsystem.theme.LocalTimbreDarkTheme
import dev.lscythe.app.timbre.core.designsystem.theme.TimbreShapeTokens
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.library_badge_soon
import dev.lscythe.app.timbre.core.i18n.library_header_eyebrow
import dev.lscythe.app.timbre.core.i18n.library_new_mix
import dev.lscythe.app.timbre.core.i18n.library_new_mix_hint
import dev.lscythe.app.timbre.core.i18n.library_new_playlist
import dev.lscythe.app.timbre.core.i18n.library_new_playlist_hint
import dev.lscythe.app.timbre.core.i18n.library_new_sheet_eyebrow
import dev.lscythe.app.timbre.core.i18n.library_new_sheet_heading
import dev.lscythe.app.timbre.core.i18n.library_new_taste_match
import dev.lscythe.app.timbre.core.i18n.library_new_taste_match_hint
import dev.lscythe.app.timbre.core.i18n.library_sort_recent_activity_hint
import dev.lscythe.app.timbre.core.i18n.library_sort_recently_added_hint
import dev.lscythe.app.timbre.core.i18n.library_sort_recently_played_hint
import dev.lscythe.app.timbre.core.i18n.library_sort_recently_saved_hint
import dev.lscythe.app.timbre.core.i18n.library_sort_sheet_title
import dev.lscythe.app.timbre.core.i18n.library_sort_title_ascending_hint
import dev.lscythe.app.timbre.core.i18n.library_sort_title_descending_hint
import dev.lscythe.app.timbre.core.resources.icons.ArrowDownWideNarrow
import dev.lscythe.app.timbre.core.resources.icons.ArrowUpWideNarrow
import dev.lscythe.app.timbre.core.resources.icons.Check
import dev.lscythe.app.timbre.core.resources.icons.Clock
import dev.lscythe.app.timbre.core.resources.icons.Heart
import dev.lscythe.app.timbre.core.resources.icons.Mix
import dev.lscythe.app.timbre.core.resources.icons.PlayFilled
import dev.lscythe.app.timbre.core.resources.icons.PlaylistAdd
import dev.lscythe.app.timbre.core.resources.icons.Plus
import dev.lscythe.app.timbre.core.resources.icons.TasteMatch
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import dev.lscythe.app.timbre.core.ui.PixelSheetDragHandle
import dev.lscythe.app.timbre.domain.library.collection.CollectionSort
import dev.lscythe.app.timbre.feature.library.components.labelRes
import kotlinx.collections.immutable.ImmutableList
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private val SheetCornerRadius = 28.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LibraryBottomSheet(
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    val sheetState =
        rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        )
    val containerColor =
        if (LocalTimbreDarkTheme.current) {
            MaterialTheme.colorScheme.surfaceContainerLow
        } else {
            MaterialTheme.colorScheme.background
        }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = SheetCornerRadius, topEnd = SheetCornerRadius),
        containerColor = containerColor,
        dragHandle = { PixelSheetDragHandle() },
    ) {
        Column(
            modifier =
                Modifier.fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            content()
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
internal fun LibrarySortSheet(
    options: ImmutableList<CollectionSort>,
    selected: CollectionSort,
    onSelect: (CollectionSort) -> Unit,
    onDismiss: () -> Unit,
    eyebrow: String? = null,
) {
    LibraryBottomSheet(onDismiss = onDismiss) {
        SheetHeader(
            eyebrow = eyebrow ?: stringResource(I18nRes.string.library_header_eyebrow),
            title = stringResource(I18nRes.string.library_sort_sheet_title),
        )
        options.forEach { option ->
            SortOptionRow(
                option = option,
                isSelected = option == selected,
                onClick = {
                    onSelect(option)
                    onDismiss()
                },
            )
        }
    }
}

@Composable
internal fun LibraryNewSheet(
    onNewPlaylist: () -> Unit,
    onTasteMatch: () -> Unit,
    onMix: () -> Unit,
    onDismiss: () -> Unit,
) {
    LibraryBottomSheet(onDismiss = onDismiss) {
        SheetHeader(
            eyebrow = stringResource(I18nRes.string.library_new_sheet_eyebrow),
            title = stringResource(I18nRes.string.library_new_sheet_heading),
        )
        PrimaryCreateCard(
            icon = TimbreIcons.PlaylistAdd,
            title = stringResource(I18nRes.string.library_new_playlist),
            description = stringResource(I18nRes.string.library_new_playlist_hint),
            onClick = {
                onDismiss()
                onNewPlaylist()
            },
        )
        Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SoonCreateCard(
                icon = TimbreIcons.TasteMatch,
                title = stringResource(I18nRes.string.library_new_taste_match),
                description = stringResource(I18nRes.string.library_new_taste_match_hint),
                onClick = {
                    onDismiss()
                    onTasteMatch()
                },
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            SoonCreateCard(
                icon = TimbreIcons.Mix,
                title = stringResource(I18nRes.string.library_new_mix),
                description = stringResource(I18nRes.string.library_new_mix_hint),
                onClick = {
                    onDismiss()
                    onMix()
                },
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
        }
    }
}

private val OptionRowMinHeight = 64.dp
private val IconTileSize = 40.dp
private val IconSize = 20.dp

private fun CollectionSort.icon(): ImageVector =
    when (this) {
        CollectionSort.RECENT_ACTIVITY -> TimbreIcons.Clock
        CollectionSort.RECENTLY_SAVED -> TimbreIcons.Heart
        CollectionSort.RECENTLY_PLAYED -> TimbreIcons.PlayFilled
        CollectionSort.RECENTLY_ADDED -> TimbreIcons.Plus
        CollectionSort.TITLE_ASCENDING -> TimbreIcons.ArrowUpWideNarrow
        CollectionSort.TITLE_DESCENDING -> TimbreIcons.ArrowDownWideNarrow
    }

private fun CollectionSort.descriptionRes(): StringResource =
    when (this) {
        CollectionSort.RECENT_ACTIVITY -> I18nRes.string.library_sort_recent_activity_hint
        CollectionSort.RECENTLY_SAVED -> I18nRes.string.library_sort_recently_saved_hint
        CollectionSort.RECENTLY_PLAYED -> I18nRes.string.library_sort_recently_played_hint
        CollectionSort.RECENTLY_ADDED -> I18nRes.string.library_sort_recently_added_hint
        CollectionSort.TITLE_ASCENDING -> I18nRes.string.library_sort_title_ascending_hint
        CollectionSort.TITLE_DESCENDING -> I18nRes.string.library_sort_title_descending_hint
    }

@Composable
private fun SheetHeader(eyebrow: String, title: String) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(start = 4.dp, top = 4.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = eyebrow,
            style =
                MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp,
                ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = title,
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun IconTile(
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = TimbreShapeTokens.Small,
        color = containerColor,
        modifier = modifier.size(IconTileSize),
    ) {
        Box(contentAlignment = Alignment.Center) {
            PixelIcon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(IconSize),
            )
        }
    }
}

private data class SortRowColors(
    val container: Color,
    val content: Color,
    val description: Color,
    val tile: Color,
    val tileContent: Color,
)

@Composable
private fun sortRowColors(isSelected: Boolean): SortRowColors {
    val colors = MaterialTheme.colorScheme
    return if (isSelected) {
        SortRowColors(
            container = colors.primaryContainer,
            content = colors.onPrimaryContainer,
            description = colors.onPrimaryContainer.copy(alpha = 0.72f),
            tile = colors.primary,
            tileContent = colors.onPrimary,
        )
    } else {
        SortRowColors(
            container = Color.Transparent,
            content = colors.onSurface,
            description = colors.onSurfaceVariant,
            tile = colors.surfaceContainerHigh,
            tileContent = colors.onSurface,
        )
    }
}

@Composable
private fun SortOptionRow(option: CollectionSort, isSelected: Boolean, onClick: () -> Unit) {
    val rowColors = sortRowColors(isSelected)
    Surface(
        onClick = onClick,
        shape = TimbreShapeTokens.Medium,
        color = rowColors.container,
        contentColor = rowColors.content,
        modifier = Modifier.fillMaxWidth().heightIn(min = OptionRowMinHeight),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            IconTile(
                icon = option.icon(),
                containerColor = rowColors.tile,
                contentColor = rowColors.tileContent,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = stringResource(option.labelRes()),
                    style =
                        MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = rowColors.content,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(option.descriptionRes()),
                    style = MaterialTheme.typography.bodySmall,
                    color = rowColors.description,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (isSelected) {
                PixelIcon(
                    imageVector = TimbreIcons.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(IconSize),
                )
            }
        }
    }
}

@Composable
private fun PrimaryCreateCard(
    icon: ImageVector,
    title: String,
    description: String,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = TimbreShapeTokens.Large,
        color = colors.primaryContainer,
        contentColor = colors.onPrimaryContainer,
        modifier = Modifier.fillMaxWidth().heightIn(min = 88.dp),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            IconTile(
                icon = icon,
                containerColor = colors.primary,
                contentColor = colors.onPrimary,
                modifier = Modifier.size(56.dp),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onPrimaryContainer,
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onPrimaryContainer.copy(alpha = 0.72f),
                )
            }
        }
    }
}

@Composable
private fun SoonCreateCard(
    icon: ImageVector,
    title: String,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = TimbreShapeTokens.Large,
        color = colors.surfaceContainerHigh,
        contentColor = colors.onSurfaceVariant,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconTile(
                    icon = icon,
                    containerColor = colors.surfaceContainerHighest,
                    contentColor = colors.onSurfaceVariant,
                )
                SoonBadge()
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.onSurface,
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun SoonBadge() {
    Surface(
        shape = TimbreShapeTokens.Full,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        border =
            BorderStroke(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
            ),
    ) {
        Text(
            text = stringResource(I18nRes.string.library_badge_soon),
            style =
                MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                ),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}
