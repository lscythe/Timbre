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

import dev.lscythe.app.timbre.core.database.TimbreDatabaseQueries

internal object SourceTrackIds {
    private const val STANDALONE_SUFFIX = ":standalone"

    fun forSourceTrack(sourceId: String, providerTrackId: String): String =
        "$sourceId:track:$providerTrackId"

    fun standalone(baseId: String): String = "$baseId$STANDALONE_SUFFIX"

    fun firstFree(queries: TimbreDatabaseQueries, baseId: String): String =
        generateSequence(0) { it + 1 }
            .map { attempt -> candidate(baseId, attempt) }
            .first { id -> !isTaken(queries, id) }

    fun isTaken(queries: TimbreDatabaseQueries, trackId: String): Boolean =
        queries.selectTrackById(trackId).executeAsOneOrNull() != null

    private fun candidate(baseId: String, attempt: Int): String =
        when (attempt) {
            0 -> baseId
            1 -> standalone(baseId)
            else -> "${standalone(baseId)}:$attempt"
        }
}
