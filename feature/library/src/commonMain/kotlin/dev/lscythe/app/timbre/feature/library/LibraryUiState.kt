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
import dev.lscythe.app.timbre.core.model.PlaylistId
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.ui.model.AlbumUi
import dev.lscythe.app.timbre.core.ui.model.ArtistUi
import dev.lscythe.app.timbre.core.ui.model.PlaylistGenreGroupUi
import dev.lscythe.app.timbre.core.ui.model.PlaylistUi
import dev.lscythe.app.timbre.core.ui.model.TrackUi
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentSetOf

/** Immutable UI snapshot rendered by the Library destination. */
@Immutable
data class LibraryUiState(
    val selectedTab: LibraryTab = LibraryTab.ALL,
    val searchQuery: String = "",
    val activeFilter: LibraryFilter = LibraryFilter.None,
    val tracks: ImmutableList<TrackUi> = persistentListOf(),
    val recentTracks: ImmutableList<TrackUi> = persistentListOf(),
    val totalTrackCount: Int = 0,
    val likedTrackCount: Int = 0,
    val albums: ImmutableList<AlbumUi> = persistentListOf(),
    val artists: ImmutableList<ArtistUi> = persistentListOf(),
    val playlistGroups: ImmutableList<PlaylistGenreGroupUi> = persistentListOf(),
    val flatPlaylists: ImmutableList<PlaylistUi> = persistentListOf(),
    val totalPlaylistCount: Int = 0,
    val expandedGenreKeys: ImmutableSet<String> = persistentSetOf(),
    val songSortOrder: SongSortOrder = SongSortOrder.ADDED,
    val songSourceFilter: LibrarySourceFilter = LibrarySourceFilter.ALL,
    val isSongsDownloadedOnly: Boolean = false,
    val artistSortOrder: ArtistSortOrder = ArtistSortOrder.MOST_PLAYED,
    val artistSourceFilter: LibrarySourceFilter = LibrarySourceFilter.ALL,
    val albumSortOrder: AlbumSortOrder = AlbumSortOrder.ADDED,
    val albumSourceFilter: LibrarySourceFilter = LibrarySourceFilter.ALL,
    val isAlbumsDownloadedOnly: Boolean = false,
    val playlistSortOrder: PlaylistSortOrder = PlaylistSortOrder.BY_GENRE,
    val playlistMadeByFilter: PlaylistMadeByFilter = PlaylistMadeByFilter.ALL,
    val currentlyPlayingTrackId: TrackId? = null,
    val isPlaybackActive: Boolean = false,
    val localMusicFolders: ImmutableList<String> = persistentListOf(),
    val isScanning: Boolean = false,
    val isPermissionRequired: Boolean = false,
    val scanError: String? = null,
)

enum class LibraryTab(val label: String) {
    ALL("ALL"),
    PLAYLISTS("PLAYLISTS"),
    TRACKS("SONGS"),
    ARTISTS("ARTISTS"),
    ALBUMS("ALBUMS");

    companion object {
        fun fromName(name: String): LibraryTab =
            entries.firstOrNull { tab -> tab.name == name } ?: ALL
    }
}

enum class SongSortOrder(val label: String) {
    ADDED("ADDED"),
    TITLE("A–Z"),
    ARTIST("ARTIST"),
}

enum class ArtistSortOrder(val label: String) {
    MOST_PLAYED("MOST PLAYED"),
    NAME("A–Z"),
    ADDED("ADDED"),
}

enum class AlbumSortOrder(val label: String) {
    ADDED("ADDED"),
    TITLE("A–Z"),
    YEAR("YEAR"),
}

enum class PlaylistSortOrder(val label: String) {
    BY_GENRE("BY GENRE"),
    TITLE("A–Z"),
    MOST_SONGS("MOST SONGS"),
}

enum class PlaylistMadeByFilter(val label: String) {
    ALL("ALL"),
    BY_YOU("BY YOU"),
    SAVED("SAVED"),
}

enum class LibrarySourceFilter(val label: String) {
    ALL("ALL"),
    JELLYFIN("JELLYFIN"),
    NAVIDROME("NAVIDROME"),
    PHONE("PHONE"),
}

/** Active drill-down filter narrowing the displayed track list. */
@Immutable
sealed interface LibraryFilter {
    data object None : LibraryFilter

    data object LikedSongs : LibraryFilter

    data class ByAlbum(val albumId: AlbumId, val title: String) : LibraryFilter

    data class ByArtist(val artistId: ArtistId, val name: String) : LibraryFilter

    data class ByPlaylist(val playlistId: PlaylistId, val name: String) : LibraryFilter
}

/** One-shot UI side effects emitted by [LibraryViewModel]. */
sealed interface LibraryEffect {
    data object RequestAudioPermission : LibraryEffect

    data class ShowMessage(val message: String) : LibraryEffect
}

@Immutable
data class LibraryFilterConfig(
    val songSortOrder: SongSortOrder = SongSortOrder.ADDED,
    val songSourceFilter: LibrarySourceFilter = LibrarySourceFilter.ALL,
    val isSongsDownloadedOnly: Boolean = false,
    val artistSortOrder: ArtistSortOrder = ArtistSortOrder.MOST_PLAYED,
    val artistSourceFilter: LibrarySourceFilter = LibrarySourceFilter.ALL,
    val albumSortOrder: AlbumSortOrder = AlbumSortOrder.ADDED,
    val albumSourceFilter: LibrarySourceFilter = LibrarySourceFilter.ALL,
    val isAlbumsDownloadedOnly: Boolean = false,
    val playlistSortOrder: PlaylistSortOrder = PlaylistSortOrder.BY_GENRE,
    val playlistMadeByFilter: PlaylistMadeByFilter = PlaylistMadeByFilter.ALL,
)

sealed interface LibraryCatalogAction {
    data class UpdateFilterConfig(val transform: (LibraryFilterConfig) -> LibraryFilterConfig) :
        LibraryCatalogAction

    data class ResetFiltersForTab(val tab: LibraryTab) : LibraryCatalogAction

    data class ToggleGenreExpanded(val genreKey: String) : LibraryCatalogAction

    data class CreatePlaylist(
        val name: String,
        val description: String? = null,
        val artworkUri: String? = null,
        val primaryGenre: String? = null,
        val subgenre: String? = null,
    ) : LibraryCatalogAction

    data class ClickRecentTrack(val trackId: TrackId) : LibraryCatalogAction

    data object ClickLikedSongs : LibraryCatalogAction

    data class ClickPlaylist(val playlist: PlaylistUi) : LibraryCatalogAction

    data class PlayAlbum(val album: AlbumUi) : LibraryCatalogAction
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
