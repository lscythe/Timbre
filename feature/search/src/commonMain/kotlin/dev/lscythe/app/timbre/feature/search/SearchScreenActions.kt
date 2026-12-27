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
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.ui.model.AlbumUi
import dev.lscythe.app.timbre.core.ui.model.ArtistUi
import dev.lscythe.app.timbre.core.ui.model.PlaylistUi
import dev.lscythe.app.timbre.core.ui.model.TrackUi
import dev.lscythe.app.timbre.domain.library.search.SearchCategory
import dev.lscythe.app.timbre.domain.library.search.SearchMood

@Immutable
data class SearchScreenActions(
    val onBackClick: () -> Unit = {},
    val onQueryChange: (String) -> Unit = {},
    val onClearQuery: () -> Unit = {},
    val onSubmitSearch: (String) -> Unit = {},
    val onVoiceClick: () -> Unit = {},
    val onRecentQueryClick: (String) -> Unit = {},
    val onRemoveRecentQuery: (String) -> Unit = {},
    val onClearRecentQueries: () -> Unit = {},
    val onSmartChipClick: (String) -> Unit = {},
    val onBrowseMoodClick: (SearchMood) -> Unit = {},
    val onGenreMapClick: () -> Unit = {},
    val onRadioByCityClick: () -> Unit = {},
    val onSuggestionChipClick: (String) -> Unit = {},
    val onInstantMatchClick: (SearchSuggestionMatchUi) -> Unit = {},
    val onSelectCategory: (SearchCategory) -> Unit = {},
    val onRetryOfflineSource: (SourceId) -> Unit = {},
    val onTopResultClick: (SearchTopResultUi) -> Unit = {},
    val onTopResultPlayClick: () -> Unit = {},
    val onTrackClick: (TrackUi) -> Unit = {},
    val onTrackMoreClick: (TrackUi) -> Unit = {},
    val onArtistClick: (ArtistUi) -> Unit = {},
    val onAlbumClick: (AlbumUi) -> Unit = {},
    val onPlaylistClick: (PlaylistUi) -> Unit = {},
    val onStationClick: (SearchStationUi) -> Unit = {},
    val onDidYouMeanClick: (String) -> Unit = {},
    val onSearchInvidiousClick: () -> Unit = {},
    val onSearchRadioClick: () -> Unit = {},
    val onRescanMusicClick: () -> Unit = {},
)
