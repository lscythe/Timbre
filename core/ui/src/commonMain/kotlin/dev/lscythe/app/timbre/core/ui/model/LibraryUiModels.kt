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

package dev.lscythe.app.timbre.core.ui.model

import androidx.compose.runtime.Immutable
import dev.lscythe.app.timbre.core.model.Album
import dev.lscythe.app.timbre.core.model.AlbumId
import dev.lscythe.app.timbre.core.model.Artist
import dev.lscythe.app.timbre.core.model.ArtistId
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.ui.formatDurationMs

/** Compose-stable UI model representing a track across library lists and playback surfaces. */
@Immutable
data class TrackUi(
    val id: TrackId,
    val title: String,
    val artistDisplayName: String,
    val albumId: AlbumId? = null,
    val albumTitle: String? = null,
    val subtitle: String,
    val durationMs: Long,
    val formattedDuration: String,
    val artworkUri: String? = null,
    val glyphSeed: String,
    val isFavorite: Boolean = false,
    val primarySourceId: SourceId? = null,
    val primaryMimeType: String? = null,
    val primaryUri: String? = null,
)

/** Compose-stable UI model representing an album in grids and navigation rows. */
@Immutable
data class AlbumUi(
    val id: AlbumId,
    val title: String,
    val artistId: ArtistId? = null,
    val artistName: String,
    val releaseYear: Int? = null,
    val artworkUri: String? = null,
)

/** Compose-stable UI model representing an artist in lists and navigation rows. */
@Immutable
data class ArtistUi(
    val id: ArtistId,
    val name: String,
    val artworkUri: String? = null,
)

/** Maps a domain [Track] to a Compose-stable [TrackUi]. */
fun Track.toUi(): TrackUi {
    val primarySource = sources.firstOrNull()
    val cleanArtist = artistDisplayName.trim()
    val cleanAlbum = albumTitle?.trim().orEmpty()
    val subtitle =
        when {
            cleanArtist.isNotEmpty() && cleanAlbum.isNotEmpty() -> "$cleanArtist · $cleanAlbum"
            cleanArtist.isNotEmpty() -> cleanArtist
            else -> cleanAlbum
        }
    return TrackUi(
        id = id,
        title = title,
        artistDisplayName = artistDisplayName,
        albumId = albumId,
        albumTitle = albumTitle,
        subtitle = subtitle,
        durationMs = durationMs,
        formattedDuration = formatDurationMs(durationMs),
        artworkUri = artworkUri,
        glyphSeed = albumTitle?.takeIf(String::isNotBlank) ?: title,
        isFavorite = isFavorite,
        primarySourceId = primarySource?.sourceId,
        primaryMimeType = primarySource?.mimeType,
        primaryUri = primarySource?.uri,
    )
}

/** Maps a domain [Album] to a Compose-stable [AlbumUi]. */
fun Album.toUi(): AlbumUi =
    AlbumUi(
        id = id,
        title = title,
        artistId = artistId,
        artistName = artistName,
        releaseYear = releaseYear,
        artworkUri = artworkUri,
    )

/** Maps a domain [Artist] to a Compose-stable [ArtistUi]. */
fun Artist.toUi(): ArtistUi =
    ArtistUi(
        id = id,
        name = name,
        artworkUri = artworkUri,
    )
