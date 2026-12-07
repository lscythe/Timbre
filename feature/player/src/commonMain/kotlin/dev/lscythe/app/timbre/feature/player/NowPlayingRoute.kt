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

package dev.lscythe.app.timbre.feature.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import dev.zacsweers.metrox.viewmodel.metroViewModel

/**
 * Stateful Now Playing route binding [PlayerViewModel], navigation back, and the queue bottom sheet
 * to the stateless [NowPlayingScreen].
 */
@Composable
fun NowPlayingRoute(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PlayerViewModel = metroViewModel(),
) {
    val uiState by viewModel.uiState
    var isQueueSheetVisible by remember { mutableStateOf(false) }

    NowPlayingScreen(
        uiState = uiState,
        onNavigateBack = onNavigateBack,
        onOpenQueue = { isQueueSheetVisible = true },
        onTogglePlayPause = viewModel::onTogglePlayPause,
        onSkipPrevious = viewModel::onSkipPrevious,
        onSkipNext = viewModel::onSkipNext,
        onSeek = viewModel::onSeekTo,
        onCycleRepeatMode = viewModel::onCycleRepeatMode,
        onToggleShuffle = viewModel::onToggleShuffle,
        modifier = modifier,
    )

    if (isQueueSheetVisible) {
        QueueBottomSheet(
            queueItems = uiState.queueItems,
            onQueueItemSelect = { index ->
                viewModel.onQueueItemSelected(index)
                isQueueSheetVisible = false
            },
            onQueueItemRemove = viewModel::onRemoveQueueItem,
            onDismiss = { isQueueSheetVisible = false },
        )
    }
}
