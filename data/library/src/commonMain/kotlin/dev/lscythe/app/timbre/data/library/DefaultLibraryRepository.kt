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
import arrow.core.Either
import arrow.core.flatMap
import arrow.core.getOrElse
import arrow.core.left
import arrow.core.raise.either
import arrow.core.right
import dev.lscythe.app.timbre.core.common.AppDispatchers
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.database.TimbreDatabase
import dev.lscythe.app.timbre.core.database.TimbreDatabaseQueries
import dev.lscythe.app.timbre.core.database.Track as DbTrack
import dev.lscythe.app.timbre.core.model.Album
import dev.lscythe.app.timbre.core.model.AlbumId
import dev.lscythe.app.timbre.core.model.Artist
import dev.lscythe.app.timbre.core.model.ArtistId
import dev.lscythe.app.timbre.core.model.Playlist
import dev.lscythe.app.timbre.core.model.PlaylistId
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.source.SourceRegistry
import dev.lscythe.app.timbre.core.source.toAppError
import dev.lscythe.app.timbre.domain.library.LibraryRepository
import dev.lscythe.app.timbre.domain.library.ScopableSourceLookup
import dev.lscythe.app.timbre.domain.library.SourceScope
import dev.lscythe.app.timbre.domain.library.SyncSummary
import dev.lscythe.app.timbre.domain.library.TrackLookup
import dev.lscythe.app.timbre.extension.api.CatalogMusicSource
import dev.lscythe.app.timbre.extension.api.CatalogScan
import dev.lscythe.app.timbre.extension.api.ScanCoverage
import kotlin.time.Clock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.selects.select
import kotlinx.coroutines.withContext

private const val CATALOG_SHARE_STOP_TIMEOUT_MS = 5_000L
private val CatalogSharingStarted =
    SharingStarted.WhileSubscribed(stopTimeoutMillis = CATALOG_SHARE_STOP_TIMEOUT_MS)

