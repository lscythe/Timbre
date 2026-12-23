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

package dev.lscythe.app.timbre.feature.library

import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.ui.i18n.sourceLabel
import dev.lscythe.app.timbre.domain.library.ScopableSource
import dev.lscythe.app.timbre.domain.library.SourceScope
import dev.lscythe.app.timbre.domain.library.collection.CollectionEntry
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList

internal class LibrarySourceFilter(
    val offered: List<LibrarySourceUi>,
    val selected: LibrarySourceUi?,
    val isResolved: Boolean,
) {
    private val scope = selected?.let { SourceScope.Only(it.id) } ?: SourceScope.All

    fun includes(entry: CollectionEntry): Boolean = scope.includesAny(entry.sourceIds)

    fun badgesFor(entry: CollectionEntry): ImmutableList<UiText> =
        offered.filter { it.id in entry.sourceIds }.map(LibrarySourceUi::label).toImmutableList()
}

internal fun resolveSourceFilter(
    chip: LibraryChip?,
    scopableSources: List<ScopableSource>?,
    sourceName: String,
): LibrarySourceFilter {
    val offered =
        scopableSources
            .orEmpty()
            .takeIf { sources -> sources.size > 1 && chip != LibraryChip.DEVICE_FILES }
            .orEmpty()
            .map { LibrarySourceUi(it.sourceId, sourceLabel(it.sourceId, it.displayName)) }
    return LibrarySourceFilter(
        offered = offered,
        selected = offered.find { it.id.value == sourceName },
        isResolved =
            scopableSources != null || sourceName.isEmpty() || chip == LibraryChip.DEVICE_FILES,
    )
}
