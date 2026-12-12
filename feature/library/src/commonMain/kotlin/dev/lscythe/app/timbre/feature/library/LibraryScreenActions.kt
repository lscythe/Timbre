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
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.ui.model.AlbumUi
import dev.lscythe.app.timbre.core.ui.model.ArtistUi
import dev.lscythe.app.timbre.core.ui.model.PlaylistUi
import dev.lscythe.app.timbre.core.ui.model.TrackUi

@Immutable
data class LibraryScreenActions(
    val onSelectTab: (LibraryTab) -> Unit,
    val onSearchQueryChange: (String) -> Unit,
    val onRequestScan: () -> Unit,
    val onRequestPermission: () -> Unit,
    val onPickFolder: (() -> Unit)?,
    val onRemoveFolder: (String) -> Unit,
    val onTrackClick: (TrackId) -> Unit,
    val onTrackMoreClick: (TrackUi) -> Unit = {},
    val onRecentTrackClick: (TrackId) -> Unit,
    val onLikedSongsClick: () -> Unit,
    val onOpenAllSongs: () -> Unit = {},
    val onOpenAllAlbums: () -> Unit = {},
    val onOpenAllArtists: () -> Unit = {},
    val onAlbumClick: (AlbumUi) -> Unit,
    val onPlayAlbum: (AlbumUi) -> Unit = {},
    val onArtistClick: (ArtistUi) -> Unit,
    val onPlaylistClick: (PlaylistUi) -> Unit,
    val onToggleGenreExpanded: (String) -> Unit,
    val onClearFilter: () -> Unit,
    val onOpenFilterSheet: () -> Unit,
    val onOpenCreatePlaylist: () -> Unit,
)
