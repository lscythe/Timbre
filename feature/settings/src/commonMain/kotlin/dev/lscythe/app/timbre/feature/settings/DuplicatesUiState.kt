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

package dev.lscythe.app.timbre.feature.settings

import androidx.compose.runtime.Immutable
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.ui.formatDurationMs
import dev.lscythe.app.timbre.core.ui.sourceLabel
import dev.lscythe.app.timbre.domain.library.PossibleDuplicate
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList

@Immutable
data class DuplicateTrackUi(
    val id: TrackId,
    val title: String,
    val artist: String,
    val album: String?,
    val formattedDuration: String,
    val sourceLabels: ImmutableList<UiText>,
)

@Immutable
data class DuplicatePairUi(val first: DuplicateTrackUi, val second: DuplicateTrackUi) {
    val key: String = "${first.id.value}|${second.id.value}"
}

@Immutable
data class DuplicatesUiState(val pairs: ImmutableList<DuplicatePairUi> = persistentListOf())

@Immutable
internal data class DuplicatesActions(
    val onMerge: (DuplicatePairUi) -> Unit,
    val onNotTheSame: (DuplicatePairUi) -> Unit,
)

internal fun PossibleDuplicate.toUi(sourceNames: Map<SourceId, String?>): DuplicatePairUi =
    DuplicatePairUi(
        first = first.toDuplicateUi(sourceNames),
        second = second.toDuplicateUi(sourceNames),
    )

private fun Track.toDuplicateUi(sourceNames: Map<SourceId, String?>): DuplicateTrackUi =
    DuplicateTrackUi(
        id = id,
        title = title,
        artist = artistDisplayName,
        album = albumTitle?.takeIf(String::isNotBlank),
        formattedDuration = formatDurationMs(durationMs),
        sourceLabels =
            sources
                .asSequence()
                .map { source -> source.sourceId }
                .distinct()
                .map { sourceId -> sourceLabel(sourceId, sourceNames[sourceId]) }
                .toImmutableList(),
    )
