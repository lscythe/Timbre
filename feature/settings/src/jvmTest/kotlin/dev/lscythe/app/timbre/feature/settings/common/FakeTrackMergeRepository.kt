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

package dev.lscythe.app.timbre.feature.settings.common

import arrow.core.Either
import arrow.core.right
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.domain.library.PossibleDuplicate
import dev.lscythe.app.timbre.domain.library.TrackMergeRepository
import dev.lscythe.app.timbre.domain.library.TrackMergeResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

internal class FakeTrackMergeRepository(
    initial: List<PossibleDuplicate> = emptyList(),
    var mergeResult: Either<AppError.Storage, TrackMergeResult> =
        TrackMergeResult.Merged(TrackId("survivor")).right(),
) : TrackMergeRepository {
    val duplicates = MutableStateFlow(initial)
    val merges = mutableListOf<Pair<TrackId, TrackId>>()
    val dismissals = mutableListOf<Pair<TrackId, TrackId>>()

    override fun observePossibleDuplicates(): Flow<List<PossibleDuplicate>> = duplicates

    override suspend fun mergeTracks(
        first: TrackId,
        second: TrackId,
    ): Either<AppError.Storage, TrackMergeResult> {
        merges += first to second
        mergeResult.onRight { result ->
            if (result is TrackMergeResult.Merged) removePair(first, second)
        }
        return mergeResult
    }

    override suspend fun unmergeSource(
        trackId: TrackId,
        sourceId: SourceId,
    ): Either<AppError.Storage, TrackId?> = null.right()

    override suspend fun dismissPossibleDuplicate(
        first: TrackId,
        second: TrackId,
    ): Either<AppError.Storage, Unit> {
        dismissals += first to second
        removePair(first, second)
        return Unit.right()
    }

    private fun removePair(first: TrackId, second: TrackId) {
        duplicates.value =
            duplicates.value.filterNot { pair ->
                pair.first.id == first && pair.second.id == second
            }
    }
}
