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

package dev.lscythe.app.timbre.feature.detail.playlist

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.lscythe.app.timbre.core.designsystem.component.dialog.TimbreConfirmDialog
import dev.lscythe.app.timbre.core.designsystem.component.sheet.TimbreConfirmSheet
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.detail_filter_section_sort
import dev.lscythe.app.timbre.core.i18n.detail_filter_show_songs
import dev.lscythe.app.timbre.core.i18n.detail_playlist_delete_dialog_body
import dev.lscythe.app.timbre.core.i18n.detail_playlist_delete_dialog_confirm
import dev.lscythe.app.timbre.core.i18n.detail_playlist_delete_dialog_title
import dev.lscythe.app.timbre.core.i18n.detail_playlist_remove_track_sheet_body
import dev.lscythe.app.timbre.core.i18n.detail_playlist_remove_track_sheet_confirm
import dev.lscythe.app.timbre.core.i18n.detail_playlist_remove_track_sheet_title
import dev.lscythe.app.timbre.core.i18n.detail_playlist_sort_title
import dev.lscythe.app.timbre.core.model.AlbumId
import dev.lscythe.app.timbre.core.model.ArtistId
import dev.lscythe.app.timbre.core.model.PlaylistId
import dev.lscythe.app.timbre.core.navigation.SharedTransitionHost
import dev.lscythe.app.timbre.core.ui.artwork.ArtworkKind
import dev.lscythe.app.timbre.core.ui.artwork.TimbreArtwork
import dev.lscythe.app.timbre.core.ui.artwork.rememberTimbreArtworkDefaults
import dev.lscythe.app.timbre.core.ui.i18n.rememberUiTextMessageShower
import dev.lscythe.app.timbre.core.ui.model.TrackUi
import dev.lscythe.app.timbre.core.ui.playlist.CreateEditPlaylistSheet
import dev.lscythe.app.timbre.core.ui.state.CollectEffects
import dev.lscythe.app.timbre.core.ui.trackoptions.TrackOptionsConfig
import dev.lscythe.app.timbre.feature.detail.common.DetailTrackOptionsHost
import dev.lscythe.app.timbre.feature.detail.common.component.CatalogFilterSegmentSection
import dev.lscythe.app.timbre.feature.detail.common.component.CatalogFilterSheet
import dev.lscythe.app.timbre.feature.detail.playlist.component.AddSongsToPlaylistSheet
import dev.lscythe.app.timbre.feature.detail.playlist.component.PlaylistOptionsBottomSheet
import dev.zacsweers.metrox.viewmodel.metroViewModel
import kotlinx.collections.immutable.toImmutableList
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private val RemoveTrackArtworkSize = 44.dp
private const val REMOVE_TRACK_DECODE_PX = 128

private enum class PlaylistActiveSheet {
    NONE,
    OPTIONS,
    ADD_SONGS,
    EDIT,
    SORT,
    CONFIRM_DELETE,
}

@Composable
fun PlaylistDetailRoute(
    playlistId: PlaylistId,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenAlbum: ((AlbumId) -> Unit)? = null,
    onOpenArtist: ((ArtistId) -> Unit)? = null,
    sharedTransitionHost: SharedTransitionHost? = null,
    viewModel: PlaylistDetailViewModel = metroViewModel(),
) {
    remember(viewModel, playlistId) { viewModel.bindPlaylist(playlistId) }

    val uiState by viewModel.uiState
    val snackbarHostState = remember { SnackbarHostState() }
    var activeSheet by remember { mutableStateOf(PlaylistActiveSheet.NONE) }
    var selectedTrack by remember { mutableStateOf<TrackUi?>(null) }
    var pendingRemoveTrack by remember { mutableStateOf<TrackUi?>(null) }

    val showMessage = rememberUiTextMessageShower(snackbarHostState)

    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is PlaylistDetailEffect.ShowMessage -> showMessage(effect.message)
            PlaylistDetailEffect.PlaylistDeleted -> onNavigateBack()
        }
    }

    val actions =
        PlaylistDetailScreenActions(
            onNavigateBack = onNavigateBack,
            onAction = viewModel::onAction,
            onOpenOptions = { activeSheet = PlaylistActiveSheet.OPTIONS },
            onOpenAddSongs = { activeSheet = PlaylistActiveSheet.ADD_SONGS },
            onOpenEditPlaylist = { activeSheet = PlaylistActiveSheet.EDIT },
            onOpenSortSheet = { activeSheet = PlaylistActiveSheet.SORT },
            onOpenTrackOptions = { track -> selectedTrack = track },
        )

    Box(modifier = modifier.fillMaxSize()) {
        PlaylistDetailScreen(
            uiState = uiState,
            snackbarHostState = snackbarHostState,
            actions = actions,
            sharedTransitionHost = sharedTransitionHost,
            modifier = Modifier.fillMaxSize(),
        )

        if (uiState.isFound) {
            PlaylistModalSheets(
                activeSheet = activeSheet,
                uiState = uiState,
                onSelectSheet = { activeSheet = it },
                onAction = viewModel::onAction,
            )
        }
    }

    DetailTrackOptionsHost(
        selectedTrack = selectedTrack,
        config = TrackOptionsConfig(isRemoveFromPlaylistVisible = true),
        onDismiss = { selectedTrack = null },
        onShowMessage = showMessage,
        onOpenAlbum = onOpenAlbum,
        onOpenArtist = onOpenArtist,
        onRemoveFromPlaylist = { trackId ->
            pendingRemoveTrack =
                uiState.tracks.firstOrNull { item -> item.track.id == trackId }?.track
                    ?: selectedTrack
        },
    )

    val trackToRemove = pendingRemoveTrack
    if (trackToRemove != null) {
        PlaylistRemoveTrackSheet(
            playlistName = uiState.name,
            track = trackToRemove,
            onConfirm = {
                pendingRemoveTrack = null
                viewModel.onAction(PlaylistDetailAction.RemoveTrack(trackToRemove.id))
            },
            onDismiss = { pendingRemoveTrack = null },
        )
    }
}

