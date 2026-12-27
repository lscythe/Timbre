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

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.model.AlbumId
import dev.lscythe.app.timbre.core.model.ArtistId
import dev.lscythe.app.timbre.core.model.PlaylistId
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.ui.model.TrackUi
import dev.lscythe.app.timbre.core.ui.playlist.CreateEditPlaylistSheet
import dev.lscythe.app.timbre.core.ui.playlist.PlaylistFormDraft
import dev.lscythe.app.timbre.core.ui.playlist.SaveToPlaylistSheet
import dev.lscythe.app.timbre.core.ui.playlist.SaveToPlaylistTargetUi
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableSet

private enum class TrackMenuSheetMode {
    OPTIONS,
    SAVE_TO_PLAYLIST,
    CREATE_PLAYLIST,
    MERGE_PICK,
    SPLIT_PICK,
}

@Composable
fun TrackOptionsHost(
    selectedTrack: TrackUi?,
    onDismiss: () -> Unit,
    onShowMessage: (UiText) -> Unit,
    onOpenAlbum: ((AlbumId) -> Unit)? = null,
    onOpenArtist: ((ArtistId) -> Unit)? = null,
    onRemoveFromPlaylist: ((TrackId) -> Unit)? = null,
    config: TrackOptionsConfig = TrackOptionsConfig(),
    controller: TrackOptionsController = LocalTrackOptionsController.current,
) {
    val track = selectedTrack ?: return
    val uiState by controller.uiState
    val mergeActions =
        remember(controller, onShowMessage) {
            TrackMergeActions(
                onQueryChange = controller::onMergeQueryChange,
                onMerge = { trackId, otherId ->
                    controller.onMergeTracks(trackId, otherId, onShowMessage)
                },
                onSplit = { trackId, sourceId ->
                    controller.onSplitSource(trackId, sourceId, onShowMessage)
                },
            )
        }
    TrackOptionsSheetFlow(
        track = track,
        uiState = uiState,
        config = config,
        onDismiss = onDismiss,
        onTrackOption = { action -> controller.onTrackOption(action, track, onShowMessage) },
        onSaveToPlaylists = { playlistIds ->
            controller.saveTrackToPlaylists(track.id, playlistIds, onShowMessage)
        },
        onCreatePlaylist = { draft ->
            controller.createPlaylistWithTrack(draft, track.id, onShowMessage)
        },
        mergeActions = mergeActions,
        onOpenAlbum = onOpenAlbum,
        onOpenArtist = onOpenArtist,
        onRemoveFromPlaylist = onRemoveFromPlaylist,
    )
}

