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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.lscythe.app.timbre.core.designsystem.component.PixelIcon
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.library_cd_switch_to_grid
import dev.lscythe.app.timbre.core.i18n.library_cd_switch_to_list
import dev.lscythe.app.timbre.core.resources.icons.ChevronDown
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import dev.lscythe.app.timbre.core.resources.icons.ViewGrid
import dev.lscythe.app.timbre.core.resources.icons.ViewList
import dev.lscythe.app.timbre.domain.library.collection.CollectionSort
import dev.lscythe.app.timbre.feature.library.LibraryLayout
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun LibrarySortRow(
    sort: CollectionSort,
    layout: LibraryLayout,
    onOpenSort: () -> Unit,
    onLayoutSelect: (LibraryLayout) -> Unit,
    modifier: Modifier = Modifier,
) {
    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
        Row(
            modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Surface(
                onClick = onOpenSort,
                shape = CircleShape,
                color = MaterialTheme.colorScheme.background,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = stringResource(sort.labelRes()),
                        style =
                            MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                    )
                    PixelIcon(
                        imageVector = TimbreIcons.ChevronDown,
                        contentDescription = null,
                        modifier = Modifier.size(12.dp),
                    )
                }
            }
            LibraryLayoutToggle(layout = layout, onLayoutSelect = onLayoutSelect)
        }
    }
}

@Composable
private fun LibraryLayoutToggle(
    layout: LibraryLayout,
    onLayoutSelect: (LibraryLayout) -> Unit,
) {
    val isList = layout == LibraryLayout.LIST
    Surface(
        onClick = {
            onLayoutSelect(if (isList) LibraryLayout.GRID else LibraryLayout.LIST)
        },
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Box(modifier = Modifier.padding(8.dp), contentAlignment = Alignment.Center) {
            PixelIcon(
                imageVector = if (isList) TimbreIcons.ViewGrid else TimbreIcons.ViewList,
                contentDescription =
                    stringResource(
                        if (isList) {
                            I18nRes.string.library_cd_switch_to_grid
                        } else {
                            I18nRes.string.library_cd_switch_to_list
                        },
                    ),
                modifier = Modifier.size(16.dp),
            )
        }
    }
}
