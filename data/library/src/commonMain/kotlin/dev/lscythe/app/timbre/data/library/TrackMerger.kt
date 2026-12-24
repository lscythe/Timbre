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
import dev.lscythe.app.timbre.domain.library.identity.TrackFingerprint
import dev.lscythe.app.timbre.domain.library.identity.TrackIdentityMatcher

internal object TrackMerger {
    private const val PINNED_TRACK_KIND = "PINNED_TRACK"

    fun merge(
        queries: TimbreDatabaseQueries,
        ranking: SourceRanking,
        winnerId: String,
        loserId: String,
    ) {
        if (bestRank(queries, ranking, loserId) < bestRank(queries, ranking, winnerId)) {
            adoptDetails(
                queries = queries,
                winner = queries.selectTrackById(winnerId).executeAsOne(),
                loser = queries.selectTrackById(loserId).executeAsOne(),
            )
        }
        queries.repointTrackSources(
            winner_id = winnerId,
            priority_offset = queries.selectNextTrackSourcePriority(winnerId).executeAsOne(),
            loser_id = loserId,
        )
        queries.repointPlayEvents(winner_id = winnerId, loser_id = loserId)
        queries.deletePlaylistEntriesAlsoHoldingTrack(loser_id = loserId, winner_id = winnerId)
        queries.repointPlaylistEntries(winner_id = winnerId, loser_id = loserId)
        queries.repointQueueItems(winner_id = winnerId, loser_id = loserId)
        queries.repointSavedItem(winner_id = winnerId, kind = PINNED_TRACK_KIND, loser_id = loserId)
        queries.deleteSavedItem(kind = PINNED_TRACK_KIND, item_id = loserId)
        queries.repointDownloads(winner_id = winnerId, loser_id = loserId)
        queries.repointTrackLinks(winner_id = winnerId, loser_id = loserId)
        queries.copyTrackGenres(winner_id = winnerId, loser_id = loserId)
        queries.absorbTrackFields(loser_id = loserId, winner_id = winnerId)
        queries.deleteTrackById(loserId)
    }

    private fun bestRank(
        queries: TimbreDatabaseQueries,
        ranking: SourceRanking,
        trackId: String,
    ): Int =
        queries.selectTrackSourcesByTrackId(trackId).executeAsList().minOfOrNull {
            ranking.rankOf(it.source_id)
        } ?: Int.MAX_VALUE

    private fun adoptDetails(queries: TimbreDatabaseQueries, winner: DbTrack, loser: DbTrack) {
        val title = loser.title.ifBlank { winner.title }
        val hasArtist = loser.artist_display_name != CatalogSyncWriter.UNKNOWN_ARTIST_NAME
        val artistName = if (hasArtist) loser.artist_display_name else winner.artist_display_name
        val fingerprint =
            TrackFingerprint(
                title = title,
                artistName = artistName,
                albumTitle = null,
                durationMs = 0L,
            )
        queries.upsertTrack(
            winner.id,
            title,
            adoptAlbum(queries, winner, loser),
            artistName,
            loser.track_number ?: winner.track_number,
            loser.disc_number ?: winner.disc_number,
            loser.duration_ms.takeIf { it > 0L } ?: winner.duration_ms,
            loser.release_year ?: winner.release_year,
            loser.artwork_uri ?: winner.artwork_uri,
            winner.is_favorite,
            winner.added_at,
        )
        queries.updateTrackIdentity(
            recording_mbid = loser.recording_mbid ?: winner.recording_mbid,
            isrc = loser.isrc ?: winner.isrc,
            match_key = TrackIdentityMatcher.matchKey(fingerprint).orEmpty(),
            id = winner.id,
        )
        if (hasArtist) {
            queries.deleteTrackArtistsByTrackId(winner.id)
            queries.copyTrackArtists(new_id = winner.id, source_track_id = loser.id)
        }
    }

    private fun adoptAlbum(
        queries: TimbreDatabaseQueries,
        winner: DbTrack,
        loser: DbTrack,
    ): String? {
        val loserAlbum = albumOf(queries, loser) ?: return winner.album_id
        val winnerAlbum = albumOf(queries, winner)
        val isSameAlbum =
            loserAlbum.title.equals(winnerAlbum?.title, ignoreCase = true) &&
                loserAlbum.artist_name == loser.artist_display_name
        if (isSameAlbum) return winner.album_id
        AlbumRows(queries, isPreloaded = false).upsert(loserAlbum, fallback = winner)
        return loserAlbum.id
    }

    private fun albumOf(queries: TimbreDatabaseQueries, track: DbTrack): DbAlbum? =
        track.album_id?.let { queries.selectAlbumById(it).executeAsOneOrNull() }
}
