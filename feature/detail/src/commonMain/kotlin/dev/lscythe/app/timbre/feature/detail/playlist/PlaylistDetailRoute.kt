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

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.detail_filter_section_sort
import dev.lscythe.app.timbre.core.i18n.detail_filter_show_songs
import dev.lscythe.app.timbre.core.i18n.detail_playlist_sort_title
import dev.lscythe.app.timbre.core.model.AlbumId
import dev.lscythe.app.timbre.core.model.ArtistId
import dev.lscythe.app.timbre.core.model.PlaylistId
import dev.lscythe.app.timbre.core.navigation.SharedTransitionHost
import dev.lscythe.app.timbre.core.ui.CollectEffects
import dev.lscythe.app.timbre.core.ui.TrackOptionsConfig
import dev.lscythe.app.timbre.core.ui.i18n.rememberUiTextMessageShower
import dev.lscythe.app.timbre.core.ui.model.TrackUi
import dev.lscythe.app.timbre.core.ui.playlist.CreateEditPlaylistSheet
import dev.lscythe.app.timbre.feature.detail.common.DetailTrackOptionsHost
import dev.lscythe.app.timbre.feature.detail.common.component.CatalogFilterSegmentSection
import dev.lscythe.app.timbre.feature.detail.common.component.CatalogFilterSheet
import dev.lscythe.app.timbre.feature.detail.playlist.component.AddSongsToPlaylistSheet
import dev.lscythe.app.timbre.feature.detail.playlist.component.PlaylistOptionsBottomSheet
import dev.zacsweers.metrox.viewmodel.metroViewModel
import kotlinx.collections.immutable.toImmutableList
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private enum class PlaylistActiveSheet {
    NONE,
    OPTIONS,
    ADD_SONGS,
    EDIT,
    SORT,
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
    SideEffect { viewModel.bindPlaylist(playlistId) }

    val uiState by viewModel.uiState
    val snackbarHostState = remember { SnackbarHostState() }
    var activeSheet by remember { mutableStateOf(PlaylistActiveSheet.NONE) }
    var selectedTrack by remember { mutableStateOf<TrackUi?>(null) }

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
            viewModel.onAction(PlaylistDetailAction.RemoveTrack(trackId))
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
                    } else {
                        onAction(action)
                    }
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
