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

package dev.lscythe.app.timbre.feature.detail.album

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.detail_album_already_in_playlist
import dev.lscythe.app.timbre.core.model.AlbumId
import dev.lscythe.app.timbre.core.model.ArtistId
import dev.lscythe.app.timbre.core.navigation.SharedTransitionHost
import dev.lscythe.app.timbre.core.ui.CollectEffects
import dev.lscythe.app.timbre.core.ui.TrackOptionsConfig
import dev.lscythe.app.timbre.core.ui.i18n.rememberUiTextMessageShower
import dev.lscythe.app.timbre.core.ui.model.TrackUi
import dev.lscythe.app.timbre.core.ui.playlist.CreateEditPlaylistSheet
import dev.lscythe.app.timbre.core.ui.playlist.SaveToPlaylistSheet
import dev.lscythe.app.timbre.core.ui.playlist.SaveToPlaylistTargetUi
import dev.lscythe.app.timbre.feature.detail.album.component.AlbumOptionsBottomSheet
import dev.lscythe.app.timbre.feature.detail.common.DetailTrackOptionsHost
import dev.zacsweers.metrox.viewmodel.metroViewModel
import kotlinx.collections.immutable.toImmutableSet
import org.jetbrains.compose.resources.stringResource

private enum class AlbumActiveSheet {
    NONE,
    OPTIONS,
    SAVE_TO_PLAYLIST,
    CREATE_PLAYLIST,
}

@Composable
fun AlbumDetailRoute(
    albumId: AlbumId,
    onNavigateBack: () -> Unit,
    onOpenArtist: (ArtistId) -> Unit,
    onOpenAlbum: (AlbumId) -> Unit,
    modifier: Modifier = Modifier,
    sharedTransitionHost: SharedTransitionHost? = null,
    viewModel: AlbumDetailViewModel = metroViewModel(),
) {
    SideEffect { viewModel.bindAlbum(albumId) }

    val uiState by viewModel.uiState
    val snackbarHostState = remember { SnackbarHostState() }
    var activeSheet by rememberSaveable { mutableStateOf(AlbumActiveSheet.NONE) }
    var selectedTrack by remember { mutableStateOf<TrackUi?>(null) }

    val showMessage = rememberUiTextMessageShower(snackbarHostState)

    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is AlbumDetailEffect.ShowMessage -> showMessage(effect.message)
        }
    }

    val openArtistCallback: (() -> Unit)? =
        uiState.artistId?.let { artistId -> { onOpenArtist(artistId) } }

    val actions =
        AlbumDetailScreenActions(
            onNavigateBack = onNavigateBack,
            onAction = { action ->
                if (action == AlbumDetailAction.AddToPlaylist) {
                    activeSheet = AlbumActiveSheet.SAVE_TO_PLAYLIST
                } else {
                    viewModel.onAction(action)
                }
            },
            onOpenOptions = { activeSheet = AlbumActiveSheet.OPTIONS },
            onOpenTrackOptions = { track -> selectedTrack = track },
            onOpenArtist = openArtistCallback,
            onOpenAlbum = onOpenAlbum,
        )

    Box(modifier = modifier.fillMaxSize()) {
        AlbumDetailScreen(
            uiState = uiState,
            snackbarHostState = snackbarHostState,
            actions = actions,
            sharedTransitionHost = sharedTransitionHost,
            modifier = Modifier.fillMaxSize(),
        )

        if (uiState.isFound) {
            AlbumModalSheets(
                activeSheet = activeSheet,
                uiState = uiState,
                onSelectSheet = { activeSheet = it },
                onAction = viewModel::onAction,
                onOpenArtist = openArtistCallback,
            )
        }
    }

    DetailTrackOptionsHost(
        selectedTrack = selectedTrack,
        config = TrackOptionsConfig(isGoToAlbumVisible = false),
        onDismiss = { selectedTrack = null },
        onShowMessage = showMessage,
        onOpenArtist = onOpenArtist,
    )
}

@Composable
private fun AlbumModalSheets(
    activeSheet: AlbumActiveSheet,
    uiState: AlbumDetailUiState,
    onSelectSheet: (AlbumActiveSheet) -> Unit,
    onAction: (AlbumDetailAction) -> Unit,
    onOpenArtist: (() -> Unit)?,
) {
    when (activeSheet) {
        AlbumActiveSheet.NONE -> {}
        AlbumActiveSheet.OPTIONS -> {
            AlbumOptionsBottomSheet(
                uiState = uiState,
                onAction = { action ->
                    if (action == AlbumDetailAction.AddToPlaylist) {
                        onSelectSheet(AlbumActiveSheet.SAVE_TO_PLAYLIST)
                    } else {
                        onAction(action)
                    }
                },
                onOpenArtist = onOpenArtist,
                onDismiss = { onSelectSheet(AlbumActiveSheet.NONE) },
            )
        }
        AlbumActiveSheet.SAVE_TO_PLAYLIST -> {
            val albumTrackIds = remember(uiState.tracks) { uiState.tracks.map { it.track.id } }
            val alreadyContainsIds =
                remember(uiState.playlists, albumTrackIds) {
                    uiState.playlists
                        .filter { playlist ->
                            albumTrackIds.isNotEmpty() &&
                                albumTrackIds.all { id -> id in playlist.trackIds }
                        }
                        .map { playlist -> playlist.id }
                        .toImmutableSet()
                }
            SaveToPlaylistSheet(
                target =
                    SaveToPlaylistTargetUi(
                        title = uiState.title,
                        subtitle = uiState.artistName,
                        artworkUri = uiState.artworkUri,
                        glyphSeed = uiState.title,
                        alreadyIncludedLabel =
                            stringResource(I18nRes.string.detail_album_already_in_playlist),
                    ),
                playlists = uiState.playlists,
                alreadyContainsPlaylistIds = alreadyContainsIds,
                onDismiss = { onSelectSheet(AlbumActiveSheet.NONE) },
                onCreateNewPlaylist = { onSelectSheet(AlbumActiveSheet.CREATE_PLAYLIST) },
                onSaveToPlaylists = { playlistIds ->
                    onSelectSheet(AlbumActiveSheet.NONE)
                    onAction(AlbumDetailAction.SaveToPlaylists(playlistIds))
                },
            )
        }
        AlbumActiveSheet.CREATE_PLAYLIST -> {
            CreateEditPlaylistSheet(
                onDismiss = { onSelectSheet(AlbumActiveSheet.NONE) },
                onSubmit = { draft ->
                    onSelectSheet(AlbumActiveSheet.NONE)
                    onAction(
                        AlbumDetailAction.CreatePlaylistWithAlbum(
                            name = draft.name,
                            description = draft.description,
                            artworkUri = draft.artworkUri,
                        ),
                    )
                },
            )
        }
    }
}
