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

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.search_meta_filters_on
import dev.lscythe.app.timbre.core.i18n.search_result_count
import dev.lscythe.app.timbre.core.i18n.search_source_count
import dev.lscythe.app.timbre.domain.library.search.SearchCategory
import dev.lscythe.app.timbre.feature.search.SearchCategoryCountsUi
import dev.lscythe.app.timbre.feature.search.SearchScreenActions
import dev.lscythe.app.timbre.feature.search.SearchUiState
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private const val TOP_ORDER = 0
private const val SONGS_ORDER = 1
private const val ARTISTS_ORDER = 2
private const val ALBUMS_ORDER = 3
private const val STATIONS_ORDER = 4
private const val FALLBACK_ORDER = 5

private val SectionModifier =
    Modifier.padding(
        start = SearchHorizontalPadding,
        end = SearchHorizontalPadding,
        top = SearchSectionSpacing,
    )

internal fun LazyListScope.searchResultsItems(
    uiState: SearchUiState,
    actions: SearchScreenActions,
) {
    val category = uiState.selectedCategory
    if (uiState.offlineSources.isNotEmpty()) {
        item(key = "search_offline", contentType = "search_offline") {
            SearchOfflineBanner(
                offlineSources = uiState.offlineSources,
                onRetryClick = {
                    actions.onRetryOfflineSource(uiState.offlineSources.first().sourceId)
                },
                modifier = Modifier.padding(horizontal = SearchHorizontalPadding),
            )
        }
    }
    item(key = "search_meta", contentType = "search_meta") { SearchResultsMetaLabel(uiState) }
    if (isCategoryResultEmpty(category, uiState.counts)) {
        item(key = "search_empty_category", contentType = "search_empty_category") {
            SearchEmptyCategoryCard(
                category = category,
                query = uiState.submittedQuery,
                counts = uiState.counts,
                onShowAllClick = { actions.onSelectCategory(SearchCategory.ALL) },
                modifier = SectionModifier.then(rememberRiseIn(TOP_ORDER)),
            )
        }
    } else {
        searchPopulatedItems(uiState, actions)
    }
    item(key = "search_fallback", contentType = "search_fallback") {
        SearchExternalFallbackCard(
            query = uiState.submittedQuery,
            onClick = actions.onSearchInvidiousClick,
            modifier = SectionModifier.then(rememberRiseIn(FALLBACK_ORDER)),
        )
    }
}

private fun LazyListScope.searchPopulatedItems(
    uiState: SearchUiState,
    actions: SearchScreenActions,
) {
    val topResult = uiState.topResult
    if (uiState.selectedCategory == SearchCategory.ALL && topResult != null) {
        item(key = "search_top_result", contentType = "search_top_result") {
            SearchTopResultCard(
                topResult = topResult,
                highlightTerms = uiState.highlightTerms,
                onClick = { actions.onTopResultClick(topResult) },
                onPlayClick = actions.onTopResultPlayClick,
                modifier = SectionModifier.then(rememberRiseIn(TOP_ORDER)),
            )
        }
    }
    if (uiState.shows(SearchCategory.SONGS, uiState.tracks)) {
        searchSongsSection(uiState, actions, SONGS_ORDER)
    }
    if (uiState.shows(SearchCategory.ARTISTS, uiState.artists)) {
        searchArtistsSection(uiState, actions, ARTISTS_ORDER)
    }
    if (uiState.shows(SearchCategory.ALBUMS, uiState.albums + uiState.playlists)) {
        searchAlbumsSection(uiState, actions, ALBUMS_ORDER)
    }
    if (uiState.shows(SearchCategory.RADIO, uiState.stations)) {
        searchStationsSection(uiState, actions, STATIONS_ORDER)
    }
}

private fun SearchUiState.shows(category: SearchCategory, items: List<Any>): Boolean =
    items.isNotEmpty() && (selectedCategory == SearchCategory.ALL || selectedCategory == category)

private fun LazyListScope.searchArtistsSection(
    uiState: SearchUiState,
    actions: SearchScreenActions,
    order: Int,
) {
    if (uiState.selectedCategory == SearchCategory.ARTISTS) {
        artistsVerticalListItems(uiState.artists, uiState.highlightTerms, actions.onArtistClick)
    } else {
        item(key = "artists_carousel", contentType = "artists_carousel") {
            ArtistsResultSection(
                artists = uiState.artists,
                highlightTerms = uiState.highlightTerms,
                onArtistClick = actions.onArtistClick,
                modifier = Modifier.padding(top = SearchSectionSpacing).then(rememberRiseIn(order)),
            )
        }
    }
}

private fun LazyListScope.searchAlbumsSection(
    uiState: SearchUiState,
    actions: SearchScreenActions,
    order: Int,
) {
    if (uiState.selectedCategory == SearchCategory.ALBUMS) {
        albumsAndPlaylistsVerticalListItems(
            uiState.albums,
            uiState.playlists,
            uiState.highlightTerms,
            actions.onAlbumClick,
            actions.onPlaylistClick,
        )
    } else {
        item(key = "albums_carousel", contentType = "albums_carousel") {
            AlbumsAndPlaylistsResultSection(
                uiState = uiState,
                onAlbumClick = actions.onAlbumClick,
                onPlaylistClick = actions.onPlaylistClick,
                modifier = Modifier.padding(top = SearchSectionSpacing).then(rememberRiseIn(order)),
            )
        }
    }
}

@Composable
private fun SearchResultsMetaLabel(uiState: SearchUiState) {
    val results =
        pluralStringResource(
            I18nRes.plurals.search_result_count,
            uiState.counts.all,
            uiState.counts.all,
        )
    val sources =
        pluralStringResource(
            I18nRes.plurals.search_source_count,
            uiState.activeSourceCount,
            uiState.activeSourceCount,
        )
    val filters =
        if (uiState.hasActiveFilters) {
            stringResource(I18nRes.string.search_meta_filters_on)
        } else {
            null
        }
    SearchMonoSectionLabel(
        text = listOfNotNull(results, sources, filters).joinToString(" · "),
        modifier =
            Modifier.padding(
                start = SearchHorizontalPadding,
                end = SearchHorizontalPadding,
                top = 8.dp,
            ),
    )
}

private fun isCategoryResultEmpty(
    category: SearchCategory,
    counts: SearchCategoryCountsUi,
): Boolean =
    when (category) {
        SearchCategory.ALL -> false
        SearchCategory.SONGS -> counts.songs == 0
        SearchCategory.ARTISTS -> counts.artists == 0
        SearchCategory.ALBUMS -> counts.albumsAndPlaylists == 0
        SearchCategory.RADIO -> counts.radio == 0
    }
