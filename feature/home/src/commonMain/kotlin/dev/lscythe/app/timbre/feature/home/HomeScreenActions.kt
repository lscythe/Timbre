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

package dev.lscythe.app.timbre.feature.home

import androidx.compose.runtime.Immutable
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.ui.model.AlbumUi
import dev.lscythe.app.timbre.core.ui.model.ArtistUi
import dev.lscythe.app.timbre.core.ui.model.PlaylistUi
import dev.lscythe.app.timbre.core.ui.model.TrackUi
import dev.lscythe.app.timbre.domain.library.curation.HomeAlbumFilter

/** Callback bundle passed to the stateless Home screen composable. */
@Immutable
data class HomeScreenActions(
    val onSearchClick: () -> Unit = {},
    val onLikedSongsClick: () -> Unit = {},
    val onPlaylistClick: (PlaylistUi) -> Unit = {},
    val onAlbumClick: (AlbumUi) -> Unit = {},
    val onPlayAlbum: (AlbumUi) -> Unit = {},
    val onArtistClick: (ArtistUi) -> Unit = {},
    val onPlayQuickPick: (TrackId) -> Unit = {},
    val onPlayAllQuickPicks: () -> Unit = {},
    val onTrackMoreClick: (TrackUi) -> Unit = {},
    val onDailyMixClick: (DailyMixCardUi) -> Unit = {},
    val onPlayDailyMix: (String) -> Unit = {},
    val onPlaySuggestedMood: () -> Unit = {},
    val onCycleMood: () -> Unit = {},
    val onOpenRadioMap: () -> Unit = {},
    val onPlayRadioStation: (String) -> Unit = {},
    val onRetryLiveRadio: () -> Unit = {},
    val onSeeAllArtistsClick: () -> Unit = {},
    val onSeeAllAlbumsClick: () -> Unit = {},
    val onSelectAlbumFilter: (HomeAlbumFilter) -> Unit = {},
    val onOpenLibraryClick: () -> Unit = {},
    val onOpenSettingsClick: () -> Unit = {},
)
