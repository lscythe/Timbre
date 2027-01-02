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

package dev.lscythe.app.timbre.data.lyrics

import arrow.core.Either
import arrow.core.getOrElse
import dev.lscythe.app.timbre.core.model.Lyrics
import dev.lscythe.app.timbre.core.model.LyricsSource
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.data.lyrics.online.ProviderLyrics
import dev.lscythe.app.timbre.domain.lyrics.LyricsResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private const val MAX_TRACKS = 50

internal fun ProviderLyrics.Found.toResult(source: LyricsSource): LyricsResult {
    val lines = parseLyrics(format, body)
    return if (lines.isEmpty()) {
        LyricsResult.NotFound
    } else {
        LyricsResult.Found(Lyrics(source, lines, credit))
    }
}

internal class CachedTrack(saved: Map<LyricsSource, ProviderLyrics.Found>) {
    val results = MutableStateFlow(saved.mapValues { [source, lyrics] -> lyrics.toResult(source) })

    var savedUnison: ProviderLyrics.Found? = saved[LyricsSource.UNISON]
}

internal class LyricsCache(private val store: LyricsStore) {
    private val mutex = Mutex()
    private val tracks = LinkedHashMap<TrackId, CachedTrack>()
    private val checkedCopies = mutableSetOf<TrackId>()
    private var generation = 0

    suspend fun track(trackId: TrackId): CachedTrack = mutex.withLock {
        val cached =
            tracks.remove(trackId)
                ?: CachedTrack(Either.catch { store.saved(trackId) }.getOrElse { emptyMap() })
        tracks[trackId] = cached
        while (tracks.size > MAX_TRACKS) tracks.remove(tracks.keys.first())
        cached
    }

    suspend fun generation(): Int = mutex.withLock { generation }

    suspend fun publish(startedAt: Int, block: suspend () -> Unit) {
        mutex.withLock { if (startedAt == generation) block() }
    }

    suspend fun claimCheck(trackId: TrackId): Boolean = mutex.withLock {
        checkedCopies.add(trackId)
    }

    fun markChecked(trackId: TrackId) {
        checkedCopies.add(trackId)
    }

    suspend fun clear() {
        mutex.withLock {
            generation++
            store.deleteAll()
            tracks.values.forEach { cached ->
                cached.savedUnison = null
                cached.results.update { results -> results.filterKeys { !it.isOnline } }
            }
        }
    }
}
