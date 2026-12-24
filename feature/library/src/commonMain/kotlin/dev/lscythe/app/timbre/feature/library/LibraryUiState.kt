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
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.model.AlbumId
import dev.lscythe.app.timbre.core.model.ArtistId
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.ui.model.AlbumUi
import dev.lscythe.app.timbre.core.ui.model.ArtistUi
import dev.lscythe.app.timbre.core.ui.model.PlaylistUi
import dev.lscythe.app.timbre.core.ui.model.TrackUi
import dev.lscythe.app.timbre.domain.library.collection.CollectionSort
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

enum class LibraryChip {
    DOWNLOADS,
    PLAYLISTS,
    PODCASTS,
    SONGS,
    ALBUMS,
    ARTISTS,
    DEVICE_FILES,
}

enum class LibrarySubChip {
    PLAYLISTS,
    SONGS,
    ALBUMS,
    ARTISTS,
}

enum class LibraryLayout {
    LIST,
    GRID,
}

enum class LibraryFabKind {
    NONE,
    NEW,
    SHUFFLE_ALL,
}

enum class LibraryEmptyState {
    NOTHING_SAVED,
    NO_MATCHES,
    PODCASTS,
    NO_DOWNLOADS,
    NO_DEVICE_FILES,
    NO_DEVICE_PLAYLISTS,
    NOTHING_FROM_SOURCE,
}

@Immutable data class LibrarySourceUi(val id: SourceId, val label: UiText)

@Immutable
sealed interface LibraryItemUi {
    val key: String
    val sourceBadges: ImmutableList<UiText>

    data class LikedSongs(
        val trackCount: Int,
        override val sourceBadges: ImmutableList<UiText> = persistentListOf(),
    ) : LibraryItemUi {
        override val key: String = "liked"
    }

    data class Playlist(
        val playlist: PlaylistUi,
        override val sourceBadges: ImmutableList<UiText> = persistentListOf(),
    ) : LibraryItemUi {
        override val key: String = "playlist:${playlist.id.value}"
    }

    data class Album(
        val album: AlbumUi,
        override val sourceBadges: ImmutableList<UiText> = persistentListOf(),
    ) : LibraryItemUi {
        override val key: String = "album:${album.id.value}"
    }

    data class Artist(
        val artist: ArtistUi,
        override val sourceBadges: ImmutableList<UiText> = persistentListOf(),
    ) : LibraryItemUi {
        override val key: String = "artist:${artist.id.value}"
    }

    data class Track(
        val track: TrackUi,
        override val sourceBadges: ImmutableList<UiText> = persistentListOf(),
    ) : LibraryItemUi {
        override val key: String = "track:${track.id.value}"
    }
}

@Immutable
data class LibraryUiState(
    val chip: LibraryChip? = null,
    val subChip: LibrarySubChip? = null,
    val subChips: ImmutableList<LibrarySubChip> = persistentListOf(),
    val searchQuery: String = "",
    val sort: CollectionSort = CollectionSort.RECENT_ACTIVITY,
    val sortOptions: ImmutableList<CollectionSort> = persistentListOf(),
    val sources: ImmutableList<LibrarySourceUi> = persistentListOf(),
    val selectedSource: LibrarySourceUi? = null,
    val layout: LibraryLayout = LibraryLayout.LIST,
    val items: ImmutableList<LibraryItemUi> = persistentListOf(),
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val emptyState: LibraryEmptyState? = null,
    val fab: LibraryFabKind = LibraryFabKind.NEW,
    val hasTracksInAnySource: Boolean = true,
    val currentlyPlayingTrackId: TrackId? = null,
    val isPlaybackActive: Boolean = false,
) {
    val hasSortRow: Boolean
        get() = chip != LibraryChip.PODCASTS
}

sealed interface LibraryEffect {
    data class ShowMessage(val message: UiText) : LibraryEffect

    data class OpenAlbum(val albumId: AlbumId) : LibraryEffect

    data class OpenArtist(val artistId: ArtistId) : LibraryEffect
}
