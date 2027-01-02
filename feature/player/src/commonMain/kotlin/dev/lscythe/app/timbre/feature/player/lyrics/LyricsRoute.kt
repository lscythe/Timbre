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

package dev.lscythe.app.timbre.feature.player.lyrics

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.compose.LifecycleStartEffect
import dev.lscythe.app.timbre.core.ui.i18n.rememberUiTextMessageShower
import dev.lscythe.app.timbre.core.ui.state.CollectEffects
import dev.zacsweers.metrox.viewmodel.metroViewModel

@Composable
internal fun LyricsRoute(
    onNavigateBack: () -> Unit,
    onOpenOptions: () -> Unit,
    modifier: Modifier = Modifier,
    coverModifier: Modifier = Modifier,
    viewModel: LyricsViewModel = metroViewModel(),
    controls: @Composable (sectionSpacing: Dp, badge: @Composable () -> Unit) -> Unit,
) {
    val uiState by viewModel.uiState
    var isSourceSheetOpen by rememberSaveable { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val showMessage = rememberUiTextMessageShower(snackbarHostState)
    CollectEffects(viewModel.messages, showMessage)
    LifecycleStartEffect(viewModel) {
        viewModel.onVisible(true)
        onStopOrDispose { viewModel.onVisible(false) }
    }
    val actions =
        remember(viewModel, onNavigateBack, onOpenOptions) {
            LyricsActions(
                onNavigateBack = onNavigateBack,
                onOpenOptions = onOpenOptions,
                onOpenSources = {
                    viewModel.onOpenSources()
                    isSourceSheetOpen = true
                },
                onRetry = viewModel::onRetry,
                onSetOnlineLookup = viewModel::onSetOnlineLookup,
                onSeekToLine = viewModel::onSeekToLine,
            )
        }

    Box(modifier = modifier) {
        LyricsScreen(
            uiState = uiState,
            playback = { viewModel.playback.value },
            actions = actions,
            coverModifier = coverModifier,
            controls = controls,
        )
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }

    if (isSourceSheetOpen) {
        LyricsSourceSheet(
            uiState = uiState,
            onChooseSource = viewModel::onChooseSource,
            onStepOffset = viewModel::onStepOffset,
            onDismiss = { isSourceSheetOpen = false },
        )
    }
}
