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

package dev.lscythe.app.timbre.domain.playback

import dev.lscythe.app.timbre.core.model.PlaybackOrigin
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.domain.library.LibraryRepository
import kotlinx.coroutines.flow.first

private const val TRACK_MIX_LIMIT = 25

class StartTrackMixUseCase(
    private val libraryRepository: LibraryRepository,
    private val playbackController: PlaybackController,
) {
    suspend operator fun invoke(seedTrackId: TrackId): Track? {
        val allTracks = libraryRepository.observeTracks().first()
        val seed = allTracks.firstOrNull { track -> track.id == seedTrackId } ?: return null
        playbackController.playQueue(
            tracks = buildTrackMix(seed, allTracks),
            startIndex = 0,
            origin = PlaybackOrigin.Autoplay(reason = "${seed.title} mix"),
        )
        return seed
    }
}

internal fun buildTrackMix(seed: Track, allTracks: List<Track>): List<Track> {
    val seedGenres = seed.genres.map { it.primaryGenre.lowercase() }.toSet()
    val seedArtists = seed.artistIds.toSet()
    val others = allTracks.filterNot { it.id == seed.id }
    val related =
        others
            .filter { candidate ->
                candidate.artistIds.any { it in seedArtists } ||
                    candidate.genres.any { it.primaryGenre.lowercase() in seedGenres }
            }
            .shuffled()
    val relatedIds = related.map(Track::id).toSet()
    val fallback = others.filterNot { it.id in relatedIds }.shuffled()
    return (listOf(seed) + related + fallback).take(TRACK_MIX_LIMIT)
}
