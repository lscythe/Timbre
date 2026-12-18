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
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.domain.library.identity.TrackFingerprint
import dev.lscythe.app.timbre.domain.library.identity.TrackIdentityMatcher
import dev.lscythe.app.timbre.domain.library.identity.TrackMatch
import dev.lscythe.app.timbre.extension.api.SourceTrack

internal sealed interface TrackPlacement {
    val trackId: String
    val sourcePriority: Long

    data class Create(override val trackId: String) : TrackPlacement {
        override val sourcePriority: Long = 0L
    }

    data class Join(override val trackId: String, override val sourcePriority: Long) :
        TrackPlacement

    data class Resync(
        override val trackId: String,
        override val sourcePriority: Long,
        val isOwner: Boolean,
    ) : TrackPlacement
}

internal class CanonicalTrackResolver(private val queries: TimbreDatabaseQueries) {
    fun resolve(sourceId: SourceId, sourceTrack: SourceTrack): TrackPlacement {
        val known =
            queries
                .selectTrackSourceByProvider(sourceId.value, sourceTrack.providerTrackId)
                .executeAsOneOrNull()
        if (known != null) {
            val owner = queries.selectLowestPriorityTrackSource(known.track_id).executeAsOne()
            return TrackPlacement.Resync(known.track_id, known.priority, owner.id == known.id)
        }
        val targetTrackId =
            linkedTrackId(sourceId, sourceTrack) ?: matchingTrackId(sourceId, sourceTrack)
        return if (targetTrackId != null) {
            TrackPlacement.Join(targetTrackId, nextPriority(targetTrackId))
        } else {
            placeNew(sourceId, sourceTrack)
        }
    }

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
            TrackPlacement.Join(trackId, nextPriority(trackId))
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
