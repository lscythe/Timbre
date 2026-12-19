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
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.model.TrackId
import kotlinx.coroutines.flow.Flow

data class PossibleDuplicate(val first: Track, val second: Track, val confidence: Double)

sealed interface TrackMergeResult {
    data class Merged(val survivorId: TrackId) : TrackMergeResult

    data object Unchanged : TrackMergeResult

    data object SharesSource : TrackMergeResult
}

interface TrackMergeRepository {
    fun observePossibleDuplicates(): Flow<List<PossibleDuplicate>>

    suspend fun mergeTracks(
        first: TrackId,
        second: TrackId,
    ): Either<AppError.Storage, TrackMergeResult>

    suspend fun unmergeSource(
        trackId: TrackId,
        sourceId: SourceId,
    ): Either<AppError.Storage, TrackId?>

    suspend fun dismissPossibleDuplicate(
        first: TrackId,
        second: TrackId,
    ): Either<AppError.Storage, Unit>
}
