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

package dev.lscythe.app.timbre.feature.detail.playlist

import androidx.compose.runtime.Immutable
import dev.lscythe.app.timbre.core.model.PlaylistId
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.ui.model.TrackUi
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentSetOf

enum class PlaylistSortOrder(val label: String) {
    CUSTOM_ORDER("CUSTOM ORDER"),
    TITLE_AZ("A-Z"),
    ARTIST("ARTIST"),
    DURATION("DURATION");

    fun next(): PlaylistSortOrder {
        val all = entries
        return all[(ordinal + 1) % all.size]
    }
}

@Immutable
data class PlaylistTrackRowUi(
    val displayNumber: Int,
    val track: TrackUi,
    val subtitle: String,
)

@Immutable
data class PlaylistDetailUiState(
    val playlistId: PlaylistId = PlaylistId(""),
    val name: String = "",
    val description: String? = null,
    val artworkUri: String? = null,
    val primaryGenre: String? = null,
    val subgenre: String? = null,
    val eyebrowLabel: String = "PLAYLIST · BY YOU",
    val heroMetaLine: String = "",
    val collapsedSubtitle: String = "",
    val availableSubgenres: ImmutableList<String> = persistentListOf(),
    val selectedSubgenre: String? = null,
    val sortOrder: PlaylistSortOrder = PlaylistSortOrder.CUSTOM_ORDER,
    val searchQuery: String = "",
    val currentlyPlayingTrackId: TrackId? = null,
    val tracks: ImmutableList<PlaylistTrackRowUi> = persistentListOf(),
    val totalTrackCount: Int = 0,
    val libraryTracks: ImmutableList<TrackUi> = persistentListOf(),
    val playlistTrackIds: ImmutableSet<TrackId> = persistentSetOf(),
    val isLocalOnly: Boolean = false,
    val isFound: Boolean = false,
    val isLoading: Boolean = true,
)

sealed interface PlaylistDetailEffect {
    data class ShowMessage(val message: String) : PlaylistDetailEffect

    data object PlaylistDeleted : PlaylistDetailEffect
}

sealed interface PlaylistDetailAction {
    sealed interface Playback : PlaylistDetailAction

    sealed interface Catalog : PlaylistDetailAction

    sealed interface Mutation : Catalog

    data object PlayAll : Playback

    data object ShuffleAll : Playback

    data object StartMix : Playback

    data object PlayNext : Playback

    data object AddToQueue : Playback

    data class PlayTrack(val trackId: TrackId) : Playback

    data class SelectSubgenre(val subgenre: String?) : Catalog

    data object CycleSortOrder : Catalog

    data class SelectSortOrder(val sortOrder: PlaylistSortOrder) : Catalog

    data class UpdateSearchQuery(val query: String) : Catalog

    data class AddTracks(val trackIds: List<TrackId>) : Mutation

    data class RemoveTrack(val trackId: TrackId) : Mutation

    data class MoveTrack(val fromIndex: Int, val toIndex: Int) : Mutation

    data class EditPlaylist(
        val name: String,
        val description: String? = null,
        val artworkUri: String? = null,
        val primaryGenre: String? = null,
        val subgenre: String? = null,
    ) : Mutation

    data object DownloadPlaylist : Catalog

    data object SharePlaylist : Catalog

    data object DeletePlaylist : Mutation
}
