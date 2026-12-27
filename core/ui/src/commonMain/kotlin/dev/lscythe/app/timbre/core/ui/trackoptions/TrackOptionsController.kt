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

import androidx.compose.runtime.State
import androidx.compose.runtime.staticCompositionLocalOf
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.model.PlaylistId
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.ui.model.TrackUi
import dev.lscythe.app.timbre.core.ui.playlist.PlaylistFormDraft

interface TrackOptionsController {
    val uiState: State<TrackOptionsUiState>

    fun onMergeQueryChange(query: String)

    fun onMergeTracks(trackId: TrackId, otherTrackId: TrackId, onMessage: (UiText) -> Unit)

    fun onSplitSource(trackId: TrackId, sourceId: SourceId, onMessage: (UiText) -> Unit)

    fun onTrackOption(action: TrackOptionAction, track: TrackUi, onMessage: (UiText) -> Unit)

    fun saveTrackToPlaylists(
        trackId: TrackId,
        playlistIds: List<PlaylistId>,
        onMessage: (UiText) -> Unit,
    )

    fun createPlaylistWithTrack(
        draft: PlaylistFormDraft,
        trackId: TrackId,
        onMessage: (UiText) -> Unit,
    )
}

val LocalTrackOptionsController =
    staticCompositionLocalOf<TrackOptionsController> { error("No TrackOptionsController provided") }
