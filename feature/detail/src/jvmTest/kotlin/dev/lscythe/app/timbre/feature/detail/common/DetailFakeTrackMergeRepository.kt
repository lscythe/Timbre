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

package dev.lscythe.app.timbre.feature.detail.common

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

internal class DetailFakeTrackMergeRepository(
    var mergeResult: Either<AppError.Storage, TrackMergeResult> =
        TrackMergeResult.Merged(TrackId("survivor")).right(),
    var unmergeResult: Either<AppError.Storage, TrackId?> = TrackId("split-off").right(),
) : TrackMergeRepository {
    val merges = mutableListOf<Pair<TrackId, TrackId>>()
    val unmerges = mutableListOf<Pair<TrackId, SourceId>>()

    override fun observePossibleDuplicates(): Flow<List<PossibleDuplicate>> =
        MutableStateFlow(emptyList())

    override suspend fun mergeTracks(
        first: TrackId,
        second: TrackId,
    ): Either<AppError.Storage, TrackMergeResult> {
        merges += first to second
        return mergeResult
    }

    override suspend fun unmergeSource(
        trackId: TrackId,
        sourceId: SourceId,
    ): Either<AppError.Storage, TrackId?> {
        unmerges += trackId to sourceId
        return unmergeResult
    }

    override suspend fun dismissPossibleDuplicate(
        first: TrackId,
        second: TrackId,
    ): Either<AppError.Storage, Unit> = Unit.right()
}
