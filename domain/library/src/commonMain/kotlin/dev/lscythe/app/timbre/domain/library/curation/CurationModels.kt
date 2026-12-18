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

package dev.lscythe.app.timbre.domain.library.curation

import dev.lscythe.app.timbre.core.model.Album
import dev.lscythe.app.timbre.core.model.AlbumId
import dev.lscythe.app.timbre.core.model.Artist
import dev.lscythe.app.timbre.core.model.ArtistId
import dev.lscythe.app.timbre.core.model.PlayEvent
import dev.lscythe.app.timbre.core.model.Playlist
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.domain.library.TrackPlayAggregate

/** Coarse local-time buckets used for Home greetings and mood suggestions. */
enum class TimeOfDayBucket {
    MORNING,
    AFTERNOON,
    EVENING,
    NIGHT;

    companion object {
        private const val MORNING_START = 5
        private const val AFTERNOON_START = 12
        private const val EVENING_START = 17
        private const val NIGHT_START = 22
        private const val HOURS_IN_DAY = 24

        fun fromHour(hour: Int): TimeOfDayBucket =
            when (hour.mod(HOURS_IN_DAY)) {
                in MORNING_START..<AFTERNOON_START -> MORNING
                in AFTERNOON_START..<EVENING_START -> AFTERNOON
                in EVENING_START..<NIGHT_START -> EVENING
                else -> NIGHT
            }
    }
}

/** Curated listening moods surfaced on the Home screen. */
enum class ListeningMood {
    WIND_DOWN,
    CALM,
    FOCUS,
    LATE_NIGHT,
    ENERGY,
    WARM,
    MOVE,
}

/** Quick-access entries rendered in the Home Speed Dial grid. */
sealed interface SpeedDialItem {
    data class LikedSongs(val trackCount: Int) : SpeedDialItem

    data class PlaylistItem(val playlist: Playlist) : SpeedDialItem

    data class AlbumItem(val album: Album) : SpeedDialItem

    data class ArtistItem(val artist: Artist) : SpeedDialItem
}

/** Context badge explaining why a track was selected for Quick Picks. */
enum class QuickPickReason {
    ON_REPEAT,
    LONG_TIME_NO_HEAR,
    NONE,
}

/** Single curated track entry in the Quick Picks shelf. */
data class QuickPickEntry(val track: Track, val reason: QuickPickReason)

/** Deterministic daily mix cluster generated from the user's catalog and play history. */
data class DailyMix(
    val id: String,
    val index: Int,
    val subtitleLabels: List<String>,
    val artworkUri: String?,
    val trackIds: List<TrackId>,
)

/** Suggested mood track set aligned to the current time-of-day bucket and rotation offset. */
data class SuggestedMoodSet(
    val bucket: TimeOfDayBucket,
    val mood: ListeningMood,
    val trackIds: List<TrackId>,
)

/** Reason explaining why an album is recommended on Home. */
enum class AlbumRecommendationReason {
    NEW_FROM_ARTIST,
    SIMILAR_TO_ALBUM,
}

/** Recommended album paired with its reason and reference artist or album label. */
data class AlbumRecommendation(
    val album: Album,
    val reason: AlbumRecommendationReason,
    val referenceLabel: String,
)

/** Filter modes for the Home Albums shelf. */
enum class HomeAlbumFilter {
    NEW,
    SAVED,
    REVISIT,
}

/** Immutable snapshot of catalog, play history, and time inputs for Home curation. */
data class HomeCurationInput(
    val tracks: List<Track> = emptyList(),
    val albums: List<Album> = emptyList(),
    val artists: List<Artist> = emptyList(),
    val playlists: List<Playlist> = emptyList(),
    val playEvents: List<PlayEvent> = emptyList(),
    val playAggregates: List<TrackPlayAggregate> = emptyList(),
    val savedAlbumIds: Set<AlbumId> = emptySet(),
    val followedArtistIds: Set<ArtistId> = emptySet(),
    val pinnedTrackIds: Set<TrackId> = emptySet(),
    val nowEpochMs: Long = 0L,
    val localHour: Int = 12,
    val localDayKey: Long = nowEpochMs / MILLIS_PER_DAY,
    val startOfLocalDayEpochMs: Long = nowEpochMs / MILLIS_PER_DAY * MILLIS_PER_DAY,
    val localHourOf: (Long) -> Int = ::utcHourAt,
    val moodOffset: Int = 0,
    val albumFilter: HomeAlbumFilter = HomeAlbumFilter.NEW,
)

/** Complete curated sections rendered on the Home screen. */
data class HomeFeed(
    val timeOfDayBucket: TimeOfDayBucket,
    val speedDial: List<SpeedDialItem>,
    val quickPicks: List<QuickPickEntry>,
    val dailyMixes: List<DailyMix>,
    val suggestedMood: SuggestedMoodSet?,
    val albumRecommendations: List<AlbumRecommendation>,
    val yourArtists: List<Artist>,
    val albums: List<Album>,
)
