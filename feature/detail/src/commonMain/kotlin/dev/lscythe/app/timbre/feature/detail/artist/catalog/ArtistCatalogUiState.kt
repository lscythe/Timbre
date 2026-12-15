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

package dev.lscythe.app.timbre.feature.detail.artist.catalog

import androidx.compose.runtime.Immutable
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.detail_sort_by_album
import dev.lscythe.app.timbre.core.i18n.detail_sort_newest
import dev.lscythe.app.timbre.core.i18n.detail_sort_oldest
import dev.lscythe.app.timbre.core.i18n.detail_sort_popular
import dev.lscythe.app.timbre.core.i18n.detail_sort_title_az
import dev.lscythe.app.timbre.core.model.AlbumId
import dev.lscythe.app.timbre.core.model.ArtistId
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.ui.model.TrackUi
import dev.lscythe.app.timbre.feature.detail.artist.DiscographyFilter
import dev.lscythe.app.timbre.feature.detail.common.ArtistReleaseUi
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import org.jetbrains.compose.resources.StringResource

enum class ArtistSongSortOrder {
    POPULAR,
    TITLE_AZ,
    NEWEST,
    BY_ALBUM,
}

fun ArtistSongSortOrder.labelRes(): StringResource =
    when (this) {
        ArtistSongSortOrder.POPULAR -> I18nRes.string.detail_sort_popular
        ArtistSongSortOrder.TITLE_AZ -> I18nRes.string.detail_sort_title_az
        ArtistSongSortOrder.NEWEST -> I18nRes.string.detail_sort_newest
        ArtistSongSortOrder.BY_ALBUM -> I18nRes.string.detail_sort_by_album
    }

enum class ArtistAlbumSortOrder {
    NEWEST,
    OLDEST,
    TITLE_AZ,
}

fun ArtistAlbumSortOrder.labelRes(): StringResource =
    when (this) {
        ArtistAlbumSortOrder.NEWEST -> I18nRes.string.detail_sort_newest
        ArtistAlbumSortOrder.OLDEST -> I18nRes.string.detail_sort_oldest
        ArtistAlbumSortOrder.TITLE_AZ -> I18nRes.string.detail_sort_title_az
    }

@Immutable
data class ArtistCatalogSongUi(
    val rank: Int,
    val track: TrackUi,
    val albumSubtitle: UiText,
    val albumGroupHeader: UiText?,
    val formattedPlayCount: String?,
    val isLocalTrack: Boolean,
)

@Immutable
data class ArtistCatalogUiState(
    val artistId: ArtistId = ArtistId(""),
    val artistName: String = "",
    val artworkUri: String? = null,
    val songsMetaLine: UiText = UiText.Dynamic(""),
    val albumsMetaLine: UiText = UiText.Dynamic(""),
    val totalSongCount: Int = 0,
    val likedSongCount: Int = 0,
    val totalReleaseCount: Int = 0,
    val albumReleaseCount: Int = 0,
    val singlesAndEpCount: Int = 0,
    val latestReleaseId: AlbumId? = null,
    val songSortOrder: ArtistSongSortOrder = ArtistSongSortOrder.POPULAR,
    val isLikedOnly: Boolean = false,
    val searchQuery: String = "",
    val discographyFilter: DiscographyFilter = DiscographyFilter.ALL,
    val albumSortOrder: ArtistAlbumSortOrder = ArtistAlbumSortOrder.NEWEST,
    val songs: ImmutableList<ArtistCatalogSongUi> = persistentListOf(),
    val releases: ImmutableList<ArtistReleaseUi> = persistentListOf(),
    val currentlyPlayingTrackId: TrackId? = null,
    val isAllLocal: Boolean = true,
    val isFound: Boolean = false,
    val isLoading: Boolean = true,
)

sealed interface ArtistCatalogEffect {
    data class ShowMessage(val message: UiText) : ArtistCatalogEffect
}

sealed interface ArtistCatalogAction {
    sealed interface Playback : ArtistCatalogAction

    sealed interface Filter : ArtistCatalogAction

    data object PlayAllSongs : Playback

    data object ShuffleAllSongs : Playback

    data class PlaySong(val trackId: TrackId) : Playback

    data class PlayRelease(val albumId: AlbumId) : Playback

    data class SelectSongSort(val sortOrder: ArtistSongSortOrder) : Filter

    data object ToggleLikedOnly : Filter

    data class UpdateSearchQuery(val query: String) : Filter

    data class SelectDiscographyFilter(val filter: DiscographyFilter) : Filter

    data class SelectAlbumSort(val sortOrder: ArtistAlbumSortOrder) : Filter

    data object DownloadAllSongs : Filter
}
