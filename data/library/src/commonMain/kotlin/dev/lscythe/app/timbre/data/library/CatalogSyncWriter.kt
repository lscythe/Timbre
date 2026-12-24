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

import dev.lscythe.app.timbre.core.database.Album as DbAlbum
import dev.lscythe.app.timbre.core.database.TimbreDatabaseQueries
import dev.lscythe.app.timbre.core.database.Track as DbTrack
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.domain.library.SyncSummary
import dev.lscythe.app.timbre.domain.library.identity.TrackFingerprint
import dev.lscythe.app.timbre.domain.library.identity.TrackIdentityMatcher
import dev.lscythe.app.timbre.extension.api.CatalogScan
import dev.lscythe.app.timbre.extension.api.ScanCoverage
import dev.lscythe.app.timbre.extension.api.SourceTrack

internal object CatalogSyncWriter {
    private const val DEFAULT_SLUG = "unknown"
    private const val EMPTY_JSON_ARRAY = "[]"
    const val UNKNOWN_ARTIST_NAME = "Unknown Artist"

    fun persistCatalogSyncUnlessEmptied(
        queries: TimbreDatabaseQueries,
        sourceId: SourceId,
        scan: CatalogScan,
        nowEpochMs: Long,
        providerOrder: List<SourceId> = emptyList(),
    ): SyncSummary? {
        val isErasingKnownCatalog =
            scan.tracks.isEmpty() &&
                scan.coverage == ScanCoverage.Complete &&
                queries.selectTrackSourcesBySourceId(sourceId.value).executeAsList().isNotEmpty()
        return if (isErasingKnownCatalog) {
            null
        } else {
            persistCatalogSync(queries, sourceId, scan, nowEpochMs, providerOrder)
        }
    }

    fun persistCatalogSync(
        queries: TimbreDatabaseQueries,
        sourceId: SourceId,
        scan: CatalogScan,
        nowEpochMs: Long,
        providerOrder: List<SourceId> = emptyList(),
    ): SyncSummary = queries.transactionWithResult {
        backfillMatchKeys(queries)
        GlobalCatalogIdMigrator.migrate(queries)
        val session = SyncSession(queries, providerOrder, nowEpochMs)
        val addedCount =
            scan.tracks.count { sourceTrack ->
                upsertScannedTrack(session, sourceId, sourceTrack)
            }
        val removedCount = pruneStaleSourceEntries(session, sourceId, scan)
        syncScannedPlaylists(queries, sourceId, scan, nowEpochMs)
        DuplicateTrackReconciler.reconcile(queries, session.ranking)
        queries.clearTrackFts()
        queries.rebuildTrackFts()

        SyncSummary(
            scannedCount = scan.tracks.size,
            addedCount = addedCount,
            removedCount = removedCount,
        )
    }

    private fun backfillMatchKeys(queries: TimbreDatabaseQueries) {
        queries.selectTracksMissingMatchKey().executeAsList().forEach { row ->
            val fingerprint =
                TrackFingerprint(
                    title = row.title,
                    artistName = row.artist_display_name,
                    albumTitle = null,
                    durationMs = 0L,
                )
            queries.updateTrackMatchKey(
                match_key = TrackIdentityMatcher.matchKey(fingerprint).orEmpty(),
                id = row.id,
            )
        }
    }

    private fun upsertScannedTrack(
        session: SyncSession,
        sourceId: SourceId,
        sourceTrack: SourceTrack,
    ): Boolean {
        val placement = session.resolver.resolve(sourceId, sourceTrack)
        if (placement.isOwner) {
            writeOwnedTrack(session, sourceTrack, placement)
        } else {
            fillJoinedTrack(session.queries, sourceTrack, placement.trackId)
        }
        session.queries.upsertTrackSource(
            "${sourceId.value}:${sourceTrack.providerTrackId}",
            placement.trackId,
            sourceId.value,
            sourceTrack.providerTrackId,
            sourceTrack.uri ?: sourceTrack.providerTrackId,
            sourceTrack.mimeType,
            EMPTY_JSON_ARRAY,
            placement.sourcePriority,
        )
        return placement is TrackPlacement.Create
    }

