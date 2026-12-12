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

package dev.lscythe.app.timbre.feature.player.queue

import androidx.compose.runtime.Immutable
import dev.lscythe.app.timbre.core.model.PlaybackOrigin
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.model.TrackId
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList

private const val MAX_AUTOPLAY_SUGGESTIONS = 8
private const val SCORE_PRIMARY_MATCH = 3
private const val SCORE_SECONDARY_MATCH = 2

enum class AutoplayMood(val label: String, val caption: String, val originReason: String) {
    ALL("ALL", "A bit of everything", "Same mood"),
    SAME_MOOD("SAME MOOD", "Close to this vibe", "Same mood"),
    NEXT_DOOR("NEXT DOOR", "Adjacent artists & styles", "Next door"),
    GO_FAR("GO FAR", "Fresh discoveries", "Go far"),
}

@Immutable
data class AutoplayTrackUi(
    val trackId: TrackId,
    val title: String,
    val artistDisplayName: String,
    val artworkUri: String?,
    val glyphSeed: String,
)

@Immutable
sealed interface QueueSheetAction {
    data class Select(val index: Int) : QueueSheetAction

    data class Remove(val index: Int) : QueueSheetAction

    data class Move(val fromIndex: Int, val toIndex: Int) : QueueSheetAction

    data class SelectMood(val mood: AutoplayMood) : QueueSheetAction

    data class SetAutoplayEnabled(val isEnabled: Boolean) : QueueSheetAction

    data class AddAutoplay(val trackId: TrackId) : QueueSheetAction

    data class PlayAutoplay(val trackId: TrackId) : QueueSheetAction
}

internal fun formatNextFromHeader(origin: PlaybackOrigin, upcomingCount: Int): String {
    val sourceName =
        when (origin) {
            is PlaybackOrigin.Playlist -> origin.name.trim().uppercase()
            is PlaybackOrigin.Album -> origin.title.trim().uppercase()
            is PlaybackOrigin.Artist -> origin.name.trim().uppercase()
            PlaybackOrigin.LibrarySongs -> "YOUR LIBRARY"
            PlaybackOrigin.LikedSongs -> "LIKED SONGS"
            PlaybackOrigin.QuickPicks -> "QUICK PICKS"
            is PlaybackOrigin.Search -> "\"${origin.query.trim().uppercase()}\""
            is PlaybackOrigin.Autoplay -> origin.reason.trim().uppercase()
        }
    return "NEXT FROM $sourceName · $upcomingCount"
}

internal fun rankAutoplayTracks(
    allTracks: List<Track>,
    currentTrack: Track?,
    excludedIds: Set<TrackId>,
    mood: AutoplayMood,
): List<Track> {
    if (allTracks.isEmpty()) return emptyList()
    val candidates = allTracks.filterNot { track -> track.id in excludedIds }
    if (candidates.isEmpty()) return emptyList()

    val ranked =
        when (mood) {
            AutoplayMood.ALL -> candidates
            AutoplayMood.SAME_MOOD -> rankSameMood(candidates, currentTrack)
            AutoplayMood.NEXT_DOOR -> rankNextDoor(candidates, currentTrack)
            AutoplayMood.GO_FAR -> rankGoFar(candidates, currentTrack)
        }
    return ranked.take(MAX_AUTOPLAY_SUGGESTIONS)
}

internal fun buildAutoplaySuggestions(
    allTracks: List<Track>,
    currentTrack: Track?,
    excludedIds: Set<TrackId>,
    mood: AutoplayMood,
): ImmutableList<AutoplayTrackUi> =
    rankAutoplayTracks(allTracks, currentTrack, excludedIds, mood).toAutoplayTrackUiList()

internal fun List<Track>.toAutoplayTrackUiList(): ImmutableList<AutoplayTrackUi> = map { track ->
    AutoplayTrackUi(
        trackId = track.id,
        title = track.title,
        artistDisplayName = track.artistDisplayName,
        artworkUri = track.artworkUri,
        glyphSeed = track.title.ifBlank { track.albumTitle.orEmpty() },
    )
}
    .toImmutableList()

private fun rankSameMood(candidates: List<Track>, currentTrack: Track?): List<Track> {
    if (currentTrack == null) return candidates
    val currentGenres = currentTrack.genres.map { it.primaryGenre.lowercase() }.toSet()
    return candidates.sortedByDescending { track ->
        var score = 0
        if (track.albumId != null && track.albumId == currentTrack.albumId) {
            score += SCORE_PRIMARY_MATCH
        }
        if (track.artistDisplayName.equals(currentTrack.artistDisplayName, ignoreCase = true)) {
            score += SCORE_SECONDARY_MATCH
        }
        val hasSharedGenre = track.genres.any { it.primaryGenre.lowercase() in currentGenres }
        if (hasSharedGenre) score += SCORE_SECONDARY_MATCH
        score
    }
}

private fun rankNextDoor(candidates: List<Track>, currentTrack: Track?): List<Track> {
    if (currentTrack == null) return candidates
    val currentGenres = currentTrack.genres.map { it.primaryGenre.lowercase() }.toSet()
    return candidates.sortedByDescending { track ->
        var score = 0
        val isDifferentAlbum = track.albumId != currentTrack.albumId
        val isSameArtist =
            track.artistDisplayName.equals(currentTrack.artistDisplayName, ignoreCase = true)
        val hasSharedGenre = track.genres.any { it.primaryGenre.lowercase() in currentGenres }
        if (isDifferentAlbum && hasSharedGenre) score += SCORE_PRIMARY_MATCH
        if (isDifferentAlbum && !isSameArtist) score += SCORE_SECONDARY_MATCH
        score
    }
}

private fun rankGoFar(candidates: List<Track>, currentTrack: Track?): List<Track> {
    if (currentTrack == null) return candidates.reversed()
    val currentGenres = currentTrack.genres.map { it.primaryGenre.lowercase() }.toSet()
    return candidates.sortedByDescending { track ->
        var score = 0
        if (!track.artistDisplayName.equals(currentTrack.artistDisplayName, ignoreCase = true)) {
            score += 2
        }
        if (track.albumId != currentTrack.albumId) score += 1
        if (track.genres.none { it.primaryGenre.lowercase() in currentGenres }) score += 2
        score
    }
}
