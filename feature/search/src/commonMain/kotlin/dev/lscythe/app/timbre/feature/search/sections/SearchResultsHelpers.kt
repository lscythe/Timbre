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

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.designsystem.theme.TimbreShapeTokens
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.search_category_albums_lower
import dev.lscythe.app.timbre.core.i18n.search_category_artists_lower
import dev.lscythe.app.timbre.core.i18n.search_category_radio_lower
import dev.lscythe.app.timbre.core.i18n.search_category_songs_lower
import dev.lscythe.app.timbre.core.i18n.search_count_albums_playlists
import dev.lscythe.app.timbre.core.i18n.search_count_artists
import dev.lscythe.app.timbre.core.i18n.search_count_radio
import dev.lscythe.app.timbre.core.i18n.search_count_songs
import dev.lscythe.app.timbre.core.i18n.search_empty_category_but
import dev.lscythe.app.timbre.core.i18n.search_empty_category_title
import dev.lscythe.app.timbre.core.i18n.search_fallback_subtitle
import dev.lscythe.app.timbre.core.i18n.search_fallback_title
import dev.lscythe.app.timbre.core.i18n.search_show_all_results
import dev.lscythe.app.timbre.domain.library.search.SearchCategory
import dev.lscythe.app.timbre.feature.search.SearchCategoryCountsUi
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private val ShowAllHeight = 44.dp
private val FallbackHeight = 56.dp

@Composable
internal fun SearchEmptyCategoryCard(
    category: SearchCategory,
    query: String,
    counts: SearchCategoryCountsUi,
    onShowAllClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val categoryName = resolveCategoryDisplayName(category)
    val parts = buildOtherCategoryParts(category, counts)
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = TimbreShapeTokens.Large,
        color = searchCardSurfaceColor(),
        contentColor = colorScheme.onSurface,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text =
                    stringResource(I18nRes.string.search_empty_category_title, categoryName, query),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = colorScheme.onSurface,
            )
            if (parts.isNotEmpty()) {
                Text(
                    text =
                        stringResource(
                            I18nRes.string.search_empty_category_but,
                            parts.joinToString(", "),
                        ),
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant,
                )
            }
            ShowAllResultsPill(onClick = onShowAllClick)
        }
    }
}

@Composable
private fun ShowAllResultsPill(onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = searchInvertedPillBg(),
        contentColor = searchInvertedPillContent(),
    ) {
        Box(
            modifier = Modifier.height(ShowAllHeight).padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(I18nRes.string.search_show_all_results),
                style =
                    MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                    ),
            )
        }
    }
}

@Composable
private fun resolveCategoryDisplayName(category: SearchCategory): String =
    when (category) {
        SearchCategory.SONGS,
        SearchCategory.ALL -> stringResource(I18nRes.string.search_category_songs_lower)
        SearchCategory.ARTISTS -> stringResource(I18nRes.string.search_category_artists_lower)
        SearchCategory.ALBUMS -> stringResource(I18nRes.string.search_category_albums_lower)
        SearchCategory.RADIO -> stringResource(I18nRes.string.search_category_radio_lower)
    }

@Composable
private fun buildOtherCategoryParts(
    category: SearchCategory,
    counts: SearchCategoryCountsUi,
): List<String> =
    listOfNotNull(
        counts.songs
            .takeIf { it > 0 && category != SearchCategory.SONGS }
            ?.let { pluralStringResource(I18nRes.plurals.search_count_songs, it, it) },
        counts.artists
            .takeIf { it > 0 && category != SearchCategory.ARTISTS }
            ?.let { pluralStringResource(I18nRes.plurals.search_count_artists, it, it) },
        counts.albumsAndPlaylists
            .takeIf { it > 0 && category != SearchCategory.ALBUMS }
            ?.let { pluralStringResource(I18nRes.plurals.search_count_albums_playlists, it, it) },
        counts.radio
            .takeIf { it > 0 && category != SearchCategory.RADIO }
            ?.let { pluralStringResource(I18nRes.plurals.search_count_radio, it, it) },
    )

@Composable
internal fun SearchExternalFallbackCard(
    query: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = TimbreShapeTokens.ExtraLarge,
        color = Color.Transparent,
        contentColor = colorScheme.onSurface,
        border = BorderStroke(1.5.dp, colorScheme.onSurface),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier =
                Modifier.fillMaxWidth()
                    .heightIn(min = FallbackHeight)
                    .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                Text(
                    text = stringResource(I18nRes.string.search_fallback_title),
                    style =
                        MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                )
                Text(
                    text = stringResource(I18nRes.string.search_fallback_subtitle, query),
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(text = "→", style = MaterialTheme.typography.titleMedium)
        }
    }
}
