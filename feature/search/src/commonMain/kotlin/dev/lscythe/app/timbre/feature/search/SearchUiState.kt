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

import androidx.compose.runtime.Immutable
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.ui.model.AlbumUi
import dev.lscythe.app.timbre.core.ui.model.ArtistUi
import dev.lscythe.app.timbre.core.ui.model.PlaylistUi
import dev.lscythe.app.timbre.core.ui.model.TrackUi
import dev.lscythe.app.timbre.domain.library.search.SearchCategory
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

enum class SearchPhase {
    IDLE,
    SUGGESTING,
    LOADING,
    RESULTS,
    EMPTY_RESULTS,
}

@Immutable
data class SearchSourceStatusUi(
    val sourceId: SourceId,
    val label: UiText,
    val isCompleted: Boolean,
    val isOffline: Boolean,
)

@Immutable
data class SearchSmartChipUi(
    val prefix: String?,
    val value: String,
    val queryToApply: String,
)

@Immutable
sealed interface SearchSuggestionMatchUi {
    val key: String

    @Immutable
    data class Track(val track: TrackUi) : SearchSuggestionMatchUi {
        override val key: String = "track:${track.id.value}"
    }

    @Immutable
    data class Artist(val artist: ArtistUi) : SearchSuggestionMatchUi {
        override val key: String = "artist:${artist.id.value}"
    }

    @Immutable
    data class Album(val album: AlbumUi) : SearchSuggestionMatchUi {
        override val key: String = "album:${album.id.value}"
    }

    @Immutable
    data class Station(val station: SearchStationUi) : SearchSuggestionMatchUi {
        override val key: String = "station:${station.id}"
    }
}

@Immutable
data class SearchStationUi(
    val id: String,
    val name: String,
    val detail: String,
    val artworkUrl: String?,
    val isPlaying: Boolean = false,
)

@Immutable
sealed interface SearchTopResultUi {
    @Immutable data class Track(val track: TrackUi) : SearchTopResultUi

    @Immutable data class Artist(val artist: ArtistUi) : SearchTopResultUi

    @Immutable data class Album(val album: AlbumUi) : SearchTopResultUi

    @Immutable data class Playlist(val playlist: PlaylistUi) : SearchTopResultUi
}

@Immutable
data class SearchTrackItemUi(
    val track: TrackUi,
    val sourceBadge: UiText?,
    val isPlaying: Boolean,
)

@Immutable
data class SearchDidYouMeanUi(
    val title: String,
    val subtitle: UiText,
    val artworkUri: String?,
    val glyphSeed: String,
    val queryText: String,
)

@Immutable
data class SearchCategoryCountsUi(
    val all: Int = 0,
    val songs: Int = 0,
    val artists: Int = 0,
    val albumsAndPlaylists: Int = 0,
    val radio: Int = 0,
)

val DefaultSearchSmartChips: ImmutableList<SearchSmartChipUi> =
    persistentListOf(
        SearchSmartChipUi(prefix = "artist:", value = "marlowe", queryToApply = "artist:marlowe"),
        SearchSmartChipUi(prefix = "year:", value = "2024", queryToApply = "year:2024"),
        SearchSmartChipUi(prefix = null, value = "flac", queryToApply = "flac"),
        SearchSmartChipUi(prefix = null, value = "liked", queryToApply = "liked"),
        SearchSmartChipUi(prefix = "format:", value = "opus", queryToApply = "format:opus"),
    )

@Immutable
data class SearchUiState(
    val query: String = "",
    val submittedQuery: String = "",
    val phase: SearchPhase = SearchPhase.IDLE,
    val selectedCategory: SearchCategory = SearchCategory.ALL,
    val recentQueries: ImmutableList<String> = persistentListOf(),
    val smartChips: ImmutableList<SearchSmartChipUi> = DefaultSearchSmartChips,
    val suggestions: ImmutableList<String> = persistentListOf(),
    val instantMatches: ImmutableList<SearchSuggestionMatchUi> = persistentListOf(),
    val sourceStatuses: ImmutableList<SearchSourceStatusUi> = persistentListOf(),
    val offlineSources: ImmutableList<SearchSourceStatusUi> = persistentListOf(),
    val activeSourceCount: Int = 1,
    val hasActiveFilters: Boolean = false,
    val highlightTerms: ImmutableList<String> = persistentListOf(),
    val counts: SearchCategoryCountsUi = SearchCategoryCountsUi(),
    val topResult: SearchTopResultUi? = null,
    val tracks: ImmutableList<SearchTrackItemUi> = persistentListOf(),
    val artists: ImmutableList<ArtistUi> = persistentListOf(),
    val albums: ImmutableList<AlbumUi> = persistentListOf(),
    val playlists: ImmutableList<PlaylistUi> = persistentListOf(),
    val stations: ImmutableList<SearchStationUi> = persistentListOf(),
    val didYouMean: SearchDidYouMeanUi? = null,
)
