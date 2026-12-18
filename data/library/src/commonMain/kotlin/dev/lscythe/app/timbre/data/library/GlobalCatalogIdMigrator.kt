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

internal object GlobalCatalogIdMigrator {
    private const val ARTIST_MARKER = ":artist:"
    private const val ALBUM_MARKER = ":album:"
    private const val ARTIST_KIND = "ARTIST"
    private const val ALBUM_KIND = "ALBUM"

    fun migrate(queries: TimbreDatabaseQueries) {
        queries.selectLegacyArtistIds().executeAsList().forEach { legacyId ->
            migrateArtist(queries, legacyId, globalArtistId(legacyId))
        }
        queries.selectLegacyAlbumIds().executeAsList().forEach { legacyId ->
            migrateAlbum(queries, legacyId, globalAlbumId(legacyId))
        }
    }

    private fun globalArtistId(legacyId: String): String =
        "artist:${legacyId.substringAfterLast(ARTIST_MARKER)}"

    private fun globalAlbumId(legacyId: String): String =
        "album:${legacyId.substringAfterLast(ALBUM_MARKER)}"

    private fun migrateArtist(
        queries: TimbreDatabaseQueries,
        legacyId: String,
        globalId: String,
    ) {
        queries.copyArtistIfMissing(global_id = globalId, legacy_id = legacyId)
        queries.copyTrackArtistsToArtist(global_id = globalId, legacy_id = legacyId)
        queries.deleteTrackArtistsByArtistId(legacyId)
        queries.repointAlbumArtist(global_id = globalId, legacy_id = legacyId)
        repointSavedItem(queries, ARTIST_KIND, legacyId, globalId)
        queries.deleteArtistById(legacyId)
    }

    private fun migrateAlbum(
        queries: TimbreDatabaseQueries,
        legacyId: String,
        globalId: String,
    ) {
        queries.copyAlbumIfMissing(global_id = globalId, legacy_id = legacyId)
        queries.repointTrackAlbum(global_id = globalId, legacy_id = legacyId)
        repointSavedItem(queries, ALBUM_KIND, legacyId, globalId)
        queries.deleteAlbumById(legacyId)
    }

    private fun repointSavedItem(
        queries: TimbreDatabaseQueries,
        kind: String,
        legacyId: String,
        globalId: String,
    ) {
        queries.repointSavedItem(winner_id = globalId, kind = kind, loser_id = legacyId)
        queries.deleteSavedItem(kind, legacyId)
    }
}
