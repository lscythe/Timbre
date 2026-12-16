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

import dev.lscythe.app.timbre.core.database.TimbreDatabaseQueries
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.domain.library.SyncSummary
import dev.lscythe.app.timbre.extension.api.CatalogScan
import dev.lscythe.app.timbre.extension.api.ScanCoverage
import dev.lscythe.app.timbre.extension.api.SourceTrack

internal object CatalogSyncWriter {
    private const val DEFAULT_SLUG = "unknown"
    private const val UNKNOWN_ARTIST_NAME = "Unknown Artist"
    private const val EMPTY_JSON_ARRAY = "[]"

    fun persistCatalogSyncUnlessEmptied(
        queries: TimbreDatabaseQueries,
        sourceId: SourceId,
        scan: CatalogScan,
        nowEpochMs: Long,
    ): SyncSummary? {
        val isErasingKnownCatalog =
            scan.tracks.isEmpty() &&
                scan.coverage == ScanCoverage.Complete &&
                queries.selectTrackSourcesBySourceId(sourceId.value).executeAsList().isNotEmpty()
        return if (isErasingKnownCatalog) {
            null
        } else {
            persistCatalogSync(queries, sourceId, scan, nowEpochMs)
        }
    }

    fun persistCatalogSync(
        queries: TimbreDatabaseQueries,
        sourceId: SourceId,
        scan: CatalogScan,
        nowEpochMs: Long,
    ): SyncSummary = queries.transactionWithResult {
        val addedCount =
            scan.tracks.count { sourceTrack ->
                upsertScannedTrack(queries, sourceId, sourceTrack, nowEpochMs)
            }
        val removedCount = pruneStaleSourceEntries(queries, sourceId, scan)
        queries.clearTrackFts()
        queries.rebuildTrackFts()

        SyncSummary(
            scannedCount = scan.tracks.size,
            addedCount = addedCount,
            removedCount = removedCount,
        )
    }

    private fun upsertScannedTrack(
        queries: TimbreDatabaseQueries,
        sourceId: SourceId,
        sourceTrack: SourceTrack,
        nowEpochMs: Long,
    ): Boolean {
        val artistName = sourceTrack.artistName.trim().ifEmpty { UNKNOWN_ARTIST_NAME }
        val artistId = upsertArtist(queries, sourceId, artistName, nowEpochMs)

        val albumId = upsertAlbum(queries, sourceId, sourceTrack, artistName, nowEpochMs)
        val trackId = "${sourceId.value}:track:${sourceTrack.providerTrackId}"

        val existing = queries.selectTrackById(trackId).executeAsOneOrNull()
        queries.upsertTrack(
            trackId,
            sourceTrack.title,
            albumId,
            artistName,
            sourceTrack.trackNumber?.toLong(),
            sourceTrack.discNumber?.toLong(),
            sourceTrack.durationMs,
            sourceTrack.releaseYear?.toLong(),
            sourceTrack.artworkUri,
            existing?.is_favorite ?: 0L,
            existing?.added_at ?: nowEpochMs,
        )
        queries.deleteTrackArtistsByTrackId(trackId)
        queries.upsertTrackArtist(trackId, artistId, 0L)
        queries.upsertTrackSource(
            "${sourceId.value}:${sourceTrack.providerTrackId}",
            trackId,
            sourceId.value,
            sourceTrack.providerTrackId,
            sourceTrack.uri ?: sourceTrack.providerTrackId,
            sourceTrack.mimeType,
            EMPTY_JSON_ARRAY,
            0L,
        )
        replaceTrackGenres(queries, trackId, sourceTrack.genres)
        return existing == null
    }

    private fun upsertAlbum(
        queries: TimbreDatabaseQueries,
        sourceId: SourceId,
        sourceTrack: SourceTrack,
        trackArtistName: String,
        nowEpochMs: Long,
    ): String? {
        val title = sourceTrack.albumTitle?.trim()?.ifEmpty { null } ?: return null
        val albumArtistName =
            sourceTrack.albumArtistName?.trim()?.ifEmpty { null } ?: trackArtistName
        val albumArtistId = upsertArtist(queries, sourceId, albumArtistName, nowEpochMs)
        val albumId = "${sourceId.value}:album:${slugify(albumArtistName)}:${slugify(title)}"
        queries.upsertAlbum(
            albumId,
            title,
            albumArtistId,
            albumArtistName,
            sourceTrack.releaseYear?.toLong(),
            sourceTrack.artworkUri,
            nowEpochMs,
        )
        return albumId
    }

    private fun upsertArtist(
        queries: TimbreDatabaseQueries,
        sourceId: SourceId,
        name: String,
        nowEpochMs: Long,
    ): String {
        val artistId = "${sourceId.value}:artist:${slugify(name)}"
        queries.upsertArtist(artistId, name, null, null, nowEpochMs)
        return artistId
    }

    private fun replaceTrackGenres(
        queries: TimbreDatabaseQueries,
        trackId: String,
        rawGenres: List<String>,
    ) {
        queries.deleteTrackGenresByTrackId(trackId)
        rawGenres.asSequence().map(String::trim).filter(String::isNotEmpty).distinct().forEach {
            genre ->
            val genreId = "genre:${slugify(genre)}"
            queries.upsertGenre(genreId, genre, null, null)
            queries.upsertTrackGenre(trackId, genreId)
        }
    }

    private fun pruneStaleSourceEntries(
        queries: TimbreDatabaseQueries,
        sourceId: SourceId,
        scan: CatalogScan,
    ): Int {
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
        queries.deleteOrphanAlbums()
        queries.deleteOrphanArtists()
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
