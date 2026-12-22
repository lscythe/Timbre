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
import dev.lscythe.app.timbre.core.designsystem.shape.PlaylistArtworkUriCodec
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.common_genre_other
import dev.lscythe.app.timbre.core.i18n.common_subgenre_general
import dev.lscythe.app.timbre.core.model.Album
import dev.lscythe.app.timbre.core.model.AlbumId
import dev.lscythe.app.timbre.core.model.Artist
import dev.lscythe.app.timbre.core.model.ArtistId
import dev.lscythe.app.timbre.core.model.Playlist
import dev.lscythe.app.timbre.core.model.PlaylistId
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.ui.track.formatDurationMs
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableSet

/** Compose-stable UI model representing a track across library lists and playback surfaces. */
@Immutable
data class TrackUi(
    val id: TrackId,
    val title: String,
    val primaryArtistId: ArtistId? = null,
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
    val sourceIds: ImmutableList<SourceId> = persistentListOf(),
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
    val trackCount: Int = 0,
    val isSavedLocally: Boolean = false,
)

/** Compose-stable UI model representing an artist in lists and navigation rows. */
@Immutable
data class ArtistUi(
    val id: ArtistId,
    val name: String,
    val artworkUri: String? = null,
    val trackCount: Int = 0,
)

@Immutable
data class PlaylistUi(
    val id: PlaylistId,
    val name: String,
    val description: String? = null,
    val primaryGenre: String?,
    val subgenre: String?,
    val songCount: Int,
    val isCreatedByYou: Boolean,
    val artworkUri: String? = null,
    val isPinnedToHome: Boolean = false,
    val trackIds: ImmutableSet<TrackId> = persistentSetOf(),
)

@Immutable
data class PlaylistSubgenreGroupUi(
    val label: String,
    val playlists: ImmutableList<PlaylistUi>,
    val labelText: UiText = UiText.Dynamic(label),
)

@Immutable
data class PlaylistGenreGroupUi(
    val key: String,
    val genreName: String,
    val playlistCount: Int,
    val subgenreCount: Int,
    val subgenres: ImmutableList<PlaylistSubgenreGroupUi>,
    val genreNameText: UiText = UiText.Dynamic(genreName),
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
        primaryArtistId = artistIds.firstOrNull(),
        artistDisplayName = artistDisplayName,
        albumId = albumId,
        albumTitle = albumTitle,
        subtitle = subtitle,
        durationMs = durationMs,
        formattedDuration = formatDurationMs(durationMs),
        artworkUri = artworkUri,
        glyphSeed = title.takeIf(String::isNotBlank) ?: albumTitle.orEmpty(),
        isFavorite = isFavorite,
        primarySourceId = primarySource?.sourceId,
        primaryMimeType = primarySource?.mimeType,
        primaryUri = primarySource?.uri,
        sourceIds = sources.map { source -> source.sourceId }.distinct().toImmutableList(),
    )
}

/** Maps a domain [Album] to a Compose-stable [AlbumUi]. */
fun Album.toUi(
    trackCount: Int = 0,
    isSavedLocally: Boolean = false,
): AlbumUi =
    AlbumUi(
        id = id,
        title = title,
        artistId = artistId,
        artistName = artistName,
        releaseYear = releaseYear,
        artworkUri = artworkUri,
        trackCount = trackCount,
        isSavedLocally = isSavedLocally,
    )

/** Maps a domain [Artist] to a Compose-stable [ArtistUi]. */
fun Artist.toUi(trackCount: Int = 0): ArtistUi =
    ArtistUi(
        id = id,
        name = name,
        artworkUri = artworkUri,
        trackCount = trackCount,
    )

fun Playlist.toUi(): PlaylistUi =
    PlaylistUi(
        id = id,
        name = name,
        description = description,
        primaryGenre = primaryGenre,
        subgenre = subgenre,
        songCount = trackIds.size,
        isCreatedByYou = !isSmart,
        artworkUri = artworkUri,
        isPinnedToHome = PlaylistArtworkUriCodec.decode(artworkUri)?.isPinnedToHome == true,
        trackIds = trackIds.toImmutableSet(),
    )

private const val DEFAULT_PLAYLIST_GENRE = "OTHER"
private const val DEFAULT_PLAYLIST_SUBGENRE = "GENERAL"

fun groupPlaylistsByGenre(playlists: List<PlaylistUi>): ImmutableList<PlaylistGenreGroupUi> {
    if (playlists.isEmpty()) return emptyList<PlaylistGenreGroupUi>().toImmutableList()
    return playlists
        .groupBy { playlist ->
            playlist.primaryGenre?.trim()?.takeIf(String::isNotEmpty)?.uppercase()
                ?: DEFAULT_PLAYLIST_GENRE
        }
        .entries
        .sortedWith(
            compareBy<Map.Entry<String, List<PlaylistUi>>> { it.key == DEFAULT_PLAYLIST_GENRE }
                .thenBy { it.key },
        )
        .map { (genreName, genrePlaylists) ->
            val subgenres =
                genrePlaylists
                    .groupBy { playlist ->
                        playlist.subgenre?.trim()?.takeIf(String::isNotEmpty)?.uppercase()
                            ?: DEFAULT_PLAYLIST_SUBGENRE
                    }
                    .entries
                    .sortedBy { it.key }
                    .map { (subgenreName, subPlaylists) ->
                        PlaylistSubgenreGroupUi(
                            label = subgenreName,
                            playlists = subPlaylists.sortedBy(PlaylistUi::name).toImmutableList(),
                            labelText =
                                if (subgenreName == DEFAULT_PLAYLIST_SUBGENRE) {
                                    UiText.Resource(I18nRes.string.common_subgenre_general)
                                } else {
                                    UiText.Dynamic(subgenreName)
                                },
                        )
                    }
                    .toImmutableList()
            PlaylistGenreGroupUi(
                key = genreName,
                genreName = genreName,
                playlistCount = genrePlaylists.size,
                subgenreCount = subgenres.size,
                subgenres = subgenres,
                genreNameText =
                    if (genreName == DEFAULT_PLAYLIST_GENRE) {
                        UiText.Resource(I18nRes.string.common_genre_other)
                    } else {
                        UiText.Dynamic(genreName)
                    },
            )
        }
        .toImmutableList()
}
