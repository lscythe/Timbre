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

internal object TrackSplitter {
    fun split(
        queries: TimbreDatabaseQueries,
        trackId: String,
        newTrackId: String,
        sourceId: String,
    ) {
        queries.copyTrackRow(new_id = newTrackId, source_track_id = trackId)
        queries.copyTrackArtists(new_id = newTrackId, source_track_id = trackId)
        queries.copyTrackGenres(winner_id = newTrackId, loser_id = trackId)
        queries.moveTrackSourcesOfSource(
            new_id = newTrackId,
            track_id = trackId,
            source_id = sourceId,
        )
        queries.movePlayEventsOfSource(
            new_id = newTrackId,
            track_id = trackId,
            source_id = sourceId,
        )
        queries.moveQueueItemsOfSource(
            new_id = newTrackId,
            track_id = trackId,
            source_id = sourceId,
        )
        queries.moveDownloadsOfSource(new_id = newTrackId, track_id = trackId, source_id = sourceId)
        renumberSourcePriorities(queries, newTrackId)
        renumberSourcePriorities(queries, trackId)
    }

    private fun renumberSourcePriorities(queries: TimbreDatabaseQueries, trackId: String) {
        queries.selectTrackSourcesByTrackId(trackId).executeAsList().forEachIndexed { index, source
            ->
            queries.updateTrackSourcePriority(priority = index.toLong(), id = source.id)
        }
    }
}
