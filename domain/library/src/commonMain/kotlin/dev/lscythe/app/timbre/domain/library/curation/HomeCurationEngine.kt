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
import dev.lscythe.app.timbre.core.model.Playlist
import dev.lscythe.app.timbre.core.model.Track

private const val SPEED_DIAL_CAP = 6
private const val QUICK_PICKS_CAP = 12
private const val YOUR_ARTISTS_CAP = 10
private const val ALBUMS_CAP = 6
private const val ON_REPEAT_MIN_PLAYS = 2
private const val PINNED_BOOST = 1_000
private const val SAVED_BOOST = 100

/** Pure deterministic curation engine producing all Home screen feed sections. */
object HomeCurationEngine {
    fun buildHomeFeed(input: HomeCurationInput): HomeFeed {
        val tracksById = input.tracks.associateBy { it.id }
        val stats =
            PlayHistoryStats.from(
                PlayHistoryStatsInput(
                    events = input.playEvents,
                    aggregates = input.playAggregates,
                    tracksById = tracksById,
                    nowEpochMs = input.nowEpochMs,
                    startOfLocalDayEpochMs = input.startOfLocalDayEpochMs,
                    localHourOf = input.localHourOf,
                ),
            )
        val bucket = TimeOfDayBucket.fromHour(input.localHour)
        val daySeed = input.localDayKey

        return HomeFeed(
            timeOfDayBucket = bucket,
            speedDial = buildSpeedDial(input, stats),
            quickPicks = buildQuickPicks(input, stats),
            dailyMixes = buildDailyMixes(input.tracks, stats, daySeed),
            suggestedMood = buildSuggestedMood(input.tracks, stats, bucket, input.moodOffset),
            albumRecommendations =
                buildAlbumRecommendations(
                    albums = input.albums,
                    tracks = input.tracks,
                    stats = stats,
                    followedArtistIds = input.followedArtistIds,
                ),
            yourArtists = buildYourArtists(input, stats),
            albums = buildFilteredAlbums(input, stats),
        )
    }
}

private fun buildSpeedDial(
    input: HomeCurationInput,
    stats: PlayHistoryStats,
): List<SpeedDialItem> {
    val result = mutableListOf<SpeedDialItem>()
    val favoriteCount = input.tracks.count { it.isFavorite }
    if (favoriteCount > 0) {
        result.add(SpeedDialItem.LikedSongs(favoriteCount))
    }

    val pinnedTracks = input.tracks.filter { it.id in input.pinnedTrackIds }
    val pinnedAlbumIds = pinnedTracks.mapNotNullTo(mutableSetOf()) { it.albumId }
    val pinnedArtistIds = pinnedTracks.flatMapTo(mutableSetOf()) { it.artistIds }

    val playlists = rankSpeedDialPlaylists(input, stats)
    val albums = rankSpeedDialAlbums(input, stats, pinnedAlbumIds)
    val artists = rankSpeedDialArtists(input, stats, pinnedArtistIds)

    interleaveInto(
        pools = listOf(playlists, albums, artists),
        target = result,
        limit = SPEED_DIAL_CAP,
    )
    return result
}

private fun rankSpeedDialPlaylists(
    input: HomeCurationInput,
    stats: PlayHistoryStats,
): List<SpeedDialItem> =
    input.playlists
        .asSequence()
        .distinctBy { it.id }
        .sortedWith(
            compareByDescending<Playlist> { playlist ->
                    val pinnedScore =
                        playlist.trackIds.count { it in input.pinnedTrackIds } * PINNED_BOOST
                    val playScore = playlist.trackIds.sumOf { stats.totalPlaysByTrack[it] ?: 0 }
                    pinnedScore + playScore + playlist.trackIds.size
                }
                .thenBy { it.name }
                .thenBy { it.id.value },
        )
        .map { SpeedDialItem.PlaylistItem(it) }
        .toList()

