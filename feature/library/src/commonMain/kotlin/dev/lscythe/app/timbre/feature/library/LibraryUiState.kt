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
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.library_playlist_made_by_all
import dev.lscythe.app.timbre.core.i18n.library_playlist_made_by_saved
import dev.lscythe.app.timbre.core.i18n.library_playlist_made_by_you
import dev.lscythe.app.timbre.core.i18n.library_sort_added
import dev.lscythe.app.timbre.core.i18n.library_sort_artist
import dev.lscythe.app.timbre.core.i18n.library_sort_by_genre
import dev.lscythe.app.timbre.core.i18n.library_sort_most_played
import dev.lscythe.app.timbre.core.i18n.library_sort_most_songs
import dev.lscythe.app.timbre.core.i18n.library_sort_title_az
import dev.lscythe.app.timbre.core.i18n.library_sort_year
import dev.lscythe.app.timbre.core.i18n.library_source_all
import dev.lscythe.app.timbre.core.i18n.library_source_phone
import dev.lscythe.app.timbre.core.i18n.library_tab_albums
import dev.lscythe.app.timbre.core.i18n.library_tab_all
import dev.lscythe.app.timbre.core.i18n.library_tab_artists
import dev.lscythe.app.timbre.core.i18n.library_tab_playlists
import dev.lscythe.app.timbre.core.i18n.library_tab_songs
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
import org.jetbrains.compose.resources.StringResource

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

enum class LibraryTab {
    ALL,
    PLAYLISTS,
    TRACKS,
    ARTISTS,
    ALBUMS;

    companion object {
        fun fromName(name: String): LibraryTab =
            entries.firstOrNull { tab -> tab.name == name } ?: ALL
    }
}

fun LibraryTab.labelRes(): StringResource =
    when (this) {
        LibraryTab.ALL -> I18nRes.string.library_tab_all
        LibraryTab.PLAYLISTS -> I18nRes.string.library_tab_playlists
        LibraryTab.TRACKS -> I18nRes.string.library_tab_songs
        LibraryTab.ARTISTS -> I18nRes.string.library_tab_artists
        LibraryTab.ALBUMS -> I18nRes.string.library_tab_albums
    }

enum class SongSortOrder {
    ADDED,
    TITLE,
    ARTIST,
}

fun SongSortOrder.labelRes(): StringResource =
    when (this) {
        SongSortOrder.ADDED -> I18nRes.string.library_sort_added
        SongSortOrder.TITLE -> I18nRes.string.library_sort_title_az
        SongSortOrder.ARTIST -> I18nRes.string.library_sort_artist
    }

enum class ArtistSortOrder {
    MOST_PLAYED,
    NAME,
    ADDED,
}

fun ArtistSortOrder.labelRes(): StringResource =
    when (this) {
        ArtistSortOrder.MOST_PLAYED -> I18nRes.string.library_sort_most_played
        ArtistSortOrder.NAME -> I18nRes.string.library_sort_title_az
        ArtistSortOrder.ADDED -> I18nRes.string.library_sort_added
    }

enum class AlbumSortOrder {
    ADDED,
    TITLE,
    YEAR,
}

fun AlbumSortOrder.labelRes(): StringResource =
    when (this) {
        AlbumSortOrder.ADDED -> I18nRes.string.library_sort_added
        AlbumSortOrder.TITLE -> I18nRes.string.library_sort_title_az
        AlbumSortOrder.YEAR -> I18nRes.string.library_sort_year
    }

enum class PlaylistSortOrder {
    BY_GENRE,
    TITLE,
    MOST_SONGS,
}

fun PlaylistSortOrder.labelRes(): StringResource =
    when (this) {
        PlaylistSortOrder.BY_GENRE -> I18nRes.string.library_sort_by_genre
        PlaylistSortOrder.TITLE -> I18nRes.string.library_sort_title_az
        PlaylistSortOrder.MOST_SONGS -> I18nRes.string.library_sort_most_songs
    }

enum class PlaylistMadeByFilter {
    ALL,
    BY_YOU,
    SAVED,
}

fun PlaylistMadeByFilter.labelRes(): StringResource =
    when (this) {
        PlaylistMadeByFilter.ALL -> I18nRes.string.library_playlist_made_by_all
        PlaylistMadeByFilter.BY_YOU -> I18nRes.string.library_playlist_made_by_you
        PlaylistMadeByFilter.SAVED -> I18nRes.string.library_playlist_made_by_saved
    }

enum class LibrarySourceFilter {
    ALL,
    JELLYFIN,
    NAVIDROME,
    PHONE,
}

fun LibrarySourceFilter.label(): UiText =
    when (this) {
        LibrarySourceFilter.ALL -> UiText.Resource(I18nRes.string.library_source_all)
        LibrarySourceFilter.JELLYFIN -> UiText.Dynamic("JELLYFIN")
        LibrarySourceFilter.NAVIDROME -> UiText.Dynamic("NAVIDROME")
        LibrarySourceFilter.PHONE -> UiText.Resource(I18nRes.string.library_source_phone)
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

    data class ShowMessage(val message: UiText) : LibraryEffect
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
