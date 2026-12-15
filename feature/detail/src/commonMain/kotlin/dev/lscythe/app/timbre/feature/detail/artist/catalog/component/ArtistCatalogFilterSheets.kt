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

package dev.lscythe.app.timbre.feature.detail.artist.catalog.component

import androidx.compose.runtime.Composable
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.detail_filter_section_sort
import dev.lscythe.app.timbre.core.i18n.detail_filter_section_type
import dev.lscythe.app.timbre.core.i18n.detail_filter_show_releases
import dev.lscythe.app.timbre.core.i18n.detail_filter_show_songs
import dev.lscythe.app.timbre.core.i18n.detail_filter_title_albums
import dev.lscythe.app.timbre.core.i18n.detail_filter_title_songs
import dev.lscythe.app.timbre.feature.detail.artist.DiscographyFilter
import dev.lscythe.app.timbre.feature.detail.artist.catalog.ArtistAlbumSortOrder
import dev.lscythe.app.timbre.feature.detail.artist.catalog.ArtistCatalogAction
import dev.lscythe.app.timbre.feature.detail.artist.catalog.ArtistCatalogUiState
import dev.lscythe.app.timbre.feature.detail.artist.catalog.ArtistSongSortOrder
import dev.lscythe.app.timbre.feature.detail.artist.catalog.labelRes
import dev.lscythe.app.timbre.feature.detail.artist.labelRes
import dev.lscythe.app.timbre.feature.detail.common.component.CatalogFilterSegmentSection
import dev.lscythe.app.timbre.feature.detail.common.component.CatalogFilterSheet
import dev.lscythe.app.timbre.feature.detail.common.component.LikedOnlyToggleCard
import kotlinx.collections.immutable.toImmutableList
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun ArtistSongsFilterSheet(
    uiState: ArtistCatalogUiState,
    onAction: (ArtistCatalogAction) -> Unit,
    onDismiss: () -> Unit,
) {
    val sortLabels =
        ArtistSongSortOrder.entries.map { stringResource(it.labelRes()) }.toImmutableList()
    CatalogFilterSheet(
        title = stringResource(I18nRes.string.detail_filter_title_songs),
        ctaLabel =
            pluralStringResource(
                I18nRes.plurals.detail_filter_show_songs,
                uiState.songs.size,
                uiState.songs.size,
            ),
        onReset = {
            if (uiState.songSortOrder != ArtistSongSortOrder.POPULAR) {
                onAction(ArtistCatalogAction.SelectSongSort(ArtistSongSortOrder.POPULAR))
            }
            if (uiState.isLikedOnly) {
                onAction(ArtistCatalogAction.ToggleLikedOnly)
            }
        },
        onDismiss = onDismiss,
    ) {
        CatalogFilterSegmentSection(
            eyebrow = stringResource(I18nRes.string.detail_filter_section_sort),
            labels = sortLabels,
            selectedIndex = uiState.songSortOrder.ordinal,
            onSelect = { idx ->
                onAction(ArtistCatalogAction.SelectSongSort(ArtistSongSortOrder.entries[idx]))
            },
        )
        if (uiState.likedSongCount > 0) {
            LikedOnlyToggleCard(
                likedCount = uiState.likedSongCount,
                isChecked = uiState.isLikedOnly,
                onCheckedChange = { onAction(ArtistCatalogAction.ToggleLikedOnly) },
            )
        }
    }
}

@Composable
internal fun ArtistAlbumsFilterSheet(
    uiState: ArtistCatalogUiState,
    onAction: (ArtistCatalogAction) -> Unit,
    onDismiss: () -> Unit,
) {
    val sortLabels =
        ArtistAlbumSortOrder.entries.map { stringResource(it.labelRes()) }.toImmutableList()
    val typeLabels =
        DiscographyFilter.entries.map { stringResource(it.labelRes()) }.toImmutableList()
    CatalogFilterSheet(
        title = stringResource(I18nRes.string.detail_filter_title_albums),
        ctaLabel =
            pluralStringResource(
                I18nRes.plurals.detail_filter_show_releases,
                uiState.releases.size,
                uiState.releases.size,
            ),
        onReset = {
            if (uiState.albumSortOrder != ArtistAlbumSortOrder.NEWEST) {
                onAction(ArtistCatalogAction.SelectAlbumSort(ArtistAlbumSortOrder.NEWEST))
            }
            if (uiState.discographyFilter != DiscographyFilter.ALL) {
                onAction(ArtistCatalogAction.SelectDiscographyFilter(DiscographyFilter.ALL))
            }
        },
        onDismiss = onDismiss,
    ) {
        CatalogFilterSegmentSection(
            eyebrow = stringResource(I18nRes.string.detail_filter_section_sort),
            labels = sortLabels,
            selectedIndex = uiState.albumSortOrder.ordinal,
            onSelect = { idx ->
                onAction(ArtistCatalogAction.SelectAlbumSort(ArtistAlbumSortOrder.entries[idx]))
            },
        )
        CatalogFilterSegmentSection(
            eyebrow = stringResource(I18nRes.string.detail_filter_section_type),
            labels = typeLabels,
            selectedIndex = uiState.discographyFilter.ordinal,
            onSelect = { idx ->
                onAction(
                    ArtistCatalogAction.SelectDiscographyFilter(DiscographyFilter.entries[idx]),
                )
            },
        )
    }
}
