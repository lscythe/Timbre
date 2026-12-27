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

import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.search_source_live_radio
import dev.lscythe.app.timbre.core.i18n.search_type_album
import dev.lscythe.app.timbre.core.i18n.search_type_artist
import dev.lscythe.app.timbre.core.model.ServerAccountId
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.ui.i18n.sourceLabel
import dev.lscythe.app.timbre.core.ui.model.toUi
import dev.lscythe.app.timbre.domain.library.ScopableSource
import dev.lscythe.app.timbre.domain.library.search.DidYouMeanCandidate
import dev.lscythe.app.timbre.domain.library.search.SearchCategory
import dev.lscythe.app.timbre.domain.library.search.SearchResults
import dev.lscythe.app.timbre.domain.library.search.SearchSuggestionMatch
import dev.lscythe.app.timbre.domain.library.search.TopSearchResult
import dev.lscythe.app.timbre.domain.radio.RadioSourceId
import dev.lscythe.app.timbre.domain.radio.RadioStation
import dev.lscythe.app.timbre.domain.server.ServerAccount
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList

internal fun mapSourceStatuses(
    scopableSources: List<ScopableSource>,
    accounts: List<ServerAccount>,
    syncingAccountIds: Set<ServerAccountId>,
): ImmutableList<SearchSourceStatusUi> {
    val accountsBySource = accounts.associateBy(ServerAccount::sourceId)
    val statuses =
        if (scopableSources.isEmpty()) {
            listOf(
                SearchSourceStatusUi(
                    sourceId = SearchViewModel.DefaultLocalSourceId,
                    label = sourceLabel(SearchViewModel.DefaultLocalSourceId, null),
                    isCompleted = true,
                    isOffline = false,
                ),
            )
        } else {
            scopableSources.map { source ->
                val account = accountsBySource[source.sourceId]
                val isSyncing = account != null && account.id in syncingAccountIds
                val isOffline = account != null && !account.lastSyncError.isNullOrBlank()
                SearchSourceStatusUi(
                    sourceId = source.sourceId,
                    label = sourceLabel(source.sourceId, source.displayName),
                    isCompleted = !isSyncing,
                    isOffline = isOffline,
                )
            }
        }
    return statuses.toImmutableList()
}

internal fun mapSuggestionMatch(match: SearchSuggestionMatch): SearchSuggestionMatchUi =
    when (match) {
        is SearchSuggestionMatch.TrackMatch -> SearchSuggestionMatchUi.Track(match.track.toUi())
        is SearchSuggestionMatch.ArtistMatch ->
            SearchSuggestionMatchUi.Artist(match.artist.toUi(trackCount = match.songCount))
        is SearchSuggestionMatch.AlbumMatch -> SearchSuggestionMatchUi.Album(match.album.toUi())
    }

internal fun mapTopResult(result: TopSearchResult?): SearchTopResultUi? =
    when (result) {
        null -> null
        is TopSearchResult.TrackResult -> SearchTopResultUi.Track(result.track.toUi())
        is TopSearchResult.ArtistResult ->
            SearchTopResultUi.Artist(result.artist.toUi(trackCount = result.songCount))
        is TopSearchResult.AlbumResult ->
            SearchTopResultUi.Album(result.album.toUi(trackCount = result.trackCount))
        is TopSearchResult.PlaylistResult -> SearchTopResultUi.Playlist(result.playlist.toUi())
    }

internal fun mapTrackItems(
    results: SearchResults,
    selectedCategory: SearchCategory,
    sourceNames: Map<SourceId, String>,
): ImmutableList<SearchTrackItemUi> {
    val topTrackId =
        if (selectedCategory == SearchCategory.ALL) {
            (results.topResult as? TopSearchResult.TrackResult)?.track?.id
        } else {
            null
        }
    return results.tracks
        .filter { track -> track.id != topTrackId }
        .map { track ->
            val primarySource = track.sources.firstOrNull()?.sourceId
            val badge = primarySource?.let { id -> sourceLabel(id, sourceNames[id]) }
            SearchTrackItemUi(
                track = track.toUi(),
                sourceBadge = badge,
                isPlaying = false,
            )
        }
        .toImmutableList()
}

internal fun mapDidYouMean(candidate: DidYouMeanCandidate?): SearchDidYouMeanUi? =
    when (candidate) {
        null -> {
            null
        }
        is DidYouMeanCandidate.TrackCandidate -> {
            val ui = candidate.track.toUi()
            SearchDidYouMeanUi(
                title = ui.title,
                subtitle = UiText.Dynamic(ui.subtitle),
                artworkUri = ui.artworkUri,
                glyphSeed = ui.glyphSeed,
                queryText = candidate.queryText,
            )
        }
        is DidYouMeanCandidate.ArtistCandidate -> {
            SearchDidYouMeanUi(
                title = candidate.artist.name,
                subtitle = UiText.Resource(I18nRes.string.search_type_artist),
                artworkUri = candidate.artist.artworkUri,
                glyphSeed = candidate.artist.name,
                queryText = candidate.queryText,
            )
        }
        is DidYouMeanCandidate.AlbumCandidate -> {
            val album = candidate.album
            val detail =
                listOfNotNull(
                        album.artistName.takeIf(String::isNotBlank),
                        album.releaseYear?.toString(),
                    )
                    .joinToString(" · ")
            SearchDidYouMeanUi(
                title = album.title,
                subtitle =
                    if (detail.isNotEmpty()) {
                        UiText.Dynamic(detail)
                    } else {
                        UiText.Resource(I18nRes.string.search_type_album)
                    },
                artworkUri = album.artworkUri,
                glyphSeed = album.title,
                queryText = candidate.queryText,
            )
        }
    }

internal fun mapStationSourceStatus(search: StationSearch): SearchSourceStatusUi? =
    if (search == StationSearch.NotSearched) {
        null
    } else {
        SearchSourceStatusUi(
            sourceId = RadioSourceId,
            label = UiText.Resource(I18nRes.string.search_source_live_radio),
            isCompleted = search != StationSearch.Searching,
            isOffline = search == StationSearch.Failed,
        )
    }

internal fun RadioStation.toSearchUi(): SearchStationUi =
    SearchStationUi(
        id = id,
        name = name,
        detail =
            listOfNotNull(frequencyLabel, cityName, genre)
                .filter(String::isNotBlank)
                .distinct()
                .joinToString(" · "),
        artworkUrl = artworkUrl,
    )
