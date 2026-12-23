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

import dev.lscythe.app.timbre.core.database.SelectPlacementByProvider as Placement
import dev.lscythe.app.timbre.core.database.TimbreDatabaseQueries

internal class OrphanPruner(private val queries: TimbreDatabaseQueries) {
    private val savedAlbumMembers =
        queries.selectSavedAlbumTrackSources().executeAsList().groupBy({ it.item_id }) {
            Member(it.source_id, it.provider_track_id)
        }

    private val savedArtistMembers =
        queries.selectSavedArtistTrackSources().executeAsList().groupBy({ it.item_id }) {
            Member(it.source_id, it.provider_track_id, it.is_album_artist == 1L)
        }

    fun prune() {
        queries.selectOrphanSavedAlbumIds().executeAsList().forEach { albumId ->
            repoint(ALBUM_KIND, albumId, savedAlbumMembers[albumId]) { album_id }
        }
        queries.selectOrphanSavedArtistIds().executeAsList().forEach { artistId ->
            repoint(ARTIST_KIND, artistId, savedArtistMembers[artistId]) { member ->
                if (member.isAlbumArtist) album_artist_id else track_artist_id
            }
        }
        queries.deleteOrphanAlbums()
        queries.deleteOrphanArtists()
    }

    private fun repoint(
        kind: String,
        orphanId: String,
        members: List<Member>?,
        target: Placement.(Member) -> String?,
    ) {
        val winnerId =
            members
                .orEmpty()
                .mapNotNull { member -> placementOf(member)?.target(member) }
                .groupingBy { it }
                .eachCount()
                .maxByOrNull { it.value }
                ?.key ?: return
        queries.repointSavedItem(winner_id = winnerId, kind = kind, loser_id = orphanId)
        queries.deleteSavedItem(kind = kind, item_id = orphanId)
    }

    private fun placementOf(member: Member): Placement? =
        queries
            .selectPlacementByProvider(member.sourceId, member.providerTrackId)
            .executeAsOneOrNull()

    private data class Member(
        val sourceId: String,
        val providerTrackId: String,
        val isAlbumArtist: Boolean = false,
    )

    private companion object {
        const val ALBUM_KIND = "ALBUM"
        const val ARTIST_KIND = "ARTIST"
    }
}
