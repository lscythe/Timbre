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

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToOne
import app.cash.sqldelight.coroutines.mapToOneOrNull
import dev.lscythe.app.timbre.core.common.AppDispatchers
import dev.lscythe.app.timbre.core.database.TimbreDatabase
import dev.lscythe.app.timbre.core.model.LyricsCredit
import dev.lscythe.app.timbre.core.model.LyricsSource
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.data.lyrics.online.ProviderLyrics
import kotlin.time.Clock
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

internal data class LyricsChoice(val source: LyricsSource? = null, val offsetMs: Long = 0L)

internal class LyricsStore(
    database: TimbreDatabase,
    private val dispatchers: AppDispatchers,
    private val clock: Clock,
) {
    private val queries = database.timbreDatabaseQueries

    suspend fun saved(trackId: TrackId): Map<LyricsSource, ProviderLyrics.Found> =
        withContext(dispatchers.io) {
            queries
                .selectSavedLyrics(trackId.value)
                .executeAsList()
                .mapNotNull { row ->
                    val source = sourceNamed(row.source) ?: return@mapNotNull null
                    val format =
                        LyricsFormat.entries.firstOrNull { it.name == row.format }
                            ?: return@mapNotNull null
                    val credit = LyricsCredit(row.page_url, row.submitter_name, row.submitter_url)
                    source to ProviderLyrics.Found(format, row.body, credit, row.etag)
                }
                .toMap()
        }

    suspend fun save(trackId: TrackId, source: LyricsSource, lyrics: ProviderLyrics.Found) {
        withContext(dispatchers.io) {
            queries.upsertSavedLyrics(
                track_id = trackId.value,
                source = source.name,
                format = lyrics.format.name,
                body = lyrics.body,
                page_url = lyrics.credit.pageUrl,
                submitter_name = lyrics.credit.submitterName,
                submitter_url = lyrics.credit.submitterUrl,
                etag = lyrics.etag,
                saved_at_ms = clock.now().toEpochMilliseconds(),
            )
        }
    }

    suspend fun delete(trackId: TrackId, source: LyricsSource) {
        withContext(dispatchers.io) { queries.deleteSavedLyrics(trackId.value, source.name) }
    }

    suspend fun deleteAll() {
        withContext(dispatchers.io) { queries.deleteAllSavedLyrics() }
    }

    fun savedSongCount(): Flow<Int> =
        queries.countSavedLyricsSongs().asFlow().mapToOne(dispatchers.io).map(Long::toInt)

    fun choice(trackId: TrackId): Flow<LyricsChoice> =
        queries.selectLyricsChoice(trackId.value).asFlow().mapToOneOrNull(dispatchers.io).map { row
            ->
            if (row == null) {
                LyricsChoice()
            } else {
                LyricsChoice(row.source?.let(::sourceNamed), row.offset_ms)
            }
        }

    suspend fun chooseSource(trackId: TrackId, source: LyricsSource) {
        withContext(dispatchers.io) {
            queries.upsertLyricsSource(source = source.name, track_id = trackId.value)
        }
    }

    suspend fun setOffset(trackId: TrackId, offsetMs: Long) {
        withContext(dispatchers.io) {
            queries.upsertLyricsOffset(offset_ms = offsetMs, track_id = trackId.value)
        }
    }

    private fun sourceNamed(name: String): LyricsSource? =
        LyricsSource.entries.firstOrNull { it.name == name }
}
