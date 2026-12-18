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
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.common_origin_autoplay_same_mood
import dev.lscythe.app.timbre.core.i18n.common_origin_quick_picks
import dev.lscythe.app.timbre.core.i18n.home_daily_mix_card_title
import dev.lscythe.app.timbre.core.i18n.player_autoplay_mood_all
import dev.lscythe.app.timbre.core.i18n.player_autoplay_mood_all_caption
import dev.lscythe.app.timbre.core.i18n.player_autoplay_mood_go_far
import dev.lscythe.app.timbre.core.i18n.player_autoplay_mood_go_far_caption
import dev.lscythe.app.timbre.core.i18n.player_autoplay_mood_next_door
import dev.lscythe.app.timbre.core.i18n.player_autoplay_mood_next_door_caption
import dev.lscythe.app.timbre.core.i18n.player_autoplay_mood_same_mood_caption
import dev.lscythe.app.timbre.core.i18n.player_queue_next_from
import dev.lscythe.app.timbre.core.i18n.player_queue_origin_library
import dev.lscythe.app.timbre.core.i18n.player_queue_origin_liked_songs
import dev.lscythe.app.timbre.core.i18n.player_queue_origin_search
import dev.lscythe.app.timbre.core.model.PlaybackOrigin
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.model.isDailyMix
import dev.lscythe.app.timbre.core.ui.model.dailyMixNumber
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import org.jetbrains.compose.resources.StringResource

private const val MAX_AUTOPLAY_SUGGESTIONS = 8
private const val SCORE_PRIMARY_MATCH = 3
private const val SCORE_SECONDARY_MATCH = 2

enum class AutoplayMood(val originReason: String) {
    ALL("Same mood"),
    SAME_MOOD("Same mood"),
    NEXT_DOOR("Next door"),
    GO_FAR("Go far"),
}

fun AutoplayMood.labelRes(): StringResource =
    when (this) {
        AutoplayMood.ALL -> I18nRes.string.player_autoplay_mood_all
        AutoplayMood.SAME_MOOD -> I18nRes.string.common_origin_autoplay_same_mood
        AutoplayMood.NEXT_DOOR -> I18nRes.string.player_autoplay_mood_next_door
        AutoplayMood.GO_FAR -> I18nRes.string.player_autoplay_mood_go_far
    }

fun AutoplayMood.captionRes(): StringResource =
    when (this) {
        AutoplayMood.ALL -> I18nRes.string.player_autoplay_mood_all_caption
        AutoplayMood.SAME_MOOD -> I18nRes.string.player_autoplay_mood_same_mood_caption
        AutoplayMood.NEXT_DOOR -> I18nRes.string.player_autoplay_mood_next_door_caption
        AutoplayMood.GO_FAR -> I18nRes.string.player_autoplay_mood_go_far_caption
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

internal fun formatNextFromHeader(origin: PlaybackOrigin, upcomingCount: Int): UiText {
    val sourceName: Any =
        when (origin) {
            is PlaybackOrigin.Playlist ->
                if (origin.playlistId.isDailyMix) {
                    UiText.Resource(
                        I18nRes.string.home_daily_mix_card_title,
                        origin.dailyMixNumber(),
                    )
                } else {
                    origin.name.trim().uppercase()
                }
            is PlaybackOrigin.Album -> origin.title.trim().uppercase()
            is PlaybackOrigin.Artist -> origin.name.trim().uppercase()
            PlaybackOrigin.LibrarySongs ->
                UiText.Resource(I18nRes.string.player_queue_origin_library)
            PlaybackOrigin.LikedSongs ->
                UiText.Resource(I18nRes.string.player_queue_origin_liked_songs)
            PlaybackOrigin.QuickPicks -> UiText.Resource(I18nRes.string.common_origin_quick_picks)
            is PlaybackOrigin.Search ->
                UiText.Resource(
                    I18nRes.string.player_queue_origin_search,
                    origin.query.trim().uppercase(),
                )
            is PlaybackOrigin.Autoplay -> formatAutoplayOriginReason(origin.reason)
        }
    return UiText.Resource(I18nRes.string.player_queue_next_from, sourceName, upcomingCount)
}

private fun formatAutoplayOriginReason(reason: String): Any {
    val trimmed = reason.trim()
    return when {
        trimmed.isBlank() ||
            trimmed.equals(PlaybackOrigin.DEFAULT_AUTOPLAY_REASON, ignoreCase = true) ->
            UiText.Resource(I18nRes.string.common_origin_autoplay_same_mood)
        trimmed.equals(AutoplayMood.NEXT_DOOR.originReason, ignoreCase = true) ->
            UiText.Resource(I18nRes.string.player_autoplay_mood_next_door)
        trimmed.equals(AutoplayMood.GO_FAR.originReason, ignoreCase = true) ->
            UiText.Resource(I18nRes.string.player_autoplay_mood_go_far)
        else -> trimmed.uppercase()
    }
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
