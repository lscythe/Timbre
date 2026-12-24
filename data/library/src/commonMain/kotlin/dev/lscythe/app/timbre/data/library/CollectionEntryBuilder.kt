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

import dev.lscythe.app.timbre.core.model.Album
import dev.lscythe.app.timbre.core.model.Artist
import dev.lscythe.app.timbre.core.model.Playlist
import dev.lscythe.app.timbre.core.model.PlaylistId
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.domain.library.collection.CollectionEntry

internal class TrackFacts(
    val tracks: List<Track>,
    val favoritedAt: Map<TrackId, Long>,
    val lastPlayedAt: Map<TrackId, Long>,
)

internal class CatalogRecords(
    val albums: List<Album>,
    val artists: List<Artist>,
    val playlists: List<Playlist>,
    val playlistCreatedAt: Map<PlaylistId, Long>,
)

internal class CollectionEntryBuilder(
    private val facts: TrackFacts,
    private val catalog: CatalogRecords,
) {
    private val tracksById = facts.tracks.associateBy(Track::id)
    private val tracksByAlbum = facts.tracks.groupBy { it.albumId }
    private val tracksByArtist =
        facts.tracks
            .flatMap { track -> track.artistIds.map { artistId -> artistId to track } }
            .groupBy({ it.first }, { it.second })

    fun savedCollection(
        savedAlbumTimes: Map<String, Long>,
        followedArtistTimes: Map<String, Long>,
    ): List<CollectionEntry> {
        val liked = facts.tracks.filter(Track::isFavorite)
        return (if (liked.isEmpty()) emptyList() else listOf(likedSongs(liked))) +
            catalog.playlists.map(::playlistEntry) +
            catalog.albums.mapNotNull { album ->
                savedAlbumTimes[album.id.value]?.let { savedAt ->
                    albumEntry(album, tracksByAlbum[album.id].orEmpty(), savedAt)
                }
            } +
            catalog.artists.mapNotNull { artist ->
                followedArtistTimes[artist.id.value]?.let { savedAt ->
                    artistEntry(artist, tracksByArtist[artist.id].orEmpty(), savedAt)
                }
            } +
            liked.map(::trackEntry)
    }

    fun downloads(completedAt: Map<TrackId, Long>): List<CollectionEntry> {
        val downloaded = facts.tracks.filter { it.id in completedAt }
        val downloadedAlbums =
            catalog.albums.mapNotNull { album ->
                val albumTracks = tracksByAlbum[album.id].orEmpty()
                completedAt.latestIfAllPresent(albumTracks.map(Track::id))?.let { savedAt ->
                    albumEntry(album, albumTracks, savedAt)
                }
            }
        val downloadedPlaylists =
            catalog.playlists.mapNotNull { playlist ->
                completedAt.latestIfAllPresent(playlist.trackIds)?.let { savedAt ->
                    playlistEntry(playlist).copy(savedAtEpochMs = savedAt)
                }
            }
        return downloaded.map { trackEntry(it).copy(savedAtEpochMs = completedAt[it.id]) } +
            downloadedAlbums +
            downloadedPlaylists
    }

    fun deviceFiles(localSourceId: SourceId): List<CollectionEntry> {
        val local =
            facts.tracks.filter { track -> track.sources.any { it.sourceId == localSourceId } }
        val localByAlbum = local.groupBy { it.albumId }
        val localByArtist =
            local
                .flatMap { track -> track.artistIds.map { artistId -> artistId to track } }
                .groupBy({ it.first }, { it.second })
        return local.map(::trackEntry) +
            catalog.albums.mapNotNull { album ->
                localByAlbum[album.id]?.let { albumEntry(album, it, savedAt = null) }
            } +
            catalog.artists.mapNotNull { artist ->
                localByArtist[artist.id]?.let { artistEntry(artist, it, savedAt = null) }
            }
    }

    private fun likedSongs(liked: List<Track>) =
        CollectionEntry.LikedSongs(
            trackCount = liked.size,
            savedAtEpochMs = liked.mapNotNull { facts.favoritedAt[it.id] }.maxOrNull(),
            lastPlayedAtEpochMs = lastPlayedOver(liked.map(Track::id)),
            sourceIds = liked.sourceIds(),
        )

    private fun trackEntry(track: Track) =
        CollectionEntry.TrackEntry(
            track = track,
            savedAtEpochMs = facts.favoritedAt[track.id],
            lastPlayedAtEpochMs = facts.lastPlayedAt[track.id],
        )

    private fun playlistEntry(playlist: Playlist): CollectionEntry.PlaylistEntry {
        val createdAt = catalog.playlistCreatedAt[playlist.id]
        return CollectionEntry.PlaylistEntry(
            playlist = playlist,
            trackCount = playlist.trackIds.size,
            savedAtEpochMs = createdAt,
            lastPlayedAtEpochMs = lastPlayedOver(playlist.trackIds),
            addedAtEpochMs = createdAt,
            sourceIds = playlist.trackIds.mapNotNull(tracksById::get).sourceIds(),
        )
    }

    private fun albumEntry(album: Album, tracks: List<Track>, savedAt: Long?) =
        CollectionEntry.AlbumEntry(
            album = album,
            trackCount = tracks.size,
            savedAtEpochMs = savedAt,
            lastPlayedAtEpochMs = lastPlayedOver(tracks.map(Track::id)),
            addedAtEpochMs = tracks.maxOfOrNull(Track::addedAtEpochMs),
            sourceIds = tracks.sourceIds(),
        )

    private fun artistEntry(artist: Artist, tracks: List<Track>, savedAt: Long?) =
        CollectionEntry.ArtistEntry(
            artist = artist,
            trackCount = tracks.size,
            savedAtEpochMs = savedAt,
            lastPlayedAtEpochMs = lastPlayedOver(tracks.map(Track::id)),
            addedAtEpochMs = tracks.maxOfOrNull(Track::addedAtEpochMs),
            sourceIds = tracks.sourceIds(),
        )

    private fun lastPlayedOver(trackIds: Collection<TrackId>): Long? =
        trackIds.mapNotNull { facts.lastPlayedAt[it] }.maxOrNull()
}

private fun List<Track>.sourceIds(): Set<SourceId> =
    flatMapTo(mutableSetOf()) { track -> track.sources.map { it.sourceId } }

private fun Map<TrackId, Long>.latestIfAllPresent(trackIds: List<TrackId>): Long? =
    if (trackIds.isEmpty() || trackIds.any { it !in this }) {
        null
    } else {
        trackIds.maxOf { getValue(it) }
    }
