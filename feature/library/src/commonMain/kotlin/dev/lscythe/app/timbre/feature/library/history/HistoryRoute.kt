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

package dev.lscythe.app.timbre.feature.library.history

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.history_clear_dialog_cancel
import dev.lscythe.app.timbre.core.i18n.history_clear_dialog_confirm
import dev.lscythe.app.timbre.core.i18n.history_clear_dialog_message
import dev.lscythe.app.timbre.core.i18n.history_clear_dialog_title
import dev.lscythe.app.timbre.core.model.AlbumId
import dev.lscythe.app.timbre.core.model.ArtistId
import dev.lscythe.app.timbre.core.ui.i18n.rememberUiTextMessageShower
import dev.lscythe.app.timbre.core.ui.model.TrackUi
import dev.lscythe.app.timbre.core.ui.state.CollectEffects
import dev.lscythe.app.timbre.core.ui.trackoptions.TrackOptionsHost
import dev.zacsweers.metrox.viewmodel.metroViewModel
import org.jetbrains.compose.resources.stringResource

@Composable
fun HistoryRoute(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenAlbum: ((AlbumId) -> Unit)? = null,
    onOpenArtist: ((ArtistId) -> Unit)? = null,
    viewModel: HistoryViewModel = metroViewModel(),
) {
    val uiState by viewModel.uiState
    val snackbarHostState = remember { SnackbarHostState() }
    val showMessage = rememberUiTextMessageShower(snackbarHostState)
    var selectedTrack by remember { mutableStateOf<TrackUi?>(null) }
    var isClearDialogOpen by rememberSaveable { mutableStateOf(false) }

    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is HistoryEffect.ShowMessage -> showMessage(effect.message)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        HistoryScreen(
            uiState = uiState,
            snackbarHostState = snackbarHostState,
            onNavigateBack = onNavigateBack,
            onSearchQueryChange = viewModel::onSearchQueryChanged,
            onPlayAll = viewModel::onPlayAll,
            onShuffleAll = viewModel::onShuffleAll,
            onEntryClick = { entry -> viewModel.onPlayEntry(entry.track.id) },
            onEntryMoreClick = { entry -> selectedTrack = entry.track },
            onClearClick = { isClearDialogOpen = true },
            modifier = Modifier.fillMaxSize(),
        )

        TrackOptionsHost(
            selectedTrack = selectedTrack,
            onDismiss = { selectedTrack = null },
            onShowMessage = showMessage,
            onOpenAlbum = onOpenAlbum,
            onOpenArtist = onOpenArtist,
        )

        if (isClearDialogOpen) {
            AlertDialog(
                onDismissRequest = { isClearDialogOpen = false },
                title = { Text(stringResource(I18nRes.string.history_clear_dialog_title)) },
                text = { Text(stringResource(I18nRes.string.history_clear_dialog_message)) },
                confirmButton = {
                    TextButton(
                        onClick = {
                            isClearDialogOpen = false
                            viewModel.onClearHistory()
                        },
                    ) {
                        Text(stringResource(I18nRes.string.history_clear_dialog_confirm))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { isClearDialogOpen = false }) {
                        Text(stringResource(I18nRes.string.history_clear_dialog_cancel))
                    }
                },
            )
        }
    }
}
