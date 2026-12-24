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
import dev.lscythe.app.timbre.extension.api.SourceTrack

internal class SyncSession(
    val queries: TimbreDatabaseQueries,
    providerOrder: List<SourceId>,
    val nowEpochMs: Long,
) {
    val ranking = SourceRanking(queries, providerOrder)
    val orphans = OrphanPruner(queries)
    val resolver = CanonicalTrackResolver(queries, ranking)
    val albums = AlbumRows(queries, isPreloaded = !ranking.isDefault)
}

internal class AlbumRows(private val queries: TimbreDatabaseQueries, isPreloaded: Boolean) {
    private val rows: MutableMap<String, DbAlbum> =
        if (isPreloaded) {
            queries.selectAllAlbums().executeAsList().associateByTo(HashMap(), DbAlbum::id)
        } else {
            HashMap()
        }

    fun artistNameOf(albumId: String?, title: String): String? =
        rows[albumId]?.takeIf { it.title.equals(title, ignoreCase = true) }?.artist_name

    fun upsert(album: DbAlbum, fallback: DbTrack?) {
        val known = rows[album.id]
        val filled =
            album.copy(
                release_year = album.release_year ?: known?.release_year ?: fallback?.release_year,
                artwork_uri = album.artwork_uri ?: known?.artwork_uri ?: fallback?.artwork_uri,
            )
        queries.upsertAlbum(
            filled.id,
            filled.title,
            filled.artist_id,
            filled.artist_name,
            filled.release_year,
            filled.artwork_uri,
            filled.updated_at,
        )
        rows[filled.id] = filled
    }
}

internal fun SourceTrack.filledFrom(existing: DbTrack, unknownArtistName: String): SourceTrack =
    copy(
        title = title.ifBlank { existing.title },
        artistName =
            artistName.ifBlank {
                existing.artist_display_name.takeUnless { it == unknownArtistName }.orEmpty()
            },
        trackNumber = trackNumber ?: existing.track_number?.toInt(),
        discNumber = discNumber ?: existing.disc_number?.toInt(),
        durationMs = durationMs.takeIf { it > 0L } ?: existing.duration_ms,
        releaseYear = releaseYear ?: existing.release_year?.toInt(),
        artworkUri = artworkUri?.ifBlank { null } ?: existing.artwork_uri,
        recordingMbid = recordingMbid?.ifBlank { null } ?: existing.recording_mbid,
        isrc = isrc?.ifBlank { null } ?: existing.isrc,
    )
