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

package dev.lscythe.app.timbre.core.model

import kotlinx.serialization.Serializable

@Serializable
data class GenreTag(
    val primaryGenre: String,
    val subgenre: String? = null,
    val everyNoiseSlug: String? = null,
)

@Serializable
data class TrackSource(
    val sourceId: SourceId,
    val providerTrackId: String,
    val uri: String,
    val mimeType: String? = null,
    val availableQualities: Set<AudioQuality> = emptySet(),
    val priority: Int = 0,
)

@Serializable
data class Track(
    val id: TrackId,
    val title: String,
    val artistIds: List<ArtistId> = emptyList(),
    val artistDisplayName: String,
    val albumId: AlbumId? = null,
    val albumTitle: String? = null,
    val trackNumber: Int? = null,
    val discNumber: Int? = null,
    val durationMs: Long,
    val releaseYear: Int? = null,
    val artworkUri: String? = null,
    val isFavorite: Boolean = false,
    val genres: List<GenreTag> = emptyList(),
    val sources: List<TrackSource> = emptyList(),
    val addedAtEpochMs: Long = 0L,
)

@Serializable
data class Album(
    val id: AlbumId,
    val title: String,
    val artistId: ArtistId? = null,
    val artistName: String,
    val releaseYear: Int? = null,
    val artworkUri: String? = null,
)

@Serializable
data class Artist(
    val id: ArtistId,
    val name: String,
    val sortName: String? = null,
    val artworkUri: String? = null,
)

@Serializable
data class Playlist(
    val id: PlaylistId,
    val name: String,
    val description: String? = null,
    val artworkUri: String? = null,
    val primaryGenre: String? = null,
    val subgenre: String? = null,
    val isSmart: Boolean = false,
    val trackIds: List<TrackId> = emptyList(),
)

@Serializable
data class PlayEvent(
    val id: Long = 0L,
    val trackId: TrackId,
    val sourceId: SourceId,
    val startedAtEpochMs: Long,
    val playedDurationMs: Long,
    val isCompleted: Boolean,
    val isSkipped: Boolean,
)

@Serializable
enum class DownloadStatus {
    QUEUED,
    DOWNLOADING,
    PAUSED,
    COMPLETED,
    FAILED,
    CANCELLED,
}

@Serializable
data class DownloadItem(
    val id: DownloadId,
    val trackId: TrackId,
    val sourceId: SourceId,
    val requestedQuality: AudioQuality,
    val status: DownloadStatus = DownloadStatus.QUEUED,
    val bytesDownloaded: Long = 0L,
    val totalBytes: Long? = null,
    val localFilePath: String? = null,
    val failureReason: String? = null,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
)
