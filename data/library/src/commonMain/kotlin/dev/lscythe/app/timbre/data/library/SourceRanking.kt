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
import dev.lscythe.app.timbre.core.model.SourceId

internal class SourceRanking(queries: TimbreDatabaseQueries, providerOrder: List<SourceId>) {
    private val positions =
        providerOrder.withIndex().associate { (index, sourceId) -> sourceId.value to index }
    private val unlistedPosition = providerOrder.size
    private val pausedSourceIds = queries.selectPausedSourceIds().executeAsList().toSet()

    val isDefault = providerOrder.isEmpty() && pausedSourceIds.isEmpty()

    fun rankOf(sourceId: String): Int {
        val position = positions[sourceId] ?: unlistedPosition
        return if (sourceId in pausedSourceIds) unlistedPosition + 1 + position else position
    }
}
