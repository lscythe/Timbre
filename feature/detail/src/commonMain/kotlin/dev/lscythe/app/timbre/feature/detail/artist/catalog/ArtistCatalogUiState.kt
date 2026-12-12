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
import dev.lscythe.app.timbre.core.model.AlbumId
import dev.lscythe.app.timbre.core.model.ArtistId
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.ui.model.TrackUi
import dev.lscythe.app.timbre.feature.detail.artist.DiscographyFilter
import dev.lscythe.app.timbre.feature.detail.common.ArtistReleaseUi
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

enum class ArtistSongSortOrder(val label: String) {
    POPULAR("POPULAR"),
    TITLE_AZ("A–Z"),
    NEWEST("NEWEST"),
    BY_ALBUM("BY ALBUM"),
}

enum class ArtistAlbumSortOrder(val label: String) {
    NEWEST("NEWEST"),
    OLDEST("OLDEST"),
    TITLE_AZ("A–Z"),
}

@Immutable
data class ArtistCatalogSongUi(
    val rank: Int,
    val track: TrackUi,
    val albumSubtitle: String,
    val albumGroupHeader: String?,
    val formattedPlayCount: String?,
    val isLocalTrack: Boolean,
)

@Immutable
data class ArtistCatalogUiState(
    val artistId: ArtistId = ArtistId(""),
    val artistName: String = "",
    val artworkUri: String? = null,
    val songsMetaLine: String = "",
    val albumsMetaLine: String = "",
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
    data class ShowMessage(val message: String) : ArtistCatalogEffect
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
