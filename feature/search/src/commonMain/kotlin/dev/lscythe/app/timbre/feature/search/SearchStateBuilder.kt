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

package dev.lscythe.app.timbre.feature.search

import dev.lscythe.app.timbre.core.model.Album
import dev.lscythe.app.timbre.core.model.Artist
import dev.lscythe.app.timbre.core.model.Playlist
import dev.lscythe.app.timbre.core.model.ServerAccountId
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.ui.model.toUi
import dev.lscythe.app.timbre.domain.library.ScopableSource
import dev.lscythe.app.timbre.domain.library.search.LibrarySearchEngine
import dev.lscythe.app.timbre.domain.library.search.SearchCategory
import dev.lscythe.app.timbre.domain.library.search.SearchResults
import dev.lscythe.app.timbre.domain.radio.RadioStation
import dev.lscythe.app.timbre.domain.server.ServerAccount
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList

internal data class SearchBuildInput(
    val query: String,
    val submittedQuery: String,
    val selectedCategory: SearchCategory,
    val recentQueries: List<String>,
    val stationSearch: StationSearch,
    val cachedStations: Collection<RadioStation>,
    val tracks: List<Track>,
    val albums: List<Album>,
    val artists: List<Artist>,
    val playlists: List<Playlist>,
    val sources: List<ScopableSource>,
    val accounts: List<ServerAccount>,
    val syncingAccountIds: Set<ServerAccountId>,
)

internal fun SearchBuildInput.playableStations(): List<RadioStation> =
    if (submittedQuery.isBlank()) {
        cachedStations.suggestedFor(query)
    } else {
        stationSearch.stations
    }

internal object SearchStateBuilder {
    fun build(input: SearchBuildInput): Pair<SearchUiState, SearchResults?> {
        val sourceNames =
            input.sources
                .mapNotNull { source -> source.displayName?.let { source.sourceId to it } }
                .toMap()
        val statuses =
            mapSourceStatuses(
                scopableSources = input.sources,
                accounts = input.accounts,
                syncingAccountIds = input.syncingAccountIds,
            ) + listOfNotNull(mapStationSourceStatus(input.stationSearch))
        val context =
            SearchSourceContext(
                names = sourceNames,
                statuses = statuses.toImmutableList(),
                offlineSources = statuses.filter(SearchSourceStatusUi::isOffline).toImmutableList(),
                activeCount = statuses.size.coerceAtLeast(1),
            )

        return when {
            input.query.isBlank() -> buildIdleState(input, context) to null
            input.submittedQuery.isBlank() -> buildSuggestingState(input, context) to null
            else -> buildSubmittedState(input, context)
        }
    }
}

private data class SearchSourceContext(
    val names: Map<SourceId, String>,
    val statuses: ImmutableList<SearchSourceStatusUi>,
    val offlineSources: ImmutableList<SearchSourceStatusUi>,
    val activeCount: Int,
)

private fun buildIdleState(
    input: SearchBuildInput,
    context: SearchSourceContext,
): SearchUiState =
    SearchUiState(
        query = input.query,
        phase = SearchPhase.IDLE,
        recentQueries = input.recentQueries.toImmutableList(),
        sourceStatuses = context.statuses,
        offlineSources = context.offlineSources,
        activeSourceCount = context.activeCount,
    )

private fun buildSuggestingState(
    input: SearchBuildInput,
    context: SearchSourceContext,
): SearchUiState {
    val suggestions =
        LibrarySearchEngine.suggest(
            rawQuery = input.query,
            recentQueries = input.recentQueries,
            tracks = input.tracks,
            albums = input.albums,
            artists = input.artists,
        )
    val matches =
        suggestions.instantMatches.map(::mapSuggestionMatch) +
            input.playableStations().map { station ->
                SearchSuggestionMatchUi.Station(station.toSearchUi())
            }
    return SearchUiState(
        query = input.query,
        phase = SearchPhase.SUGGESTING,
        recentQueries = input.recentQueries.toImmutableList(),
        suggestions = suggestions.queryCompletions.toImmutableList(),
        instantMatches = matches.toImmutableList(),
        sourceStatuses = context.statuses,
        offlineSources = context.offlineSources,
        activeSourceCount = context.activeCount,
    )
}

private fun buildSubmittedState(
    input: SearchBuildInput,
    context: SearchSourceContext,
): Pair<SearchUiState, SearchResults> {
    val results =
        LibrarySearchEngine.search(
            rawQuery = input.submittedQuery,
            tracks = input.tracks,
            albums = input.albums,
            artists = input.artists,
            playlists = input.playlists,
            sourceNames = context.names,
        )
    val hasNoResults = results.totalCount == 0 && input.stationSearch.stations.isEmpty()
    val state =
        if (hasNoResults) {
            buildNoResultsState(input, context, results)
        } else {
            buildPopulatedResultsState(input, context, results)
        }
    return state to results
}

private fun buildNoResultsState(
    input: SearchBuildInput,
    context: SearchSourceContext,
    results: SearchResults,
): SearchUiState {
    val isStillSearching = input.stationSearch == StationSearch.Searching
    val didYouMean =
        if (isStillSearching) {
            null
        } else {
            LibrarySearchEngine.findDidYouMean(
                rawQuery = input.submittedQuery,
                tracks = input.tracks,
                albums = input.albums,
                artists = input.artists,
            )
        }
    return SearchUiState(
        query = input.query,
        submittedQuery = input.submittedQuery,
        phase = if (isStillSearching) SearchPhase.LOADING else SearchPhase.EMPTY_RESULTS,
        recentQueries = input.recentQueries.toImmutableList(),
        sourceStatuses = context.statuses,
        offlineSources = context.offlineSources,
        activeSourceCount = context.activeCount,
        hasActiveFilters = results.parsedQuery.hasActiveFilters,
        didYouMean = mapDidYouMean(didYouMean),
    )
}

private fun buildPopulatedResultsState(
    input: SearchBuildInput,
    context: SearchSourceContext,
    results: SearchResults,
): SearchUiState =
    SearchUiState(
        query = input.query,
        submittedQuery = input.submittedQuery,
        phase = SearchPhase.RESULTS,
        selectedCategory = input.selectedCategory,
        recentQueries = input.recentQueries.toImmutableList(),
        sourceStatuses = context.statuses,
        offlineSources = context.offlineSources,
        activeSourceCount = context.activeCount,
        hasActiveFilters = results.parsedQuery.hasActiveFilters,
        highlightTerms = results.parsedQuery.highlightTerms.toImmutableList(),
        counts =
            SearchCategoryCountsUi(
                all = results.totalCount + input.stationSearch.stations.size,
                songs = results.tracks.size,
                artists = results.artists.size,
                albumsAndPlaylists = results.albums.size + results.playlists.size,
                radio = input.stationSearch.stations.size,
            ),
        topResult = mapTopResult(results.topResult),
        tracks =
            mapTrackItems(
                results = results,
                selectedCategory = input.selectedCategory,
                sourceNames = context.names,
            ),
        artists =
            results.artists
                .map { match -> match.artist.toUi(trackCount = match.songCount) }
                .toImmutableList(),
        albums =
            results.albums
                .map { match -> match.album.toUi(trackCount = match.trackCount) }
                .toImmutableList(),
        playlists = results.playlists.map(Playlist::toUi).toImmutableList(),
        stations = input.stationSearch.stations.map(RadioStation::toSearchUi).toImmutableList(),
    )