    private fun writeOwnedTrack(
        session: SyncSession,
        sourceTrack: SourceTrack,
        placement: TrackPlacement,
    ) {
        val queries = session.queries
        val trackId = placement.trackId
        val existing = queries.selectTrackById(trackId).executeAsOneOrNull()
        val kept = existing?.takeIf { placement.hasDetailsToKeep }
        val details = kept?.let { sourceTrack.filledFrom(it, UNKNOWN_ARTIST_NAME) } ?: sourceTrack
        val artistName = details.artistName.trim().ifEmpty { UNKNOWN_ARTIST_NAME }
        val artistId = upsertArtist(queries, artistName, session.nowEpochMs)
        val albumId = upsertAlbum(session, sourceTrack, artistName, kept) ?: kept?.album_id

        queries.upsertTrack(
            trackId,
            details.title,
            albumId,
            artistName,
            details.trackNumber?.toLong(),
            details.discNumber?.toLong(),
            details.durationMs,
            details.releaseYear?.toLong(),
            details.artworkUri,
            existing?.is_favorite ?: 0L,
            existing?.added_at ?: session.nowEpochMs,
        )
        queries.updateTrackIdentity(
            recording_mbid = TrackIdentityMatcher.normalizedRecordingMbid(details.recordingMbid),
            isrc = TrackIdentityMatcher.normalizedIsrc(details.isrc),
            match_key = TrackIdentityMatcher.matchKey(details.fingerprint()).orEmpty(),
            id = trackId,
        )
        queries.deleteTrackArtistsByTrackId(trackId)
        queries.upsertTrackArtist(trackId, artistId, 0L)
        if (kept == null || sourceTrack.genres.any(String::isNotBlank)) {
            replaceTrackGenres(queries, trackId, sourceTrack.genres)
        }
    }

    private fun fillJoinedTrack(
        queries: TimbreDatabaseQueries,
        sourceTrack: SourceTrack,
        trackId: String,
    ) {
        queries.fillMissingTrackFields(
            track_number = sourceTrack.trackNumber?.toLong(),
            disc_number = sourceTrack.discNumber?.toLong(),
            release_year = sourceTrack.releaseYear?.toLong(),
            artwork_uri = sourceTrack.artworkUri,
            recording_mbid =
                TrackIdentityMatcher.normalizedRecordingMbid(sourceTrack.recordingMbid),
            isrc = TrackIdentityMatcher.normalizedIsrc(sourceTrack.isrc),
            id = trackId,
        )
        addTrackGenres(queries, trackId, sourceTrack.genres)
    }

    private fun upsertAlbum(
        session: SyncSession,
        sourceTrack: SourceTrack,
        trackArtistName: String,
        kept: DbTrack?,
    ): String? {
        val title = sourceTrack.albumTitle?.trim()?.ifEmpty { null } ?: return null
        val albumArtistName =
            sourceTrack.albumArtistName?.trim()?.ifEmpty { null }
                ?: session.albums.artistNameOf(kept?.album_id, title)
                ?: trackArtistName
        val albumArtistId = upsertArtist(session.queries, albumArtistName, session.nowEpochMs)
        val albumId = "album:${slugify(albumArtistName)}:${slugify(title)}"
        session.albums.upsert(
            DbAlbum(
                id = albumId,
                title = title,
                artist_id = albumArtistId,
                artist_name = albumArtistName,
                release_year = sourceTrack.releaseYear?.toLong(),
                artwork_uri = sourceTrack.artworkUri?.ifBlank { null },
                updated_at = session.nowEpochMs,
            ),
            fallback = kept,
        )
        return albumId
    }

    private fun upsertArtist(
        queries: TimbreDatabaseQueries,
        name: String,
        nowEpochMs: Long,
    ): String {
        val artistId = "artist:${slugify(name)}"
        queries.upsertArtist(artistId, name, null, null, nowEpochMs)
        return artistId
    }

    private fun replaceTrackGenres(
        queries: TimbreDatabaseQueries,
        trackId: String,
        rawGenres: List<String>,
    ) {
        queries.deleteTrackGenresByTrackId(trackId)
        addTrackGenres(queries, trackId, rawGenres)
    }

    private fun addTrackGenres(
        queries: TimbreDatabaseQueries,
        trackId: String,
        rawGenres: List<String>,
    ) {
        rawGenres.asSequence().map(String::trim).filter(String::isNotEmpty).distinct().forEach {
            genre ->
            val genreId = "genre:${slugify(genre)}"
            queries.upsertGenre(genreId, genre, null, null)
            queries.upsertTrackGenre(trackId, genreId)
        }
    }

