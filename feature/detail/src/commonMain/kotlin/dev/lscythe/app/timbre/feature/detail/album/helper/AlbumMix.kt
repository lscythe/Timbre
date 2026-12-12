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

package dev.lscythe.app.timbre.feature.detail.album.helper

import dev.lscythe.app.timbre.core.model.ArtistId
import dev.lscythe.app.timbre.core.model.Track

internal fun buildAlbumMix(
    albumTracks: List<Track>,
    allTracks: List<Track>,
    artistId: ArtistId?,
): List<Track> {
    val albumTrackIds = albumTracks.map(Track::id).toSet()
    val albumGenres =
        albumTracks.flatMap { track -> track.genres.map { it.primaryGenre.lowercase() } }.toSet()
    val [related, unrelated] =
        allTracks
            .filterNot { track -> track.id in albumTrackIds }
            .partition { track ->
                artistId in track.artistIds ||
                    track.genres.any { it.primaryGenre.lowercase() in albumGenres }
            }
    return albumTracks.shuffled() + related.shuffled() + unrelated.shuffled()
}
