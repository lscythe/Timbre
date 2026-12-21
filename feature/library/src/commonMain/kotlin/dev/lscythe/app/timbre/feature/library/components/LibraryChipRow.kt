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

package dev.lscythe.app.timbre.feature.library.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.lscythe.app.timbre.core.designsystem.component.PixelIcon
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.library_cd_clear_chip
import dev.lscythe.app.timbre.core.resources.icons.Close
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import dev.lscythe.app.timbre.feature.library.LibraryChip
import dev.lscythe.app.timbre.feature.library.LibrarySubChip
import kotlinx.collections.immutable.ImmutableList
import org.jetbrains.compose.resources.stringResource

private val ChipHorizontalPadding = 16.dp
private const val CHIP_CONTENT_TYPE = "chip"
private const val SUB_CHIP_CONTENT_TYPE = "sub_chip"
private const val CLEAR_CONTENT_TYPE = "clear_chip"
private const val CLEAR_KEY = "clear"
private const val CHIP_FADE_IN_MS = 180
private const val CHIP_FADE_OUT_MS = 120
private const val CHIP_COLOR_ANIM_MS = 180

@Composable
internal fun LibraryChipRow(
    chip: LibraryChip?,
    subChip: LibrarySubChip?,
    subChips: ImmutableList<LibrarySubChip>,
    onChipSelect: (LibraryChip) -> Unit,
    onChipClear: () -> Unit,
    onSubChipSelect: (LibrarySubChip) -> Unit,
    modifier: Modifier = Modifier,
) {
    val rowState = rememberLazyListState()
    LaunchedEffect(chip, subChip) { rowState.scrollToItem(0) }
    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
        LibraryChipLazyRow(
            rowState = rowState,
            chip = chip,
            subChip = subChip,
            subChips = subChips,
            onChipSelect = onChipSelect,
            onChipClear = onChipClear,
            onSubChipSelect = onSubChipSelect,
            modifier = modifier,
        )
    }
}

@Composable
private fun LibraryChipLazyRow(
    rowState: LazyListState,
    chip: LibraryChip?,
    subChip: LibrarySubChip?,
    subChips: ImmutableList<LibrarySubChip>,
    onChipSelect: (LibraryChip) -> Unit,
    onChipClear: () -> Unit,
    onSubChipSelect: (LibrarySubChip) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        state = rowState,
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = ChipHorizontalPadding, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (chip == null) {
            items(
                items = LibraryChip.entries,
                key = { entry -> entry.name },
                contentType = { CHIP_CONTENT_TYPE },
            ) { entry ->
                LibraryChipPill(
                    label = stringResource(entry.labelRes()),
                    isSelected = false,
                    onClick = { onChipSelect(entry) },
                    modifier =
                        Modifier.animateItem(
                            fadeInSpec = tween(CHIP_FADE_IN_MS),
                            fadeOutSpec = tween(CHIP_FADE_OUT_MS),
                            placementSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        ),
                )
            }
        } else {
            item(key = CLEAR_KEY, contentType = CLEAR_CONTENT_TYPE) {
                LibraryClearChip(
                    onClick = onChipClear,
                    modifier =
                        Modifier.animateItem(
                            fadeInSpec = tween(CHIP_FADE_IN_MS),
                            fadeOutSpec = tween(CHIP_FADE_OUT_MS),
                            placementSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        ),
                )
            }
            item(key = chip.name, contentType = CHIP_CONTENT_TYPE) {
                LibraryChipPill(
                    label = stringResource(chip.labelRes()),
                    isSelected = true,
                    onClick = {},
                    modifier =
                        Modifier.animateItem(
                            fadeInSpec = tween(CHIP_FADE_IN_MS),
                            fadeOutSpec = tween(CHIP_FADE_OUT_MS),
                            placementSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        ),
                )
            }
            items(
                items = if (subChip != null) listOf(subChip) else subChips,
                key = { entry -> "sub:${entry.name}" },
                contentType = { SUB_CHIP_CONTENT_TYPE },
            ) { entry ->
                LibraryChipPill(
                    label = stringResource(entry.labelRes()),
                    isSelected = entry == subChip,
                    onClick = { onSubChipSelect(entry) },
                    modifier =
                        Modifier.animateItem(
                            fadeInSpec = tween(CHIP_FADE_IN_MS),
                            fadeOutSpec = tween(CHIP_FADE_OUT_MS),
                            placementSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        ),
                )
            }
        }
    }
}

@Composable
private fun LibraryClearChip(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = modifier,
    ) {
        Box(modifier = Modifier.padding(8.dp), contentAlignment = Alignment.Center) {
            PixelIcon(
                imageVector = TimbreIcons.Close,
                contentDescription = stringResource(I18nRes.string.library_cd_clear_chip),
                modifier = Modifier.size(14.dp),
            )
        }
    }
}

@Composable
private fun LibraryChipPill(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val containerColor by
        animateColorAsState(
            targetValue =
                if (isSelected) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.background
                },
            animationSpec = tween(CHIP_COLOR_ANIM_MS),
            label = "chip_container_color",
        )
    val contentColor by
        animateColorAsState(
            targetValue =
                if (isSelected) {
                    MaterialTheme.colorScheme.surface
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
            animationSpec = tween(CHIP_COLOR_ANIM_MS),
            label = "chip_content_color",
        )
    val border =
        if (isSelected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)

    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = containerColor,
        contentColor = contentColor,
        border = border,
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                maxLines = 1,
            )
        }
    }
}