class DefaultLibraryRepository(
    database: TimbreDatabase,
    private val sourceRegistry: SourceRegistry,
    private val dispatchers: AppDispatchers,
    private val clockEpochMs: () -> Long = { Clock.System.now().toEpochMilliseconds() },
    sharedCatalogScope: CoroutineScope? = null,
    private val providerOrder: suspend () -> List<SourceId> = { emptyList() },
) :
    LibraryRepository,
    TrackLookup by DefaultTrackLookup(database.timbreDatabaseQueries, dispatchers),
    ScopableSourceLookup by DefaultScopableSourceLookup(
        database.timbreDatabaseQueries,
        dispatchers,
    ) {
    private val queries = database.timbreDatabaseQueries
    private val allTracksFlow: SharedFlow<List<Track>>? = sharedCatalogScope?.let { scope ->
        observeAllTracksCold(queries, dispatchers)
            .shareIn(scope = scope, started = CatalogSharingStarted, replay = 1)
    }
    private val allAlbumsFlow: SharedFlow<List<Album>>? = sharedCatalogScope?.let { scope ->
        observeAllAlbumsCold(queries, dispatchers)
            .shareIn(scope = scope, started = CatalogSharingStarted, replay = 1)
    }
    private val allArtistsFlow: SharedFlow<List<Artist>>? = sharedCatalogScope?.let { scope ->
        observeAllArtistsCold(queries, dispatchers)
            .shareIn(scope = scope, started = CatalogSharingStarted, replay = 1)
    }
    private val allPlaylistsFlow: SharedFlow<List<Playlist>>? = sharedCatalogScope?.let { scope ->
        observeAllPlaylistsCold(queries, dispatchers)
            .shareIn(scope = scope, started = CatalogSharingStarted, replay = 1)
    }

    override fun observeTracks(scope: SourceScope): Flow<List<Track>> {
        val sourceIds =
            scope.sourceIdValues()
                ?: return allTracksFlow ?: observeAllTracksCold(queries, dispatchers)
        return observeHydratedTracks(
            queries = queries,
            dispatchers = dispatchers,
            trackRowsFlow =
                queries.selectTracksInSources(sourceIds).asFlow().mapToList(dispatchers.io),
        )
    }

    override fun observeAlbums(scope: SourceScope): Flow<List<Album>> {
        val sourceIds =
            scope.sourceIdValues()
                ?: return allAlbumsFlow ?: observeAllAlbumsCold(queries, dispatchers)
        return queries
            .selectAlbumsInSources(sourceIds)
            .asFlow()
            .mapToList(dispatchers.io)
            .map { rows -> rows.map(LibraryRecordMapper::toAlbum) }
            .flowOn(dispatchers.default)
    }

    override fun observeArtists(scope: SourceScope): Flow<List<Artist>> {
        val sourceIds =
            scope.sourceIdValues()
                ?: return allArtistsFlow ?: observeAllArtistsCold(queries, dispatchers)
        return queries
            .selectArtistsInSources(sourceIds)
            .asFlow()
            .mapToList(dispatchers.io)
            .map { rows -> rows.map(LibraryRecordMapper::toArtist) }
            .flowOn(dispatchers.default)
    }

    override fun observePlaylists(): Flow<List<Playlist>> =
        allPlaylistsFlow ?: observeAllPlaylistsCold(queries, dispatchers)

    override fun observeTracksByPlaylist(playlistId: PlaylistId): Flow<List<Track>> =
        observeHydratedTracks(
            queries = queries,
            dispatchers = dispatchers,
            trackRowsFlow =
                queries
                    .selectTracksByPlaylistId(playlistId.value)
                    .asFlow()
                    .mapToList(dispatchers.io),
        )

    override suspend fun createPlaylist(
        name: String,
        primaryGenre: String?,
        subgenre: String?,
        description: String?,
        artworkUri: String?,
    ): Either<AppError.Storage, PlaylistId> {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) {
            return AppError.Storage.DatabaseFailure("Playlist name cannot be blank").left()
        }
        val now = clockEpochMs()
        val id = PlaylistId("pl_${now}_${cleanName.lowercase().hashCode().toUInt()}")
        return withContext(dispatchers.io) {
            Either.catch {
                    queries.upsertPlaylist(
                        id = id.value,
                        name = cleanName,
                        description = description?.trim()?.takeIf(String::isNotEmpty),
                        artwork_uri = artworkUri?.trim()?.takeIf(String::isNotEmpty),
                        primary_genre = primaryGenre?.trim()?.takeIf(String::isNotEmpty),
                        subgenre = subgenre?.trim()?.takeIf(String::isNotEmpty),
                        is_smart = 0L,
                        created_at = now,
                        updated_at = now,
                    )
                    id
                }
                .mapLeft { throwable ->
                    AppError.Storage.DatabaseFailure(
                        message = "Failed to create playlist '$cleanName'",
                        cause = throwable,
                    )
                }
        }
    }

    override fun observeTracksByAlbum(albumId: AlbumId, scope: SourceScope): Flow<List<Track>> =
        observeHydratedTracks(
            queries = queries,
            dispatchers = dispatchers,
            trackRowsFlow =
                (scope.sourceIdValues()?.let {
                        queries.selectTracksByAlbumIdInSources(albumId.value, it)
                    } ?: queries.selectTracksByAlbumId(albumId.value))
                    .asFlow()
                    .mapToList(dispatchers.io),
        )

    override fun observeTracksByArtist(artistId: ArtistId, scope: SourceScope): Flow<List<Track>> =
        observeHydratedTracks(
            queries = queries,
            dispatchers = dispatchers,
            trackRowsFlow =
                (scope.sourceIdValues()?.let {
                        queries.selectTracksByArtistIdInSources(artistId.value, it)
                    } ?: queries.selectTracksByArtistId(artistId.value))
                    .asFlow()
                    .mapToList(dispatchers.io),
        )

    override fun searchTracks(query: String, scope: SourceScope): Flow<List<Track>> {
        val sanitizedQuery = FtsQuerySanitizer.sanitize(query)
        if (sanitizedQuery.isEmpty()) {
            return observeTracks(scope)
        }
        val matchingIdsFlow =
            queries.searchTrackIdsFts(sanitizedQuery).asFlow().mapToList(dispatchers.io)
        return combine(matchingIdsFlow, observeTracks(scope)) { matchingRows, allTracks ->
                if (matchingRows.isEmpty()) {
                    emptyList()
                } else {
                    val tracksById = allTracks.associateBy { track -> track.id.value }
                    matchingRows.mapNotNull { row -> row.track_id?.let(tracksById::get) }
                }
            }
            .flowOn(dispatchers.default)
    }

    override suspend fun syncSource(sourceId: SourceId): Either<AppError, SyncSummary> = either {
        val source = sourceRegistry.findById(sourceId).bind()
        val catalogSource =
            source as? CatalogMusicSource
                ?: raise(
                    AppError.Source.NotFound(
                        sourceId = sourceId.value,
                        message = "Music source '${sourceId.value}' does not support catalog sync",
                    ),
                )
        val scan = sourceRegistry.scanWhileAvailable(catalogSource, sourceId).bind()
        sourceRegistry.findById(sourceId).map {}.bind()
        val nowEpochMs = clockEpochMs()
        val order = Either.catch { providerOrder() }.getOrElse { emptyList() }
        val summary =
            withContext(dispatchers.io) {
                    Either.catch {
                            CatalogSyncWriter.persistCatalogSyncUnlessEmptied(
                                queries = queries,
                                sourceId = sourceId,
                                scan = scan,
                                nowEpochMs = nowEpochMs,
                                providerOrder = order,
                            )
                        }
                        .mapLeft { throwable ->
                            AppError.Storage.DatabaseFailure(
                                message = "Failed to persist catalog sync for '${sourceId.value}'",
                                cause = throwable,
                            )
                        }
                }
                .bind()
        summary
            ?: raise(
                AppError.Source.ProviderFailure(
                    sourceId = sourceId.value,
                    message =
                        "Source '${sourceId.value}' returned an empty catalog, " +
                            "keeping the existing library",
                ),
            )
    }

    override suspend fun removeSourceCatalog(sourceId: SourceId): Either<AppError.Storage, Int> {
        val order = Either.catch { providerOrder() }.getOrElse { emptyList() }
        return withContext(dispatchers.io) {
            Either.catch {
                    CatalogSyncWriter.persistCatalogSync(
                            queries = queries,
                            sourceId = sourceId,
                            scan =
                                CatalogScan(tracks = emptyList(), coverage = ScanCoverage.Complete),
                            nowEpochMs = clockEpochMs(),
                            providerOrder = order,
                        )
                        .removedCount
                }
                .mapLeft { throwable ->
                    AppError.Storage.DatabaseFailure(
                        message = "Failed to remove catalog entries for '${sourceId.value}'",
                        cause = throwable,
                    )
                }
        }
    }

    override suspend fun toggleFavorite(trackId: TrackId): Either<AppError.Storage, Unit> =
        withContext(dispatchers.io) {
            Either.catch {
                    queries.transactionWithResult {
                        queries.selectTrackById(trackId.value).executeAsOneOrNull()?.let { track ->
                            queries.flipFavorite(track, clockEpochMs())
                        }
                    }
                }
                .mapLeft { throwable ->
                    AppError.Storage.DatabaseFailure(
                        message = "Failed to toggle favorite for track '${trackId.value}'",
                        cause = throwable,
                    )
                }
                .flatMap { updated ->
                    if (updated == null) {
                        AppError.Storage.DatabaseFailure("Track '${trackId.value}' not found")
                            .left()
                    } else {
                        Unit.right()
                    }
                }
        }
}

