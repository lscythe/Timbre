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

internal const val MILLIS_PER_DAY = 86_400_000L
internal const val FOURTEEN_DAYS_MS = 14L * MILLIS_PER_DAY
private const val MILLIS_PER_HOUR = 3_600_000L
private const val HOURS_PER_DAY = 24L

internal data class PlayHistoryStats(
    val totalPlaysByTrack: Map<TrackId, Int>,
    val recentNonSkippedPlaysByTrack: Map<TrackId, Int>,
    val lastPlayedByTrack: Map<TrackId, Long>,
    val lastPlayedByAlbum: Map<AlbumId, Long>,
    val playsByAlbum: Map<AlbumId, Int>,
    val playsByArtist: Map<ArtistId, Int>,
    val hourBucketPlaysByTrack: Map<TrackId, Map<TimeOfDayBucket, Int>>,
) {
    fun bucketPlaysFor(trackId: TrackId, bucket: TimeOfDayBucket): Int =
        hourBucketPlaysByTrack[trackId]?.get(bucket) ?: 0

    companion object {
        fun from(
            events: List<PlayEvent>,
            tracksById: Map<TrackId, Track>,
            nowEpochMs: Long,
        ): PlayHistoryStats {
            val accumulator = StatsAccumulator(recentCutoff = nowEpochMs - FOURTEEN_DAYS_MS)
            for (event in events) {
                accumulator.record(event, tracksById[event.trackId])
            }
            return accumulator.build()
        }
    }
}

private class StatsAccumulator(private val recentCutoff: Long) {
    private val totalPlaysByTrack = mutableMapOf<TrackId, Int>()
    private val recentNonSkippedPlaysByTrack = mutableMapOf<TrackId, Int>()
    private val lastPlayedByTrack = mutableMapOf<TrackId, Long>()
    private val lastPlayedByAlbum = mutableMapOf<AlbumId, Long>()
    private val playsByAlbum = mutableMapOf<AlbumId, Int>()
    private val playsByArtist = mutableMapOf<ArtistId, Int>()
    private val hourBucketPlaysByTrack = mutableMapOf<TrackId, MutableMap<TimeOfDayBucket, Int>>()

    fun record(event: PlayEvent, track: Track?) {
        val trackId = event.trackId
        totalPlaysByTrack.increment(trackId)
        if (event.isSkipped) {
            return
        }
        if (event.startedAtEpochMs >= recentCutoff) {
            recentNonSkippedPlaysByTrack.increment(trackId)
        }
        lastPlayedByTrack.updateMax(trackId, event.startedAtEpochMs)
        recordHourBucket(trackId, event.startedAtEpochMs)
        if (track != null) {
            recordTrackEntities(track, event.startedAtEpochMs)
        }
    }

    fun build(): PlayHistoryStats =
        PlayHistoryStats(
            totalPlaysByTrack = totalPlaysByTrack,
            recentNonSkippedPlaysByTrack = recentNonSkippedPlaysByTrack,
            lastPlayedByTrack = lastPlayedByTrack,
            lastPlayedByAlbum = lastPlayedByAlbum,
            playsByAlbum = playsByAlbum,
            playsByArtist = playsByArtist,
            hourBucketPlaysByTrack = hourBucketPlaysByTrack,
        )

    private fun recordHourBucket(trackId: TrackId, startedAtEpochMs: Long) {
        val utcHour = (startedAtEpochMs / MILLIS_PER_HOUR).mod(HOURS_PER_DAY).toInt()
        val bucket = TimeOfDayBucket.fromHour(utcHour)
        val bucketCounts = hourBucketPlaysByTrack.getOrPut(trackId) { mutableMapOf() }
        bucketCounts.increment(bucket)
    }

    private fun recordTrackEntities(track: Track, startedAtEpochMs: Long) {
        val albumId = track.albumId
        if (albumId != null) {
            playsByAlbum.increment(albumId)
            lastPlayedByAlbum.updateMax(albumId, startedAtEpochMs)
        }
        for (artistId in track.artistIds) {
            playsByArtist.increment(artistId)
        }
    }
}

private fun <K> MutableMap<K, Int>.increment(key: K) {
    this[key] = (this[key] ?: 0) + 1
}

private fun <K> MutableMap<K, Long>.updateMax(key: K, value: Long) {
    val existing = this[key]
    if (existing == null || value > existing) {
        this[key] = value
    }
}
