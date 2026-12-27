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

package dev.lscythe.app.timbre.domain.library

import arrow.core.Either
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.model.PlayEvent
import dev.lscythe.app.timbre.core.model.TrackId
import kotlinx.coroutines.flow.Flow

/** All-time and windowed play-history counts aggregated per track in SQL. */
data class TrackPlayAggregate(
    val trackId: TrackId,
    val totalPlays: Int,
    val nonSkippedPlays: Int,
    val recentNonSkippedPlays: Int,
    val playsBeforeDayStart: Int,
    val lastNonSkippedAtEpochMs: Long?,
)

interface PlayHistoryRepository : PlayHistoryStore {
    fun observeRecentPlayEvents(limit: Long = DEFAULT_RECENT_LIMIT): Flow<List<PlayEvent>>

    fun observeTrackPlayAggregates(
        recentCutoffEpochMs: Long,
        beforeDayStartEpochMs: Long,
    ): Flow<List<TrackPlayAggregate>>

    suspend fun clearPlayHistory(): Either<AppError.Storage, Unit>

    companion object {
        const val DEFAULT_RECENT_LIMIT: Long = 50L
    }
}
