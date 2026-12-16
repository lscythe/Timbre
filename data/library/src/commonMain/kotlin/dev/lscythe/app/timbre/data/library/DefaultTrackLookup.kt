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

package dev.lscythe.app.timbre.data.library

import arrow.core.Either
import arrow.core.right
import dev.lscythe.app.timbre.core.common.AppDispatchers
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.database.TimbreDatabaseQueries
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.domain.library.TrackLookup
import kotlinx.coroutines.withContext

internal class DefaultTrackLookup(
    private val queries: TimbreDatabaseQueries,
    private val dispatchers: AppDispatchers,
) : TrackLookup {
    override suspend fun findTracksByIds(
        ids: List<TrackId>,
    ): Either<AppError.Storage, List<Track>> {
        if (ids.isEmpty()) {
            return emptyList<Track>().right()
        }
        return withContext(dispatchers.io) {
            Either.catch {
                    val tracksById =
                        queries
                            .transactionWithResult { LibraryRecordMapper.loadAllTracks(queries) }
                            .associateBy(Track::id)
                    ids.mapNotNull(tracksById::get)
                }
                .mapLeft { throwable ->
                    AppError.Storage.DatabaseFailure(
                        message = "Failed to load tracks by IDs",
                        cause = throwable,
                    )
                }
        }
    }
}
