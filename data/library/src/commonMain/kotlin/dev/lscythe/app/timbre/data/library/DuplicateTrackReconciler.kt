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

import dev.lscythe.app.timbre.core.database.SelectReconcileCandidates
import dev.lscythe.app.timbre.core.database.TimbreDatabaseQueries
import dev.lscythe.app.timbre.domain.library.identity.TrackFingerprint
import dev.lscythe.app.timbre.domain.library.identity.TrackIdentityMatcher
import dev.lscythe.app.timbre.domain.library.identity.TrackMatch

internal object DuplicateTrackReconciler {
    private const val PINNED_TRACK_KIND = "PINNED_TRACK"

    fun reconcile(queries: TimbreDatabaseQueries): Int {
        val standalone = queries.selectTracksWithStandaloneSource().executeAsList().toSet()
        val candidates =
            queries.selectReconcileCandidates().executeAsList().filter { it.id !in standalone }
        val sourceIdsByTrack = candidates.associate { candidate ->
            candidate.id to
                queries.selectTrackSourcesByTrackId(candidate.id).executeAsList().mapTo(
                    mutableSetOf(),
                ) { source ->
                    source.source_id
                }
        }
        val absorbed = mutableSetOf<String>()
        candidates.forEachIndexed { index, winner ->
            if (winner.id in absorbed) return@forEachIndexed
            for (loser in candidates.drop(index + 1)) {
                val isMergeable =
                    loser.id !in absorbed &&
                        sourceIdsByTrack.getValue(winner.id).none {
                            it in sourceIdsByTrack.getValue(loser.id)
                        } &&
                        TrackIdentityMatcher.match(winner.fingerprint(), loser.fingerprint()) ==
                            TrackMatch.Same
                if (isMergeable) {
                    merge(queries, winnerId = winner.id, loserId = loser.id)
                    sourceIdsByTrack.getValue(winner.id).addAll(sourceIdsByTrack.getValue(loser.id))
                    absorbed += loser.id
                }
            }
        }
        if (absorbed.isNotEmpty()) {
            queries.deleteOrphanAlbums()
            queries.deleteOrphanArtists()
        }
        return absorbed.size
    }

    private fun merge(queries: TimbreDatabaseQueries, winnerId: String, loserId: String) {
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

    private fun SelectReconcileCandidates.fingerprint(): TrackFingerprint =
        TrackFingerprint(
            title = title,
            artistName = artist_display_name,
            albumTitle = album_title,
            durationMs = duration_ms,
            recordingMbid = recording_mbid,
            isrc = isrc,
        )
}
