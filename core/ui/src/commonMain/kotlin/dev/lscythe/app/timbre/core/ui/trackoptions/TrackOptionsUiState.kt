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

package dev.lscythe.app.timbre.core.ui.trackoptions

import androidx.compose.runtime.Immutable
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.ui.TrackOptionsConfig
import dev.lscythe.app.timbre.core.ui.model.PlaylistUi
import dev.lscythe.app.timbre.core.ui.model.TrackUi
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.persistentSetOf

private const val MIN_SOURCES_FOR_MERGE = 2

@Immutable
data class TrackOptionsUiState(
    val playlists: ImmutableList<PlaylistUi> = persistentListOf(),
    val pinnedTrackIds: ImmutableSet<TrackId> = persistentSetOf(),
    val sourceLabels: ImmutableMap<SourceId, UiText> = persistentMapOf(),
    val mergeQuery: String = "",
    val mergeResults: ImmutableList<TrackUi> = persistentListOf(),
) {
    val hasMultipleSources: Boolean
        get() = sourceLabels.size >= MIN_SOURCES_FOR_MERGE

    fun mergeCandidatesFor(track: TrackUi): List<TrackUi> = mergeResults.filter { candidate ->
        candidate.id != track.id
    }
}

internal fun TrackOptionsConfig.withMergeVisibility(
    uiState: TrackOptionsUiState,
    track: TrackUi,
): TrackOptionsConfig =
    copy(
        isMergeVisible = uiState.hasMultipleSources,
        isSplitVisible =
            uiState.hasMultipleSources && track.sourceIds.size >= MIN_SOURCES_FOR_MERGE,
    )
