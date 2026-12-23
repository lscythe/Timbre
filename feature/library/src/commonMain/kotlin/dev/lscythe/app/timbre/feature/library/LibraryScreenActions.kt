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

package dev.lscythe.app.timbre.feature.library

import androidx.compose.runtime.Immutable
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.ui.model.AlbumUi
import dev.lscythe.app.timbre.core.ui.model.ArtistUi
import dev.lscythe.app.timbre.core.ui.model.PlaylistUi
import dev.lscythe.app.timbre.core.ui.model.TrackUi
import dev.lscythe.app.timbre.domain.library.collection.CollectionSort

@Immutable
data class LibraryScreenActions(
    val onSearchQueryChange: (String) -> Unit,
    val onOpenHistory: () -> Unit,
    val onChipSelected: (LibraryChip) -> Unit,
    val onChipCleared: () -> Unit,
    val onSubChipSelected: (LibrarySubChip) -> Unit,
    val onSortSelected: (CollectionSort) -> Unit,
    val onLayoutSelected: (LibraryLayout) -> Unit,
    val onSourceSelected: (SourceId?) -> Unit,
    val onTrackClick: (TrackId) -> Unit,
    val onTrackMoreClick: (TrackUi) -> Unit,
    val onLikedSongsClick: () -> Unit,
    val onPlaylistClick: (PlaylistUi) -> Unit,
    val onAlbumClick: (AlbumUi) -> Unit,
    val onArtistClick: (ArtistUi) -> Unit,
    val onShuffleAll: () -> Unit,
    val onNewPlaylist: () -> Unit,
    val onTasteMatch: () -> Unit,
    val onMix: () -> Unit,
    val onAddSource: () -> Unit,
    val onScanDevice: () -> Unit,
    val onRefresh: () -> Unit = {},
)