@Composable
private fun TrackOptionsSheetFlow(
    track: TrackUi,
    uiState: TrackOptionsUiState,
    config: TrackOptionsConfig,
    onDismiss: () -> Unit,
    onTrackOption: (TrackOptionAction) -> Unit,
    onSaveToPlaylists: (List<PlaylistId>) -> Unit,
    onCreatePlaylist: (PlaylistFormDraft) -> Unit,
    mergeActions: TrackMergeActions,
    onOpenAlbum: ((AlbumId) -> Unit)?,
    onOpenArtist: ((ArtistId) -> Unit)?,
    onRemoveFromPlaylist: ((TrackId) -> Unit)?,
) {
    var sheetMode by remember(track.id) { mutableStateOf(TrackMenuSheetMode.OPTIONS) }
    val resolvedConfig =
        config
            .copy(
                isGoToAlbumVisible = config.isGoToAlbumVisible && onOpenAlbum != null,
                isGoToArtistVisible = config.isGoToArtistVisible && onOpenArtist != null,
                isRemoveFromPlaylistVisible =
                    config.isRemoveFromPlaylistVisible && onRemoveFromPlaylist != null,
                isPinnedToSpeedDial = track.id in uiState.pinnedTrackIds,
            )
            .withMergeVisibility(uiState, track)

    when (sheetMode) {
        TrackMenuSheetMode.OPTIONS -> {
            TrackOptionsMenu(
                track = track,
                config = resolvedConfig,
                onDismiss = onDismiss,
                onOpenSheet = { mode -> sheetMode = mode },
                onTrackOption = onTrackOption,
                onOpenAlbum = onOpenAlbum,
                onOpenArtist = onOpenArtist,
                onRemoveFromPlaylist = onRemoveFromPlaylist,
            )
        }

        TrackMenuSheetMode.SAVE_TO_PLAYLIST -> {
            val alreadyContainsIds =
                remember(uiState.playlists, track.id) {
                    uiState.playlists
                        .filter { playlist -> track.id in playlist.trackIds }
                        .map { playlist -> playlist.id }
                        .toImmutableSet()
                }
            SaveToPlaylistSheet(
                target =
                    SaveToPlaylistTargetUi(
                        title = track.title,
                        subtitle = track.artistDisplayName,
                        artworkUri = track.artworkUri,
                        glyphSeed = track.glyphSeed,
                    ),
                playlists = uiState.playlists,
                alreadyContainsPlaylistIds = alreadyContainsIds,
                onDismiss = onDismiss,
                onCreateNewPlaylist = { sheetMode = TrackMenuSheetMode.CREATE_PLAYLIST },
                onSaveToPlaylists = { playlistIds ->
                    onDismiss()
                    onSaveToPlaylists(playlistIds)
                },
            )
        }

        TrackMenuSheetMode.CREATE_PLAYLIST -> {
            CreateEditPlaylistSheet(
                isEditMode = false,
                onDismiss = onDismiss,
                onSubmit = { draft ->
                    onDismiss()
                    onCreatePlaylist(draft)
                },
            )
        }

        TrackMenuSheetMode.MERGE_PICK -> {
            val candidates =
                remember(uiState.mergeResults, track.id) {
                    uiState.mergeCandidatesFor(track).toImmutableList()
                }
            DisposableEffect(Unit) { onDispose { mergeActions.onQueryChange("") } }
            MergePickSheet(
                track = track,
                candidates = candidates,
                query = uiState.mergeQuery,
                onQueryChange = mergeActions.onQueryChange,
                onPick = { other ->
                    onDismiss()
                    mergeActions.onMerge(track.id, other.id)
                },
                onDismiss = onDismiss,
            )
        }

        TrackMenuSheetMode.SPLIT_PICK -> {
            val sources =
                remember(track.sourceIds, uiState.sourceLabels) {
                    track.sourceIds
                        .map { sourceId ->
                            SourceChoiceUi(
                                sourceId = sourceId,
                                label =
                                    uiState.sourceLabels[sourceId]
                                        ?: UiText.Dynamic(sourceId.value),
                            )
                        }
                        .toImmutableList()
                }
            SplitPickSheet(
                track = track,
                sources = sources,
                onPick = { sourceId ->
                    onDismiss()
                    mergeActions.onSplit(track.id, sourceId)
                },
                onDismiss = onDismiss,
            )
        }
    }
}

@Composable
private fun TrackOptionsMenu(
    track: TrackUi,
    config: TrackOptionsConfig,
    onDismiss: () -> Unit,
    onOpenSheet: (TrackMenuSheetMode) -> Unit,
    onTrackOption: (TrackOptionAction) -> Unit,
    onOpenAlbum: ((AlbumId) -> Unit)?,
    onOpenArtist: ((ArtistId) -> Unit)?,
    onRemoveFromPlaylist: ((TrackId) -> Unit)?,
) {
    TrackOptionsBottomSheet(
        track = track,
        config = config,
        onDismiss = onDismiss,
        onSelectAction = { action ->
            if (!action.opensNestedSheet()) onDismiss()
            when (action) {
                TrackOptionAction.SAVE_TO_PLAYLIST ->
                    onOpenSheet(TrackMenuSheetMode.SAVE_TO_PLAYLIST)
                TrackOptionAction.MERGE_WITH_ANOTHER -> onOpenSheet(TrackMenuSheetMode.MERGE_PICK)
                TrackOptionAction.SPLIT_BY_SOURCE -> onOpenSheet(TrackMenuSheetMode.SPLIT_PICK)
                TrackOptionAction.GO_TO_ALBUM ->
                    track.albumId?.let { id -> onOpenAlbum?.invoke(id) }
                TrackOptionAction.GO_TO_ARTIST ->
                    track.primaryArtistId?.let { id -> onOpenArtist?.invoke(id) }
                TrackOptionAction.REMOVE_FROM_PLAYLIST -> onRemoveFromPlaylist?.invoke(track.id)
                TrackOptionAction.PLAY_NEXT,
                TrackOptionAction.ADD_TO_QUEUE,
                TrackOptionAction.START_MIX,
                TrackOptionAction.TOGGLE_SAVE_TO_LIBRARY,
                TrackOptionAction.PIN_TO_SPEED_DIAL,
                TrackOptionAction.SHARE,
                TrackOptionAction.DOWNLOAD -> onTrackOption(action)
            }
        },
    )
}

private fun TrackOptionAction.opensNestedSheet(): Boolean =
    this == TrackOptionAction.SAVE_TO_PLAYLIST ||
        this == TrackOptionAction.MERGE_WITH_ANOTHER ||
        this == TrackOptionAction.SPLIT_BY_SOURCE
