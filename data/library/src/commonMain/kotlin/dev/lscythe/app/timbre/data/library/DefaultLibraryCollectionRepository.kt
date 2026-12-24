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

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import dev.lscythe.app.timbre.core.common.AppDispatchers
import dev.lscythe.app.timbre.core.database.TimbreDatabase
import dev.lscythe.app.timbre.core.model.PlaylistId
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.domain.library.collection.CollectionEntry
import dev.lscythe.app.timbre.domain.library.collection.LibraryCollectionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

class DefaultLibraryCollectionRepository(
    database: TimbreDatabase,
    private val dispatchers: AppDispatchers,
    private val localSourceId: SourceId = SourceId("builtin.local"),
) : LibraryCollectionRepository {
    private val queries = database.timbreDatabaseQueries

    private val trackFacts: Flow<TrackFacts> =
        combine(
            observeHydratedTracks(
                queries = queries,
                dispatchers = dispatchers,
                trackRowsFlow = queries.selectAllTracks().asFlow().mapToList(dispatchers.io),
            ),
            queries.selectFavoritedAtTimes().asFlow().mapToList(dispatchers.io),
            queries.selectLastPlayedByTrack().asFlow().mapToList(dispatchers.io),
        ) { tracks, favorited, played ->
            TrackFacts(
                tracks = tracks,
                favoritedAt = favorited.associate { TrackId(it.id) to it.favorited_at },
                lastPlayedAt = played.associate { TrackId(it.track_id) to it.last_played_at },
            )
        }

    private val catalogRecords: Flow<CatalogRecords> =
        combine(
            queries.selectAllAlbums().asFlow().mapToList(dispatchers.io),
            queries.selectAllArtists().asFlow().mapToList(dispatchers.io),
            queries.selectPlaylistsGroupedByGenre().asFlow().mapToList(dispatchers.io),
            queries.selectAllPlaylistTracks().asFlow().mapToList(dispatchers.io),
        ) { albums, artists, playlistRows, playlistTrackRows ->
            CatalogRecords(
                albums = albums.map(LibraryRecordMapper::toAlbum),
                artists = artists.map(LibraryRecordMapper::toArtist),
                playlists = LibraryRecordMapper.hydratePlaylists(playlistRows, playlistTrackRows),
                playlistCreatedAt = playlistRows.associate { PlaylistId(it.id) to it.created_at },
            )
        }

    override fun observeSavedCollection(): Flow<List<CollectionEntry>> =
        combine(
                trackFacts,
                catalogRecords,
                observeSavedTimes(ALBUM_KIND),
                observeSavedTimes(ARTIST_KIND),
            ) { facts, catalog, savedAlbums, followedArtists ->
                CollectionEntryBuilder(facts, catalog).savedCollection(savedAlbums, followedArtists)
            }
            .flowOn(dispatchers.default)

    override fun observeDownloads(): Flow<List<CollectionEntry>> =
        combine(
                trackFacts,
                catalogRecords,
                queries.selectCompletedDownloadTimes().asFlow().mapToList(dispatchers.io),
            ) { facts, catalog, completed ->
                CollectionEntryBuilder(facts, catalog)
                    .downloads(completed.associate { TrackId(it.track_id) to it.completed_at })
            }
            .flowOn(dispatchers.default)

    override fun observeDeviceFiles(): Flow<List<CollectionEntry>> =
        combine(trackFacts, catalogRecords) { facts, catalog ->
                CollectionEntryBuilder(facts, catalog).deviceFiles(localSourceId)
            }
            .flowOn(dispatchers.default)

    private fun observeSavedTimes(kind: String): Flow<Map<String, Long>> =
        queries.selectSavedItemTimes(kind).asFlow().mapToList(dispatchers.io).map { rows ->
            rows.associate { it.item_id to it.saved_at }
        }

    private companion object {
        const val ALBUM_KIND = "ALBUM"
        const val ARTIST_KIND = "ARTIST"
    }
}