@Composable
private fun PlaylistRemoveTrackSheet(
    playlistName: String,
    track: TrackUi,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val artworkDefaults = rememberTimbreArtworkDefaults(ArtworkKind.TRACK)
    TimbreConfirmSheet(
        title = stringResource(I18nRes.string.detail_playlist_remove_track_sheet_title),
        body =
            stringResource(
                I18nRes.string.detail_playlist_remove_track_sheet_body,
                playlistName.uppercase(),
            ),
        confirmLabel = stringResource(I18nRes.string.detail_playlist_remove_track_sheet_confirm),
        onConfirm = onConfirm,
        onDismiss = onDismiss,
        headerContent = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TimbreArtwork(
                    artworkUri = track.artworkUri,
                    contentDescription = null,
                    decodeSizePx = REMOVE_TRACK_DECODE_PX,
                    glyphSeed = track.title,
                    shapeOverride = CircleShape,
                    defaults = artworkDefaults,
                    modifier = Modifier.size(RemoveTrackArtworkSize),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title.uppercase(),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = track.artistDisplayName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        },
    )
}

@Composable
private fun PlaylistModalSheets(
    activeSheet: PlaylistActiveSheet,
    uiState: PlaylistDetailUiState,
    onSelectSheet: (PlaylistActiveSheet) -> Unit,
    onAction: (PlaylistDetailAction) -> Unit,
) {
    when (activeSheet) {
        PlaylistActiveSheet.NONE -> {}
        PlaylistActiveSheet.OPTIONS -> {
            PlaylistOptionsBottomSheet(
                uiState = uiState,
                onAction = { action ->
                    if (action == PlaylistDetailAction.CycleSortOrder) {
                        onSelectSheet(PlaylistActiveSheet.SORT)
                    } else if (action == PlaylistDetailAction.DeletePlaylist) {
                        onSelectSheet(PlaylistActiveSheet.CONFIRM_DELETE)
                    } else {
                        onAction(action)
                    }
                },
                onDismiss = { onSelectSheet(PlaylistActiveSheet.NONE) },
            )
        }
        PlaylistActiveSheet.CONFIRM_DELETE -> {
            TimbreConfirmDialog(
                title = stringResource(I18nRes.string.detail_playlist_delete_dialog_title),
                body =
                    stringResource(
                        I18nRes.string.detail_playlist_delete_dialog_body,
                        uiState.name.uppercase(),
                    ),
                confirmLabel = stringResource(I18nRes.string.detail_playlist_delete_dialog_confirm),
                onConfirm = {
                    onSelectSheet(PlaylistActiveSheet.NONE)
                    onAction(PlaylistDetailAction.DeletePlaylist)
                },
                onDismiss = { onSelectSheet(PlaylistActiveSheet.NONE) },
            )
        }
        PlaylistActiveSheet.SORT -> {
            val labels =
                PlaylistSortOrder.entries
                    .map { order -> stringResource(order.shortLabelRes()) }
                    .toImmutableList()
            CatalogFilterSheet(
                title = stringResource(I18nRes.string.detail_playlist_sort_title),
                ctaLabel =
                    pluralStringResource(
                        I18nRes.plurals.detail_filter_show_songs,
                        uiState.tracks.size,
                        uiState.tracks.size,
                    ),
                onReset = {
                    onAction(PlaylistDetailAction.SelectSortOrder(PlaylistSortOrder.CUSTOM_ORDER))
                },
                onDismiss = { onSelectSheet(PlaylistActiveSheet.NONE) },
            ) {
                CatalogFilterSegmentSection(
                    eyebrow = stringResource(I18nRes.string.detail_filter_section_sort),
                    labels = labels,
                    selectedIndex = uiState.sortOrder.ordinal,
                    onSelect = { idx ->
                        onAction(
                            PlaylistDetailAction.SelectSortOrder(PlaylistSortOrder.entries[idx]),
                        )
                    },
                )
            }
        }
        PlaylistActiveSheet.ADD_SONGS -> {
            AddSongsToPlaylistSheet(
                libraryTracks = uiState.libraryTracks,
                existingTrackIds = uiState.playlistTrackIds,
                onConfirmAdd = { trackIds -> onAction(PlaylistDetailAction.AddTracks(trackIds)) },
                onDismiss = { onSelectSheet(PlaylistActiveSheet.NONE) },
            )
        }
        PlaylistActiveSheet.EDIT -> {
            CreateEditPlaylistSheet(
                isEditMode = true,
                initialName = uiState.name,
                initialDescription = uiState.description.orEmpty(),
                initialArtworkUri = uiState.artworkUri,
                initialPrimaryGenre = uiState.primaryGenre,
                initialSubgenre = uiState.subgenre,
                onDismiss = { onSelectSheet(PlaylistActiveSheet.NONE) },
                onSubmit = { draft ->
                    onSelectSheet(PlaylistActiveSheet.NONE)
                    onAction(
                        PlaylistDetailAction.EditPlaylist(
                            name = draft.name,
                            description = draft.description,
                            artworkUri = draft.artworkUri,
                            primaryGenre = draft.primaryGenre,
                            subgenre = draft.subgenre,
                        ),
                    )
                },
            )
        }
    }
}
