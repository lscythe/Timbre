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

package dev.lscythe.app.timbre.feature.detail.library

import androidx.compose.runtime.Immutable
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.detail_sort_album
import dev.lscythe.app.timbre.core.i18n.detail_sort_artist
import dev.lscythe.app.timbre.core.i18n.detail_sort_most_played
import dev.lscythe.app.timbre.core.i18n.detail_sort_recent
import dev.lscythe.app.timbre.core.i18n.detail_sort_title_az
import dev.lscythe.app.timbre.core.i18n.detail_sort_year
import dev.lscythe.app.timbre.core.model.AlbumId
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.ui.model.ArtistUi
import dev.lscythe.app.timbre.core.ui.model.TrackUi
import dev.lscythe.app.timbre.feature.detail.artist.DiscographyFilter
import dev.lscythe.app.timbre.feature.detail.common.ArtistReleaseUi
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import org.jetbrains.compose.resources.StringResource

enum class LibraryCatalogSongSort {
    RECENT,
    TITLE_AZ,
    ARTIST,
    ALBUM,
}

fun LibraryCatalogSongSort.labelRes(): StringResource =
    when (this) {
        LibraryCatalogSongSort.RECENT -> I18nRes.string.detail_sort_recent
        LibraryCatalogSongSort.TITLE_AZ -> I18nRes.string.detail_sort_title_az
        LibraryCatalogSongSort.ARTIST -> I18nRes.string.detail_sort_artist
        LibraryCatalogSongSort.ALBUM -> I18nRes.string.detail_sort_album
    }

enum class LibraryCatalogAlbumSort {
    RECENT,
    TITLE_AZ,
    YEAR,
}

fun LibraryCatalogAlbumSort.labelRes(): StringResource =
    when (this) {
        LibraryCatalogAlbumSort.RECENT -> I18nRes.string.detail_sort_recent
        LibraryCatalogAlbumSort.TITLE_AZ -> I18nRes.string.detail_sort_title_az
        LibraryCatalogAlbumSort.YEAR -> I18nRes.string.detail_sort_year
    }

enum class LibraryCatalogArtistSort {
    MOST_PLAYED,
    NAME_AZ,
    RECENT,
}

fun LibraryCatalogArtistSort.labelRes(): StringResource =
    when (this) {
        LibraryCatalogArtistSort.MOST_PLAYED -> I18nRes.string.detail_sort_most_played
        LibraryCatalogArtistSort.NAME_AZ -> I18nRes.string.detail_sort_title_az
        LibraryCatalogArtistSort.RECENT -> I18nRes.string.detail_sort_recent
    }

@Immutable
data class LibraryCatalogSongUi(
    val rank: Int,
    val track: TrackUi,
    val subtitle: String,
    val groupHeader: UiText?,
    val formattedPlayCount: String?,
)

@Immutable
data class LibraryCatalogUiState(
    val songsMetaLine: UiText = UiText.Dynamic(""),
    val albumsMetaLine: UiText = UiText.Dynamic(""),
    val artistsMetaLine: UiText = UiText.Dynamic(""),
    val totalSongCount: Int = 0,
    val likedSongCount: Int = 0,
    val totalReleaseCount: Int = 0,
    val albumReleaseCount: Int = 0,
    val singlesAndEpCount: Int = 0,
    val totalArtistCount: Int = 0,
    val songSort: LibraryCatalogSongSort = LibraryCatalogSongSort.RECENT,
    val isLikedOnly: Boolean = false,
    val songSearchQuery: String = "",
    val albumFilter: DiscographyFilter = DiscographyFilter.ALL,
    val albumSort: LibraryCatalogAlbumSort = LibraryCatalogAlbumSort.RECENT,
    val albumSearchQuery: String = "",
    val artistSort: LibraryCatalogArtistSort = LibraryCatalogArtistSort.MOST_PLAYED,
    val artistSearchQuery: String = "",
    val songs: ImmutableList<LibraryCatalogSongUi> = persistentListOf(),
    val releases: ImmutableList<ArtistReleaseUi> = persistentListOf(),
    val artists: ImmutableList<ArtistUi> = persistentListOf(),
    val currentlyPlayingTrackId: TrackId? = null,
    val isAllLocal: Boolean = true,
    val isLoading: Boolean = true,
)

sealed interface LibraryCatalogEffect {
    data class ShowMessage(val message: UiText) : LibraryCatalogEffect
}

sealed interface LibraryCatalogAction {
    sealed interface Songs : LibraryCatalogAction

    sealed interface Collections : LibraryCatalogAction

    data object PlayAllSongs : Songs

    data object ShuffleAllSongs : Songs

    data object DownloadAllSongs : Songs

    data class PlaySong(val trackId: TrackId) : Songs

    data class SelectSongSort(val sort: LibraryCatalogSongSort) : Songs

    data object ToggleLikedOnly : Songs

    data class UpdateSongSearch(val query: String) : Songs

    data class SelectAlbumFilter(val filter: DiscographyFilter) : Collections

    data class SelectAlbumSort(val sort: LibraryCatalogAlbumSort) : Collections

    data class UpdateAlbumSearch(val query: String) : Collections

    data class PlayAlbum(val albumId: AlbumId) : Collections

    data class SelectArtistSort(val sort: LibraryCatalogArtistSort) : Collections

    data class UpdateArtistSearch(val query: String) : Collections
}
