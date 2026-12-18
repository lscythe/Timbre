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

import dev.lscythe.app.timbre.core.model.AlbumId
import dev.lscythe.app.timbre.core.model.ArtistId
import dev.lscythe.app.timbre.core.model.PlayEvent
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.domain.library.TrackPlayAggregate

internal const val MILLIS_PER_DAY = 86_400_000L
internal const val FOURTEEN_DAYS_MS = 14L * MILLIS_PER_DAY
private const val MILLIS_PER_HOUR = 3_600_000L
private const val HOURS_PER_DAY = 24L

internal fun utcHourAt(epochMs: Long): Int = (epochMs / MILLIS_PER_HOUR).mod(HOURS_PER_DAY).toInt()

internal data class PlayHistoryStatsInput(
    val events: List<PlayEvent>,
    val aggregates: List<TrackPlayAggregate>,
    val tracksById: Map<TrackId, Track>,
    val nowEpochMs: Long,
    val startOfLocalDayEpochMs: Long,
    val localHourOf: (Long) -> Int,
)

internal data class PlayHistoryStats(
    val totalPlaysByTrack: Map<TrackId, Int>,
    val recentNonSkippedPlaysByTrack: Map<TrackId, Int>,
    val playsBeforeDayStartByTrack: Map<TrackId, Int>,
    val lastPlayedByTrack: Map<TrackId, Long>,
    val lastPlayedByAlbum: Map<AlbumId, Long>,
    val playsByAlbum: Map<AlbumId, Int>,
    val playsByArtist: Map<ArtistId, Int>,
    val hourBucketPlaysByTrack: Map<TrackId, Map<TimeOfDayBucket, Int>>,
) {
    fun bucketPlaysFor(trackId: TrackId, bucket: TimeOfDayBucket): Int =
        hourBucketPlaysByTrack[trackId]?.get(bucket) ?: 0

    companion object {
        fun from(input: PlayHistoryStatsInput): PlayHistoryStats {
            val accumulator =
                StatsAccumulator(
                    recentCutoff = input.nowEpochMs - FOURTEEN_DAYS_MS,
                    startOfLocalDayEpochMs = input.startOfLocalDayEpochMs,
                    localHourOf = input.localHourOf,
                )
            if (input.aggregates.isNotEmpty()) {
                for (aggregate in input.aggregates) {
                    accumulator.recordAggregate(aggregate, input.tracksById[aggregate.trackId])
                }
                for (event in input.events) {
                    if (!event.isSkipped) {
                        accumulator.recordHourBucketOnly(event.trackId, event.startedAtEpochMs)
                    }
                }
            } else {
                for (event in input.events) {
                    accumulator.recordEvent(event, input.tracksById[event.trackId])
                }
            }
            return accumulator.build()
        }
    }
}

private class StatsAccumulator(
    private val recentCutoff: Long,
    private val startOfLocalDayEpochMs: Long,
    private val localHourOf: (Long) -> Int,
) {
    private val totalPlaysByTrack = mutableMapOf<TrackId, Int>()
    private val recentNonSkippedPlaysByTrack = mutableMapOf<TrackId, Int>()
    private val playsBeforeDayStartByTrack = mutableMapOf<TrackId, Int>()
    private val lastPlayedByTrack = mutableMapOf<TrackId, Long>()
    private val lastPlayedByAlbum = mutableMapOf<AlbumId, Long>()
    private val playsByAlbum = mutableMapOf<AlbumId, Int>()
    private val playsByArtist = mutableMapOf<ArtistId, Int>()
    private val hourBucketPlaysByTrack = mutableMapOf<TrackId, MutableMap<TimeOfDayBucket, Int>>()

    fun recordAggregate(aggregate: TrackPlayAggregate, track: Track?) {
        val trackId = aggregate.trackId
        if (aggregate.totalPlays > 0) {
            totalPlaysByTrack.addCount(trackId, aggregate.totalPlays)
        }
        if (aggregate.recentNonSkippedPlays > 0) {
            recentNonSkippedPlaysByTrack.addCount(trackId, aggregate.recentNonSkippedPlays)
        }
        if (aggregate.playsBeforeDayStart > 0) {
            playsBeforeDayStartByTrack.addCount(trackId, aggregate.playsBeforeDayStart)
        }
        val lastPlayed = aggregate.lastNonSkippedAtEpochMs
        if (lastPlayed != null) {
            lastPlayedByTrack.updateMax(trackId, lastPlayed)
        }
        if (track != null && aggregate.nonSkippedPlays > 0) {
            recordTrackEntities(track, aggregate.nonSkippedPlays, lastPlayed)
        }
    }

    fun recordEvent(event: PlayEvent, track: Track?) {
        val trackId = event.trackId
        totalPlaysByTrack.addCount(trackId, 1)
        if (event.startedAtEpochMs < startOfLocalDayEpochMs) {
            playsBeforeDayStartByTrack.addCount(trackId, 1)
        }
        if (event.isSkipped) {
            return
        }
        if (event.startedAtEpochMs >= recentCutoff) {
            recentNonSkippedPlaysByTrack.addCount(trackId, 1)
        }
        lastPlayedByTrack.updateMax(trackId, event.startedAtEpochMs)
        recordHourBucketOnly(trackId, event.startedAtEpochMs)
        if (track != null) {
            recordTrackEntities(track, count = 1, startedAtEpochMs = event.startedAtEpochMs)
        }
    }

    fun recordHourBucketOnly(trackId: TrackId, startedAtEpochMs: Long) {
        val localHour = localHourOf(startedAtEpochMs)
        val bucket = TimeOfDayBucket.fromHour(localHour)
        val bucketCounts = hourBucketPlaysByTrack.getOrPut(trackId) { mutableMapOf() }
        bucketCounts.addCount(bucket, 1)
    }

    fun build(): PlayHistoryStats =
        PlayHistoryStats(
            totalPlaysByTrack = totalPlaysByTrack,
            recentNonSkippedPlaysByTrack = recentNonSkippedPlaysByTrack,
            playsBeforeDayStartByTrack = playsBeforeDayStartByTrack,
            lastPlayedByTrack = lastPlayedByTrack,
            lastPlayedByAlbum = lastPlayedByAlbum,
            playsByAlbum = playsByAlbum,
            playsByArtist = playsByArtist,
            hourBucketPlaysByTrack = hourBucketPlaysByTrack,
        )

    private fun recordTrackEntities(track: Track, count: Int, startedAtEpochMs: Long?) {
        val albumId = track.albumId
        if (albumId != null) {
            playsByAlbum.addCount(albumId, count)
            if (startedAtEpochMs != null) {
                lastPlayedByAlbum.updateMax(albumId, startedAtEpochMs)
            }
        }
        for (artistId in track.artistIds) {
            playsByArtist.addCount(artistId, count)
        }
    }
}

private fun <K> MutableMap<K, Int>.addCount(key: K, delta: Int) {
    this[key] = (this[key] ?: 0) + delta
}

private fun <K> MutableMap<K, Long>.updateMax(key: K, value: Long) {
    val existing = this[key]
    if (existing == null || value > existing) {
        this[key] = value
    }
}
