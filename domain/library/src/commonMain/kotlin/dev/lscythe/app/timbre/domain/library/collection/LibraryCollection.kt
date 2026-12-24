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

package dev.lscythe.app.timbre.domain.library.collection

import dev.lscythe.app.timbre.core.model.Album
import dev.lscythe.app.timbre.core.model.Artist
import dev.lscythe.app.timbre.core.model.Playlist
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.model.Track
import kotlinx.coroutines.flow.Flow

enum class CollectionSort {
    RECENT_ACTIVITY,
    RECENTLY_SAVED,
    RECENTLY_PLAYED,
    RECENTLY_ADDED,
    TITLE_ASCENDING,
    TITLE_DESCENDING,
}

sealed interface CollectionEntry {
    val title: String
    val savedAtEpochMs: Long?
    val lastPlayedAtEpochMs: Long?
    val addedAtEpochMs: Long?
    val sourceIds: Set<SourceId>

    data class LikedSongs(
        val trackCount: Int,
        override val savedAtEpochMs: Long?,
        override val lastPlayedAtEpochMs: Long?,
        override val sourceIds: Set<SourceId> = emptySet(),
    ) : CollectionEntry {
        override val title: String = ""
        override val addedAtEpochMs: Long? = null
    }

    data class PlaylistEntry(
        val playlist: Playlist,
        val trackCount: Int,
        override val savedAtEpochMs: Long?,
        override val lastPlayedAtEpochMs: Long?,
        override val addedAtEpochMs: Long?,
        override val sourceIds: Set<SourceId> = emptySet(),
    ) : CollectionEntry {
        override val title: String
            get() = playlist.name
    }

    data class AlbumEntry(
        val album: Album,
        val trackCount: Int,
        override val savedAtEpochMs: Long?,
        override val lastPlayedAtEpochMs: Long?,
        override val addedAtEpochMs: Long?,
        override val sourceIds: Set<SourceId> = emptySet(),
    ) : CollectionEntry {
        override val title: String
            get() = album.title
    }

    data class ArtistEntry(
        val artist: Artist,
        val trackCount: Int,
        override val savedAtEpochMs: Long?,
        override val lastPlayedAtEpochMs: Long?,
        override val addedAtEpochMs: Long?,
        override val sourceIds: Set<SourceId> = emptySet(),
    ) : CollectionEntry {
        override val title: String
            get() = artist.name
    }

    data class TrackEntry(
        val track: Track,
        override val savedAtEpochMs: Long?,
        override val lastPlayedAtEpochMs: Long?,
    ) : CollectionEntry {
        override val title: String
            get() = track.title

        override val addedAtEpochMs: Long
            get() = track.addedAtEpochMs

        override val sourceIds: Set<SourceId>
            get() = track.sources.mapTo(mutableSetOf()) { source -> source.sourceId }
    }
}

interface LibraryCollectionRepository {
    fun observeSavedCollection(): Flow<List<CollectionEntry>>

    fun observeDownloads(): Flow<List<CollectionEntry>>

    fun observeDeviceFiles(): Flow<List<CollectionEntry>>
}