private fun rankSpeedDialAlbums(
    input: HomeCurationInput,
    stats: PlayHistoryStats,
    pinnedAlbumIds: Set<AlbumId>,
): List<SpeedDialItem> =
    input.albums
        .asSequence()
        .distinctBy { it.id }
        .sortedWith(
            compareByDescending<Album> { album ->
                    val pinned = if (album.id in pinnedAlbumIds) PINNED_BOOST else 0
                    val saved = if (album.id in input.savedAlbumIds) SAVED_BOOST else 0
                    pinned + saved + (stats.playsByAlbum[album.id] ?: 0)
                }
                .thenByDescending { it.releaseYear ?: Int.MIN_VALUE }
                .thenBy { it.id.value },
        )
        .map { SpeedDialItem.AlbumItem(it) }
        .toList()

private fun rankSpeedDialArtists(
    input: HomeCurationInput,
    stats: PlayHistoryStats,
    pinnedArtistIds: Set<ArtistId>,
): List<SpeedDialItem> =
    input.artists
        .asSequence()
        .distinctBy { it.id }
        .sortedWith(
            compareByDescending<Artist> { artist ->
                    val pinned = if (artist.id in pinnedArtistIds) PINNED_BOOST else 0
                    val followed = if (artist.id in input.followedArtistIds) SAVED_BOOST else 0
                    pinned + followed + (stats.playsByArtist[artist.id] ?: 0)
                }
                .thenBy { it.name }
                .thenBy { it.id.value },
        )
        .map { SpeedDialItem.ArtistItem(it) }
        .toList()

private fun interleaveInto(
    pools: List<List<SpeedDialItem>>,
    target: MutableList<SpeedDialItem>,
    limit: Int,
) {
    val cursors = IntArray(pools.size)
    while (target.size < limit) {
        var hasAddedAny = false
        for (poolIndex in pools.indices) {
            if (target.size >= limit) {
                return
            }
            val pool = pools[poolIndex]
            val cursor = cursors[poolIndex]
            if (cursor < pool.size) {
                target.add(pool[cursor])
                cursors[poolIndex] = cursor + 1
                hasAddedAny = true
            }
        }
        if (!hasAddedAny) {
            return
        }
    }
}

private fun buildQuickPicks(
    input: HomeCurationInput,
    stats: PlayHistoryStats,
): List<QuickPickEntry> {
    val uniqueTracks = input.tracks.distinctBy { it.id }
    if (uniqueTracks.isEmpty()) {
        return emptyList()
    }
    val recentCutoff = input.nowEpochMs - FOURTEEN_DAYS_MS
    val grouped = uniqueTracks.groupBy { track -> quickPickReasonFor(track, stats, recentCutoff) }

    val sortedRepeat =
        grouped[QuickPickReason.ON_REPEAT]
            .orEmpty()
            .asSequence()
            .sortedWith(
                compareByDescending<Track> { stats.recentNonSkippedPlaysByTrack[it.id] ?: 0 }
                    .thenByDescending { stats.lastPlayedByTrack[it.id] ?: 0L }
                    .thenByDescending { it.isFavorite }
                    .thenBy { it.id.value },
            )
            .map { QuickPickEntry(it, QuickPickReason.ON_REPEAT) }

    val sortedLongTime =
        grouped[QuickPickReason.LONG_TIME_NO_HEAR]
            .orEmpty()
            .asSequence()
            .sortedWith(
                compareByDescending<Track> { stats.totalPlaysByTrack[it.id] ?: 0 }
                    .thenBy { stats.lastPlayedByTrack[it.id] ?: Long.MAX_VALUE }
                    .thenByDescending { it.isFavorite }
                    .thenBy { it.id.value },
            )
            .map { QuickPickEntry(it, QuickPickReason.LONG_TIME_NO_HEAR) }

    val sortedFallback =
        grouped[QuickPickReason.NONE]
            .orEmpty()
            .asSequence()
            .sortedWith(
                compareByDescending<Track> { it.id in input.pinnedTrackIds }
                    .thenByDescending { it.isFavorite }
                    .thenByDescending { stats.recentNonSkippedPlaysByTrack[it.id] ?: 0 }
                    .thenByDescending { it.addedAtEpochMs }
                    .thenBy { it.id.value },
            )
            .map { QuickPickEntry(it, QuickPickReason.NONE) }

    return sequenceOf(sortedRepeat, sortedLongTime, sortedFallback)
        .flatten()
        .take(QUICK_PICKS_CAP)
        .toList()
}

