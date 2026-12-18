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

internal object TrackMerger {
    private const val PINNED_TRACK_KIND = "PINNED_TRACK"

    fun merge(queries: TimbreDatabaseQueries, winnerId: String, loserId: String) {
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
}
