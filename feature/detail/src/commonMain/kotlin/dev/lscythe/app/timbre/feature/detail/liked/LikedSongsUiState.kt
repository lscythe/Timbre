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

package dev.lscythe.app.timbre.feature.detail.liked

import androidx.compose.runtime.Immutable
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.ui.model.TrackUi
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

enum class LikedSongSortOrder(val label: String) {
    RECENTLY_ADDED("RECENT"),
    TITLE_AZ("A–Z"),
    ARTIST("ARTIST"),
    ALBUM("ALBUM"),
}

@Immutable
data class LikedSongRowUi(
    val rank: Int,
    val track: TrackUi,
    val subtitle: String,
    val groupHeader: String?,
    val formattedPlayCount: String?,
    val isLocalTrack: Boolean,
)

@Immutable
data class LikedSongsUiState(
    val metaLine: String = "",
    val totalSongCount: Int = 0,
    val sortOrder: LikedSongSortOrder = LikedSongSortOrder.RECENTLY_ADDED,
    val searchQuery: String = "",
    val songs: ImmutableList<LikedSongRowUi> = persistentListOf(),
    val currentlyPlayingTrackId: TrackId? = null,
    val isAllLocal: Boolean = true,
    val isLoading: Boolean = true,
)

sealed interface LikedSongsEffect {
    data class ShowMessage(val message: String) : LikedSongsEffect
}

sealed interface LikedSongsAction {
    data object PlayAll : LikedSongsAction

    data object ShuffleAll : LikedSongsAction

    data object DownloadAll : LikedSongsAction

    data class PlaySong(val trackId: TrackId) : LikedSongsAction

    data class SelectSort(val sortOrder: LikedSongSortOrder) : LikedSongsAction

    data class UpdateSearchQuery(val query: String) : LikedSongsAction
}
