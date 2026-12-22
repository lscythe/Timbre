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

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.model.AlbumId
import dev.lscythe.app.timbre.core.model.ArtistId
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.ui.model.TrackUi
import dev.lscythe.app.timbre.core.ui.trackoptions.TrackMergeActions
import dev.lscythe.app.timbre.core.ui.trackoptions.TrackOptionsConfig
import dev.lscythe.app.timbre.core.ui.trackoptions.TrackOptionsHost
import dev.zacsweers.metrox.viewmodel.metroViewModel

@Composable
internal fun DetailTrackOptionsHost(
    selectedTrack: TrackUi?,
    onDismiss: () -> Unit,
    onShowMessage: (UiText) -> Unit,
    onOpenAlbum: ((AlbumId) -> Unit)? = null,
    onOpenArtist: ((ArtistId) -> Unit)? = null,
    onRemoveFromPlaylist: ((TrackId) -> Unit)? = null,
    config: TrackOptionsConfig = TrackOptionsConfig(),
    viewModel: DetailTrackOptionsViewModel = metroViewModel(),
) {
    val uiState by viewModel.uiState
    val mergeActions =
        remember(viewModel, onShowMessage) {
            TrackMergeActions(
                onQueryChange = viewModel::onMergeQueryChange,
                onMerge = { trackId, otherId ->
                    viewModel.onMergeTracks(trackId, otherId, onShowMessage)
                },
                onSplit = { trackId, sourceId ->
                    viewModel.onSplitSource(trackId, sourceId, onShowMessage)
                },
            )
        }
    TrackOptionsHost(
        selectedTrack = selectedTrack,
        uiState = uiState,
        onDismiss = onDismiss,
        onTrackOption = { action, track -> viewModel.onTrackOption(action, track, onShowMessage) },
        onSaveToPlaylists = { trackId, playlistIds ->
            viewModel.saveTrackToPlaylists(trackId, playlistIds, onShowMessage)
        },
        onCreatePlaylist = { draft, trackId ->
            viewModel.createPlaylistWithTrack(draft, trackId, onShowMessage)
        },
        mergeActions = mergeActions,
        onOpenAlbum = onOpenAlbum,
        onOpenArtist = onOpenArtist,
        onRemoveFromPlaylist = onRemoveFromPlaylist,
        config = config,
    )
}