private suspend fun SourceRegistry.scanWhileAvailable(
    source: CatalogMusicSource,
    sourceId: SourceId,
): Either<AppError, CatalogScan> = coroutineScope {
    val scan = async { source.scanCatalog().mapLeft { it.toAppError(sourceId) } }
    val removal = async { sources.mapNotNull { findById(sourceId).leftOrNull() }.first().left() }
    select {
        scan.onAwait { it }
        removal.onAwait { it }
    }
        .also { coroutineContext.cancelChildren() }
}

private fun TimbreDatabaseQueries.flipFavorite(track: DbTrack, nowEpochMs: Long) {
    val isLiking = track.is_favorite == 0L
    updateTrackFavorite(
        is_favorite = if (isLiking) 1L else 0L,
        favorited_at = if (isLiking) nowEpochMs else null,
        id = track.id,
    )
}

internal fun observeHydratedTracks(
    queries: TimbreDatabaseQueries,
    dispatchers: AppDispatchers,
    trackRowsFlow: Flow<List<DbTrack>>,
): Flow<List<Track>> {
    val sourcesFlow = queries.selectActiveTrackSources().asFlow().mapToList(dispatchers.io)
    val albumsFlow = queries.selectAllAlbums().asFlow().mapToList(dispatchers.io)
    val trackArtistsFlow = queries.selectAllTrackArtists().asFlow().mapToList(dispatchers.io)
    val trackGenresFlow = queries.selectAllTrackGenres().asFlow().mapToList(dispatchers.io)

    return combine(
            trackRowsFlow,
            sourcesFlow,
            albumsFlow,
            trackArtistsFlow,
            trackGenresFlow,
            LibraryRecordMapper::hydrateTracks,
        )
        .flowOn(dispatchers.default)
}

private fun observeAllTracksCold(
    queries: TimbreDatabaseQueries,
    dispatchers: AppDispatchers,
): Flow<List<Track>> =
    observeHydratedTracks(
        queries = queries,
        dispatchers = dispatchers,
        trackRowsFlow = queries.selectAllTracks().asFlow().mapToList(dispatchers.io),
    )

private fun observeAllAlbumsCold(
    queries: TimbreDatabaseQueries,
    dispatchers: AppDispatchers,
): Flow<List<Album>> =
    queries
        .selectActiveAlbums()
        .asFlow()
        .mapToList(dispatchers.io)
        .map { rows -> rows.map(LibraryRecordMapper::toAlbum) }
        .flowOn(dispatchers.default)

private fun observeAllArtistsCold(
    queries: TimbreDatabaseQueries,
    dispatchers: AppDispatchers,
): Flow<List<Artist>> =
    queries
        .selectActiveArtists()
        .asFlow()
        .mapToList(dispatchers.io)
        .map { rows -> rows.map(LibraryRecordMapper::toArtist) }
        .flowOn(dispatchers.default)

private fun observeAllPlaylistsCold(
    queries: TimbreDatabaseQueries,
    dispatchers: AppDispatchers,
): Flow<List<Playlist>> =
    combine(
            queries.selectPlaylistsGroupedByGenre().asFlow().mapToList(dispatchers.io),
            queries.selectAllPlaylistTracks().asFlow().mapToList(dispatchers.io),
            LibraryRecordMapper::hydratePlaylists,
        )
        .flowOn(dispatchers.default)

private fun SourceScope.sourceIdValues(): List<String>? =
    when (this) {
        SourceScope.All -> null
        is SourceScope.Only -> listOf(sourceId.value)
        is SourceScope.Subset -> sourceIds.map(SourceId::value)
    }
