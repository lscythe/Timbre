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

package dev.lscythe.app.timbre.feature.radio

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import dev.lscythe.app.timbre.core.designsystem.theme.LocalTimbreDarkTheme
import dev.zacsweers.metrox.viewmodel.metroViewModel

@Composable
fun RadioRoute(
    onBack: () -> Unit,
    onOpenPlayer: () -> Unit,
    modifier: Modifier = Modifier,
    onDarkSurfaceChange: (Boolean) -> Unit = {},
    viewModel: RadioViewModel = metroViewModel(),
) {
    val uiState by viewModel.uiState
    val isDarkSurface =
        LocalTimbreDarkTheme.current || uiState.offAirState != null || uiState.isMapFullscreen
    DisposableEffect(isDarkSurface, onDarkSurfaceChange) {
        onDarkSurfaceChange(isDarkSurface)
        onDispose { onDarkSurfaceChange(false) }
    }
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = uiState.isMapFullscreen,
        onBackCompleted = viewModel::onToggleFullscreenMap,
    )
    val actions =
        remember(viewModel, onBack, onOpenPlayer) {
            RadioScreenActions(
                onBackClick = onBack,
                onOpenPlayer = onOpenPlayer,
                onModeChange = viewModel::onModeChange,
                onSelectCity = viewModel::onSelectCity,
                onToggleHomeCity = viewModel::onToggleHomeCity,
                onRandomStation = viewModel::onRandomStation,
                onToggleFullscreenMap = viewModel::onToggleFullscreenMap,
                onSelectStationIndex = viewModel::onSelectStationIndex,
                onToggleListen = viewModel::onToggleListen,
                onNextStation = viewModel::onNextStation,
                onToggleFavorite = viewModel::onToggleFavorite,
                onRetryLoad = viewModel::onRetryLoad,
                onRetryOffAir = { viewModel.onOffAirAction(RadioOffAirAction.Retry) },
                onListenNowFromRecovery = {
                    viewModel.onOffAirAction(RadioOffAirAction.ListenNow)
                },
                onSelectNearbyStation = { id ->
                    viewModel.onOffAirAction(RadioOffAirAction.SelectNearby(id))
                },
                onDismissOffAir = { viewModel.onOffAirAction(RadioOffAirAction.Dismiss) },
            )
        }
    RadioScreen(uiState = uiState, actions = actions, modifier = modifier)
}
