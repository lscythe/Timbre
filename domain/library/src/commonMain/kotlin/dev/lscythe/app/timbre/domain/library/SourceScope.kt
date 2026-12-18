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

import dev.lscythe.app.timbre.core.model.SourceId

sealed interface SourceScope {
    data object All : SourceScope

    data class Only(val sourceId: SourceId) : SourceScope

    data class Subset(val sourceIds: Set<SourceId>) : SourceScope

    fun includesAny(trackSourceIds: Set<SourceId>): Boolean =
        when (this) {
            All -> true
            is Only -> sourceId in trackSourceIds
            is Subset -> sourceIds.any(trackSourceIds::contains)
        }
}

data class ScopableSource(val sourceId: SourceId, val displayName: String?)
