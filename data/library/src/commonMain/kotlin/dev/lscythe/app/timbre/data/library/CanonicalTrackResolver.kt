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

import dev.lscythe.app.timbre.core.database.SelectMergeCandidates
import dev.lscythe.app.timbre.core.database.TimbreDatabaseQueries
import dev.lscythe.app.timbre.core.database.Track_source
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.domain.library.identity.TrackFingerprint
import dev.lscythe.app.timbre.domain.library.identity.TrackIdentityMatcher
import dev.lscythe.app.timbre.domain.library.identity.TrackMatch
import dev.lscythe.app.timbre.extension.api.SourceTrack

internal sealed interface TrackPlacement {
    val trackId: String
    val sourcePriority: Long
    val isOwner: Boolean
    val hasDetailsToKeep: Boolean

    data class Create(override val trackId: String) : TrackPlacement {
        override val sourcePriority: Long = 0L
        override val isOwner: Boolean = true
        override val hasDetailsToKeep: Boolean = false
    }

    data class Join(
        override val trackId: String,
        override val sourcePriority: Long,
        override val isOwner: Boolean,
    ) : TrackPlacement {
        override val hasDetailsToKeep: Boolean = true
    }

    data class Resync(
        override val trackId: String,
        override val sourcePriority: Long,
        override val isOwner: Boolean,
        override val hasDetailsToKeep: Boolean,
    ) : TrackPlacement
}

internal class CanonicalTrackResolver(
    private val queries: TimbreDatabaseQueries,
    providerOrder: List<SourceId>,
) {
    private val ranks = providerOrder.withIndex().associate { (index, id) -> id.value to index }
    private val ownerFirst =
        compareBy<Track_source> { rankOf(it.source_id) }.thenBy { it.priority }.thenBy { it.id }

    fun resolve(sourceId: SourceId, sourceTrack: SourceTrack): TrackPlacement {
        val known =
            queries
                .selectTrackSourceByProvider(sourceId.value, sourceTrack.providerTrackId)
                .executeAsOneOrNull()
        if (known != null) {
            return resync(known)
        }
        val targetTrackId =
            linkedTrackId(sourceId, sourceTrack) ?: matchingTrackId(sourceId, sourceTrack)
        return if (targetTrackId != null) {
            join(targetTrackId, sourceId)
        } else {
            placeNew(sourceId, sourceTrack)
        }
    }

    private fun resync(known: Track_source): TrackPlacement {
        val sources = queries.selectTrackSourcesByTrackId(known.track_id).executeAsList()
        return TrackPlacement.Resync(
            trackId = known.track_id,
            sourcePriority = known.priority,
            isOwner = sources.minWith(ownerFirst).id == known.id,
            hasDetailsToKeep = ranks.isNotEmpty() && sources.size > 1,
        )
    }

    private fun join(trackId: String, sourceId: SourceId): TrackPlacement =
        TrackPlacement.Join(
            trackId = trackId,
            sourcePriority = nextPriority(trackId),
            isOwner = outranksAll(sourceId, trackId),
        )

    private fun outranksAll(sourceId: SourceId, trackId: String): Boolean {
        val rank = ranks[sourceId.value] ?: return false
        return queries.selectTrackSourcesByTrackId(trackId).executeAsList().all {
            rank < rankOf(it.source_id)
        }
    }

    private fun rankOf(sourceId: String): Int = ranks[sourceId] ?: Int.MAX_VALUE

    private fun linkedTrackId(sourceId: SourceId, sourceTrack: SourceTrack): String? =
        queries
            .selectTrackLink(sourceId.value, sourceTrack.providerTrackId)
            .executeAsOneOrNull()
            ?.track_id
            ?.takeIf { trackId -> queries.selectTrackById(trackId).executeAsOneOrNull() != null }

    private fun matchingTrackId(sourceId: SourceId, sourceTrack: SourceTrack): String? {
        if (isPinnedStandalone(sourceId, sourceTrack)) return null
        val fingerprint = sourceTrack.fingerprint()
        val candidates =
            queries
                .selectMergeCandidates(
                    recording_mbid =
                        TrackIdentityMatcher.normalizedRecordingMbid(sourceTrack.recordingMbid),
                    isrc = TrackIdentityMatcher.normalizedIsrc(sourceTrack.isrc),
                    match_key = TrackIdentityMatcher.matchKey(fingerprint),
                )
                .executeAsList()
        return candidates
            .sortedBy(SelectMergeCandidates::id)
            .firstOrNull { candidate ->
                TrackIdentityMatcher.match(fingerprint, candidate.fingerprint()) ==
                    TrackMatch.Same && !hasSiblingInSource(candidate.id, sourceId, sourceTrack)
            }
            ?.id
    }

    private fun isPinnedStandalone(sourceId: SourceId, sourceTrack: SourceTrack): Boolean =
        queries.selectTrackLink(sourceId.value, sourceTrack.providerTrackId).executeAsOneOrNull() !=
            null

    private fun hasSiblingInSource(
        trackId: String,
        sourceId: SourceId,
        sourceTrack: SourceTrack,
    ): Boolean =
        queries
            .countOtherProvidersInSource(trackId, sourceId.value, sourceTrack.providerTrackId)
            .executeAsOne() > 0L

    private fun nextPriority(trackId: String): Long =
        queries.selectNextTrackSourcePriority(trackId).executeAsOne()

    private fun placeNew(sourceId: SourceId, sourceTrack: SourceTrack): TrackPlacement {
        val baseId = SourceTrackIds.forSourceTrack(sourceId.value, sourceTrack.providerTrackId)
        val trackId =
            if (
                isPinnedStandalone(sourceId, sourceTrack) && SourceTrackIds.isTaken(queries, baseId)
            ) {
                SourceTrackIds.standalone(baseId)
            } else {
                baseId
            }
        return if (SourceTrackIds.isTaken(queries, trackId)) {
            join(trackId, sourceId)
        } else {
            TrackPlacement.Create(trackId)
        }
    }
}

internal fun SourceTrack.fingerprint(): TrackFingerprint =
    TrackFingerprint(
        title = title,
        artistName = artistName,
        albumTitle = albumTitle,
        durationMs = durationMs,
        recordingMbid = recordingMbid,
        isrc = isrc,
    )

private fun SelectMergeCandidates.fingerprint(): TrackFingerprint =
    TrackFingerprint(
        title = title,
        artistName = artist_display_name,
        albumTitle = album_title,
        durationMs = duration_ms,
        recordingMbid = recording_mbid,
        isrc = isrc,
    )
