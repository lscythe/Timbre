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

package dev.lscythe.app.timbre.data.playback

import arrow.core.Either
import dev.lscythe.app.timbre.core.common.AppDispatchers
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.database.TimbreDatabase
import dev.lscythe.app.timbre.core.model.PlaybackOrigin
import dev.lscythe.app.timbre.core.model.QueueItem
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.domain.playback.QueueRepository
import dev.lscythe.app.timbre.domain.playback.SavedQueue
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

class DefaultQueueRepository(
    database: TimbreDatabase,
    private val dispatchers: AppDispatchers,
) : QueueRepository {
    private val queries = database.timbreDatabaseQueries

    override suspend fun loadQueue(): Either<AppError.Storage, SavedQueue> =
        withContext(dispatchers.io) {
            Either.catch {
                    val rows = queries.selectQueueItems().executeAsList()
                    SavedQueue(
                        items =
                            rows.map { row ->
                                QueueItem(
                                    position = row.position.toInt(),
                                    trackId = TrackId(row.track_id),
                                    sourceId = SourceId(row.source_id),
                                    addedAtEpochMs = row.added_at,
                                )
                            },
                        currentPosition =
                            rows.firstOrNull { row -> row.is_current != 0L }?.position?.toInt(),
                        origin = loadOrigin(),
                    )
                }
                .mapLeft { throwable ->
                    AppError.Storage.DatabaseFailure(
                        message = "Failed to load playback queue",
                        cause = throwable,
                    )
                }
        }

    override suspend fun saveQueue(queue: SavedQueue): Either<AppError.Storage, Unit> =
        withContext(dispatchers.io) {
            Either.catch {
                    queries.transaction {
                        queries.clearQueueItems()
                        for (item in queue.items) {
                            queries.insertQueueItemIfTrackExists(
                                position = item.position.toLong(),
                                source_id = item.sourceId.value,
                                added_at = item.addedAtEpochMs,
                                is_current = if (item.position == queue.currentPosition) 1L else 0L,
                                track_id = item.trackId.value,
                            )
                        }
                        queries.upsertQueueOrigin(
                            origin_json =
                                Json.encodeToString(PlaybackOrigin.serializer(), queue.origin),
                        )
                    }
                }
                .mapLeft { throwable ->
                    AppError.Storage.DatabaseFailure(
                        message = "Failed to save playback queue",
                        cause = throwable,
                    )
                }
        }

    private fun loadOrigin(): PlaybackOrigin =
        queries.selectQueueOrigin().executeAsOneOrNull()?.let { json ->
            Either.catch { Json.decodeFromString(PlaybackOrigin.serializer(), json) }.getOrNull()
        } ?: PlaybackOrigin.LibrarySongs
}
