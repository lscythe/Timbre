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

package dev.lscythe.app.timbre.feature.search.sections

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.search_tab_albums
import dev.lscythe.app.timbre.core.i18n.search_tab_all
import dev.lscythe.app.timbre.core.i18n.search_tab_artists
import dev.lscythe.app.timbre.core.i18n.search_tab_radio
import dev.lscythe.app.timbre.core.i18n.search_tab_songs
import dev.lscythe.app.timbre.domain.library.search.SearchCategory
import dev.lscythe.app.timbre.feature.search.SearchCategoryCountsUi
import org.jetbrains.compose.resources.stringResource

private const val EMPTY_CHIP_ALPHA = 0.45f
private const val COUNT_ALPHA = 0.6f
private val ChipHeight = 36.dp
private val SelectedRadius = 10.dp
private val IdleRadius = 18.dp

@Composable
internal fun SearchCategoryChips(
    selected: SearchCategory,
    counts: SearchCategoryCountsUi,
    onSelectCategory: (SearchCategory) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = SearchHorizontalPadding),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        items(items = SearchCategory.entries, key = { category -> category.name }) { category ->
            SearchCategoryChip(
                label = categoryLabel(category),
                count = categoryCount(category, counts),
                isSelected = selected == category,
                isDimmed = categoryCount(category, counts) == 0 && selected != category,
                onClick = { onSelectCategory(category) },
            )
        }
    }
}

@Composable
private fun categoryLabel(category: SearchCategory): String =
    stringResource(
        when (category) {
            SearchCategory.ALL -> I18nRes.string.search_tab_all
            SearchCategory.SONGS -> I18nRes.string.search_tab_songs
            SearchCategory.ARTISTS -> I18nRes.string.search_tab_artists
            SearchCategory.ALBUMS -> I18nRes.string.search_tab_albums
            SearchCategory.RADIO -> I18nRes.string.search_tab_radio
        },
    )

private fun categoryCount(category: SearchCategory, counts: SearchCategoryCountsUi): Int =
    when (category) {
        SearchCategory.ALL -> counts.all
        SearchCategory.SONGS -> counts.songs
        SearchCategory.ARTISTS -> counts.artists
        SearchCategory.ALBUMS -> counts.albumsAndPlaylists
        SearchCategory.RADIO -> counts.radio
    }

@Composable
private fun SearchCategoryChip(
    label: String,
    count: Int,
    isSelected: Boolean,
    isDimmed: Boolean,
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val radius by
        animateDpAsState(
            targetValue = if (isSelected) SelectedRadius else IdleRadius,
            label = "search_chip_radius",
        )
    val content = if (isSelected) searchInvertedPillContent() else colorScheme.onSurface
    Surface(
        selected = isSelected,
        onClick = onClick,
        shape = RoundedCornerShape(radius),
        color = if (isSelected) searchInvertedPillBg() else Color.Transparent,
        contentColor = content,
        border = if (isSelected) null else BorderStroke(1.dp, colorScheme.outline),
        modifier = Modifier.alpha(if (isDimmed) EMPTY_CHIP_ALPHA else 1f),
    ) {
        Row(
            modifier = Modifier.height(ChipHeight).padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            val style =
                MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                )
            Text(text = label, style = style, maxLines = 1)
            Text(
                text = count.toString(),
                style = style,
                color = content.copy(alpha = COUNT_ALPHA),
                maxLines = 1,
            )
        }
    }
}
