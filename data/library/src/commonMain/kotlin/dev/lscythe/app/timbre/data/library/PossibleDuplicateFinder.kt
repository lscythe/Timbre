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

import dev.lscythe.app.timbre.core.database.SelectDuplicateCandidates
import dev.lscythe.app.timbre.core.database.Track_distinct_pair
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.domain.library.PossibleDuplicate
import dev.lscythe.app.timbre.domain.library.identity.TrackFingerprint
import dev.lscythe.app.timbre.domain.library.identity.TrackIdentityMatcher
import dev.lscythe.app.timbre.domain.library.identity.TrackMatch

internal fun orderedTrackPair(first: String, second: String): Pair<String, String> =
    if (first <= second) first to second else second to first

internal object PossibleDuplicateFinder {
    fun find(
        tracks: List<Track>,
        candidates: List<SelectDuplicateCandidates>,
        dismissedPairs: List<Track_distinct_pair>,
    ): List<PossibleDuplicate> {
        val tracksById = tracks.associateBy { track -> track.id.value }
        val dismissed =
            dismissedPairs.mapTo(HashSet()) { pair -> pair.first_track_id to pair.second_track_id }
        return candidates
            .filter { candidate -> candidate.id in tracksById }
            .groupBy(SelectDuplicateCandidates::match_key)
            .values
            .asSequence()
            .flatMap(::pairsOf)
            .filter { (first, second) -> orderedTrackPair(first.id, second.id) !in dismissed }
            .mapNotNull { (first, second) -> toPossibleDuplicate(first, second, tracksById) }
            .sortedWith(
                compareByDescending<PossibleDuplicate> { it.confidence }
                    .thenBy { it.first.title }
                    .thenBy { it.second.title },
            )
            .toList()
    }

    private fun pairsOf(group: List<SelectDuplicateCandidates>) =
        group.indices.flatMap { index ->
            group.drop(index + 1).map { other -> group[index] to other }
        }

    private fun toPossibleDuplicate(
        first: SelectDuplicateCandidates,
        second: SelectDuplicateCandidates,
        tracksById: Map<String, Track>,
    ): PossibleDuplicate? {
        val match = TrackIdentityMatcher.match(first.fingerprint(), second.fingerprint())
        val firstTrack = tracksById.getValue(first.id)
        val secondTrack = tracksById.getValue(second.id)
        return if (
            match is TrackMatch.PossibleDuplicate &&
                TrackIdentityMatcher.isPossibleDuplicate(match) &&
                !firstTrack.sharesSourceWith(secondTrack)
        ) {
            PossibleDuplicate(firstTrack, secondTrack, match.confidence)
        } else {
            null
        }
    }

    private fun Track.sharesSourceWith(other: Track): Boolean {
        val otherSourceIds = other.sources.mapTo(HashSet()) { source -> source.sourceId }
        return sources.any { source -> source.sourceId in otherSourceIds }
    }

    private fun SelectDuplicateCandidates.fingerprint(): TrackFingerprint =
        TrackFingerprint(
            title = title,
            artistName = artist_display_name,
            albumTitle = album_title,
            durationMs = duration_ms,
            recordingMbid = recording_mbid,
            isrc = isrc,
        )
}
