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

package dev.lscythe.app.timbre.data.library

import arrow.core.Either
import arrow.core.getOrElse
import dev.lscythe.app.timbre.core.database.Album as DbAlbum
import dev.lscythe.app.timbre.core.database.Artist as DbArtist
import dev.lscythe.app.timbre.core.database.Playlist as DbPlaylist
import dev.lscythe.app.timbre.core.database.Playlist_track as DbPlaylistTrack
import dev.lscythe.app.timbre.core.database.SelectAllTrackGenres
import dev.lscythe.app.timbre.core.database.TimbreDatabaseQueries
import dev.lscythe.app.timbre.core.database.Track as DbTrack
import dev.lscythe.app.timbre.core.database.Track_artist as DbTrackArtist
import dev.lscythe.app.timbre.core.database.Track_source as DbTrackSource
import dev.lscythe.app.timbre.core.model.Album
import dev.lscythe.app.timbre.core.model.AlbumId
import dev.lscythe.app.timbre.core.model.Artist
import dev.lscythe.app.timbre.core.model.ArtistId
import dev.lscythe.app.timbre.core.model.AudioQuality
import dev.lscythe.app.timbre.core.model.GenreTag
import dev.lscythe.app.timbre.core.model.Playlist
import dev.lscythe.app.timbre.core.model.PlaylistId
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.model.TrackSource
import kotlinx.serialization.json.Json

internal object LibraryRecordMapper {
    private val json = Json { ignoreUnknownKeys = true }

    fun toAlbum(row: DbAlbum): Album =
        Album(
            id = AlbumId(row.id),
            title = row.title,
            artistId = row.artist_id?.let(::ArtistId),
            artistName = row.artist_name,
            releaseYear = row.release_year?.toInt(),
            artworkUri = row.artwork_uri,
        )

    fun toArtist(row: DbArtist): Artist =
        Artist(
            id = ArtistId(row.id),
            name = row.name,
            sortName = row.sort_name,
            artworkUri = row.artwork_uri,
        )

    fun hydratePlaylists(
        playlistRows: List<DbPlaylist>,
        playlistTrackRows: List<DbPlaylistTrack>,
    ): List<Playlist> {
        val trackIdsByPlaylist =
            playlistTrackRows.groupBy(DbPlaylistTrack::playlist_id) { row -> TrackId(row.track_id) }
        return playlistRows.map { row ->
            Playlist(
                id = PlaylistId(row.id),
                name = row.name,
                description = row.description,
                artworkUri = row.artwork_uri,
                primaryGenre = row.primary_genre,
                subgenre = row.subgenre,
                isSmart = row.is_smart != 0L,
                trackIds = trackIdsByPlaylist[row.id].orEmpty(),
            )
        }
    }

    fun decodeAvailableQualities(rawJson: String): Set<AudioQuality> {
        if (rawJson.isBlank()) {
            return emptySet()
        }
        val names =
            Either.catch { json.decodeFromString<List<String>>(rawJson) }.getOrElse { emptyList() }
        return names
            .mapNotNull { name -> AudioQuality.entries.firstOrNull { entry -> entry.name == name } }
            .toSet()
    }

    fun loadAllTracks(queries: TimbreDatabaseQueries): List<Track> =
        hydrateTracks(
            trackRows = queries.selectAllTracks().executeAsList(),
            sourceRows = queries.selectAllTrackSources().executeAsList(),
            albumRows = queries.selectAllAlbums().executeAsList(),
            artistRows = queries.selectAllTrackArtists().executeAsList(),
            genreRows = queries.selectAllTrackGenres().executeAsList(),
        )

    fun hydrateTracks(
        trackRows: List<DbTrack>,
        sourceRows: List<DbTrackSource>,
        albumRows: List<DbAlbum>,
        artistRows: List<DbTrackArtist>,
        genreRows: List<SelectAllTrackGenres>,
    ): List<Track> {
        val sourcesByTrackId = sourceRows.groupBy(DbTrackSource::track_id, ::toTrackSource)
        val albumTitlesById = albumRows.associate { row -> row.id to row.title }
        val artistIdsByTrackId =
            artistRows.groupBy(DbTrackArtist::track_id) { row -> ArtistId(row.artist_id) }
        val genresByTrackId =
            genreRows.groupBy(SelectAllTrackGenres::track_id) { row ->
                GenreTag(
                    primaryGenre = row.primary_genre,
                    subgenre = row.subgenre,
                    everyNoiseSlug = row.everynoise_slug,
                )
            }
        return trackRows
            .filter { row -> row.id in sourcesByTrackId }
            .map { row ->
                Track(
                    id = TrackId(row.id),
                    title = row.title,
                    artistIds = artistIdsByTrackId[row.id].orEmpty(),
                    artistDisplayName = row.artist_display_name,
                    albumId = row.album_id?.let(::AlbumId),
                    albumTitle = row.album_id?.let(albumTitlesById::get),
                    trackNumber = row.track_number?.toInt(),
                    discNumber = row.disc_number?.toInt(),
                    durationMs = row.duration_ms,
                    releaseYear = row.release_year?.toInt(),
                    artworkUri = row.artwork_uri,
                    isFavorite = row.is_favorite != 0L,
                    genres = genresByTrackId[row.id].orEmpty(),
                    sources = sourcesByTrackId[row.id].orEmpty(),
                    addedAtEpochMs = row.added_at,
                )
            }
    }

    private fun toTrackSource(row: DbTrackSource): TrackSource =
        TrackSource(
            sourceId = SourceId(row.source_id),
            providerTrackId = row.provider_track_id,
            uri = row.uri,
            mimeType = row.mime_type,
            availableQualities = decodeAvailableQualities(row.available_qualities_json),
            priority = row.priority.toInt(),
        )
}
