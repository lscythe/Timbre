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
import dev.lscythe.app.timbre.core.model.AlbumId
import dev.lscythe.app.timbre.core.model.ArtistId
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.ui.model.AlbumUi
import dev.lscythe.app.timbre.core.ui.model.ArtistUi
import dev.lscythe.app.timbre.core.ui.model.TrackUi
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

/** Immutable UI snapshot rendered by the Library destination. */
@Immutable
data class LibraryUiState(
    val selectedTab: LibraryTab = LibraryTab.TRACKS,
    val searchQuery: String = "",
    val activeFilter: LibraryFilter = LibraryFilter.None,
    val tracks: ImmutableList<TrackUi> = persistentListOf(),
    val albums: ImmutableList<AlbumUi> = persistentListOf(),
    val artists: ImmutableList<ArtistUi> = persistentListOf(),
    val currentlyPlayingTrackId: TrackId? = null,
    val isPlaybackActive: Boolean = false,
    val localMusicFolders: ImmutableList<String> = persistentListOf(),
    val isScanning: Boolean = false,
    val isPermissionRequired: Boolean = false,
    val scanError: String? = null,
)

/** Top-level catalog tabs shown in the Library screen. */
enum class LibraryTab(val label: String) {
    TRACKS("Tracks"),
    ALBUMS("Albums"),
    ARTISTS("Artists");

    companion object {
        fun fromName(name: String): LibraryTab =
            entries.firstOrNull { tab -> tab.name == name } ?: TRACKS
    }
}

/** Active drill-down filter narrowing the displayed track list. */
@Immutable
sealed interface LibraryFilter {
    data object None : LibraryFilter

    data object LikedSongs : LibraryFilter

    data class ByAlbum(val albumId: AlbumId, val title: String) : LibraryFilter

    data class ByArtist(val artistId: ArtistId, val name: String) : LibraryFilter
}

/** One-shot UI side effects emitted by [LibraryViewModel]. */
sealed interface LibraryEffect {
    data object RequestAudioPermission : LibraryEffect

    data class ShowMessage(val message: String) : LibraryEffect
}

/**
 * Platform-specific triggers for requesting audio storage permission and picking local music
 * folders where supported.
 */
@Immutable
data class PlatformScanActions(
    val requestAudioPermission: () -> Unit,
    val pickFolder: (() -> Unit)?,
)