    private fun pruneStaleSourceEntries(
        session: SyncSession,
        sourceId: SourceId,
        scan: CatalogScan,
    ): Int {
        val queries = session.queries
        val scannedProviderTrackIds = scan.tracks.mapTo(HashSet(), SourceTrack::providerTrackId)
        queries
            .selectTrackSourcesBySourceId(sourceId.value)
            .executeAsList()
            .filter { source ->
                source.provider_track_id !in scannedProviderTrackIds &&
                    scan.coverage.covers(source.uri)
            }
            .forEach { staleSource -> queries.deleteTrackSourceById(staleSource.id) }
        val removedTrackCount = queries.deleteOrphanTracks().value.toInt()
        session.orphans.prune()
        return removedTrackCount
    }

    private fun slugify(value: String): String {
        val normalized =
            buildString(value.length) {
                    var isAfterSeparator = true
                    for (character in value.trim()) {
                        if (character.isLetterOrDigit()) {
                            append(character.lowercaseChar())
                            isAfterSeparator = false
                        } else if (!isAfterSeparator) {
                            append('-')
                            isAfterSeparator = true
                        }
                    }
                }
                .trimEnd('-')
        return normalized.ifEmpty { DEFAULT_SLUG }
    }
}

private fun syncScannedPlaylists(
    queries: TimbreDatabaseQueries,
    sourceId: SourceId,
    scan: CatalogScan,
    nowEpochMs: Long,
) {
    val trackIdByProviderId =
        queries.selectTrackSourcesBySourceId(sourceId.value).executeAsList().associate { row ->
            row.provider_track_id to row.track_id
        }
    val scannedPlaylistIds = mutableSetOf<String>()
    scan.playlists.forEach { playlist ->
        val resolvedTrackIds = playlist.trackProviderIds.mapNotNull(trackIdByProviderId::get)
        val cleanName = playlist.name.trim()
        if (cleanName.isNotEmpty() && resolvedTrackIds.isNotEmpty()) {
            val playlistId =
                "pl_src_${sourceId.value}_${playlist.providerPlaylistId.hashCode().toUInt()}"
            scannedPlaylistIds += playlistId
            importPlaylist(
                queries,
                PlaylistImport(playlistId, sourceId, cleanName, resolvedTrackIds),
                nowEpochMs,
            )
        }
    }
    if (scan.coverage !is ScanCoverage.AllExcept) {
        pruneMissingImportedPlaylists(queries, sourceId, scannedPlaylistIds)
    }
}

private class PlaylistImport(
    val playlistId: String,
    val sourceId: SourceId,
    val name: String,
    val trackIds: List<String>,
)

private fun importPlaylist(
    queries: TimbreDatabaseQueries,
    playlist: PlaylistImport,
    nowEpochMs: Long,
) {
    val playlistId = playlist.playlistId
    val importedRow = queries.selectImportedPlaylistById(playlistId).executeAsOneOrNull()
    val createdAt = queries.selectPlaylistCreatedAtById(playlistId).executeAsOneOrNull()
    when {
        importedRow?.is_detached == 1L -> return
        importedRow == null && createdAt != null -> return
        importedRow == null ->
            queries.upsertPlaylist(
                id = playlistId,
                name = playlist.name,
                description = null,
                artwork_uri = null,
                primary_genre = null,
                subgenre = null,
                is_smart = 0L,
                created_at = nowEpochMs,
                updated_at = nowEpochMs,
            )
        else ->
            queries.updatePlaylistMetadata(
                name = playlist.name,
                description = null,
                artwork_uri = null,
                primary_genre = null,
                subgenre = null,
                updated_at = nowEpochMs,
                id = playlistId,
            )
    }
    queries.insertImportedPlaylist(playlistId, playlist.sourceId.value)
    queries.deletePlaylistTracksByPlaylistId(playlistId)
    playlist.trackIds.forEachIndexed { index, trackId ->
        queries.insertPlaylistTrack(playlistId, trackId, index.toLong(), nowEpochMs)
    }
}

private fun pruneMissingImportedPlaylists(
    queries: TimbreDatabaseQueries,
    sourceId: SourceId,
    scannedPlaylistIds: Set<String>,
) {
    queries
        .selectImportedPlaylistsBySourceId(sourceId.value)
        .executeAsList()
        .filter { row -> row.is_detached == 0L && row.playlist_id !in scannedPlaylistIds }
        .forEach { row ->
            queries.deletePlaylistById(row.playlist_id)
            queries.deleteImportedPlaylistById(row.playlist_id)
        }
}