private fun quickPickReasonFor(
    track: Track,
    stats: PlayHistoryStats,
    recentCutoff: Long,
): QuickPickReason {
    val recentPlays = stats.recentNonSkippedPlaysByTrack[track.id] ?: 0
    val lastPlayed = stats.lastPlayedByTrack[track.id]
    return when {
        recentPlays >= ON_REPEAT_MIN_PLAYS -> QuickPickReason.ON_REPEAT
        lastPlayed != null && lastPlayed < recentCutoff -> QuickPickReason.LONG_TIME_NO_HEAR
        else -> QuickPickReason.NONE
    }
}

private fun buildYourArtists(input: HomeCurationInput, stats: PlayHistoryStats): List<Artist> {
    val trackCounts = mutableMapOf<ArtistId, Int>()
    for (track in input.tracks) {
        for (artistId in track.artistIds) {
            trackCounts[artistId] = (trackCounts[artistId] ?: 0) + 1
        }
    }
    return input.artists
        .asSequence()
        .distinctBy { it.id }
        .sortedWith(
            compareByDescending<Artist> { it.id in input.followedArtistIds }
                .thenByDescending { stats.playsByArtist[it.id] ?: 0 }
                .thenByDescending { trackCounts[it.id] ?: 0 }
                .thenBy { it.name }
                .thenBy { it.id.value },
        )
        .take(YOUR_ARTISTS_CAP)
        .toList()
}

private fun buildFilteredAlbums(input: HomeCurationInput, stats: PlayHistoryStats): List<Album> {
    val uniqueAlbums = input.albums.distinctBy { it.id }
    if (uniqueAlbums.isEmpty()) {
        return emptyList()
    }
    val latestAddedByAlbum = computeLatestAddedByAlbum(input.tracks)
    val recencyComparator =
        compareByDescending<Album> { latestAddedByAlbum[it.id] ?: 0L }
            .thenByDescending { it.releaseYear ?: Int.MIN_VALUE }
            .thenBy { it.title }
            .thenBy { it.id.value }

    return when (input.albumFilter) {
        HomeAlbumFilter.NEW -> uniqueAlbums.sortedWith(recencyComparator).take(ALBUMS_CAP)
        HomeAlbumFilter.SAVED ->
            uniqueAlbums
                .asSequence()
                .filter { it.id in input.savedAlbumIds }
                .sortedWith(recencyComparator)
                .take(ALBUMS_CAP)
                .toList()
        HomeAlbumFilter.REVISIT ->
            uniqueAlbums
                .asSequence()
                .filter { stats.lastPlayedByAlbum.containsKey(it.id) }
                .sortedWith(
                    compareBy<Album> { stats.lastPlayedByAlbum[it.id] ?: Long.MAX_VALUE }
                        .thenBy { it.title }
                        .thenBy { it.id.value },
                )
                .take(ALBUMS_CAP)
                .toList()
    }
}

private fun computeLatestAddedByAlbum(tracks: List<Track>): Map<AlbumId, Long> {
    val latest = mutableMapOf<AlbumId, Long>()
    for (track in tracks) {
        val albumId = track.albumId ?: continue
        val existing = latest[albumId]
        if (existing == null || track.addedAtEpochMs > existing) {
            latest[albumId] = track.addedAtEpochMs
        }
    }
    return latest
}
