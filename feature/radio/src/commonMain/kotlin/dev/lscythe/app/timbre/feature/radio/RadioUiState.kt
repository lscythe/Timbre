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

import androidx.compose.runtime.Immutable
import dev.lscythe.app.timbre.domain.radio.RadioCity
import dev.lscythe.app.timbre.domain.radio.RadioMode
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

@Immutable
data class RadioStationUi(
    val id: String,
    val name: String,
    val genre: String,
    val frequencyLabel: String?,
    val subtitle: String,
    val monogram: String,
    val isFavorite: Boolean,
)

@Immutable
data class RadioOffAirUiState(
    val stationName: String,
    val cityName: String,
    val localTimeLabel: String,
    val retryCount: Int,
    val isRetrying: Boolean,
    val isBackOnAir: Boolean,
    val nearbyStations: ImmutableList<RadioStationUi>,
)

@Immutable
data class RadioUiState(
    val mode: RadioMode = RadioMode.WORLD,
    val isFullscreenMap: Boolean = false,
    val isLoading: Boolean = true,
    val isLoadFailed: Boolean = false,
    val cities: ImmutableList<RadioCity> = persistentListOf(),
    val selectedCity: RadioCity? = null,
    val localTimeLabel: String = "",
    val stations: ImmutableList<RadioStationUi> = persistentListOf(),
    val selectedStationIndex: Int = 0,
    val homeCityId: String? = null,
    val isInPlayer: Boolean = false,
    val isListening: Boolean = false,
    val isBuffering: Boolean = false,
    val offAirState: RadioOffAirUiState? = null,
) {
    val selectedStation: RadioStationUi?
        get() = stations.getOrNull(selectedStationIndex)

    val isMapFullscreen: Boolean
        get() = isFullscreenMap && mode == RadioMode.WORLD

    val isCurrentCityHome: Boolean
        get() = selectedCity != null && selectedCity.id == homeCityId
}

@Immutable
data class RadioScreenActions(
    val onBackClick: () -> Unit = {},
    val onOpenPlayer: () -> Unit = {},
    val onModeChange: (RadioMode) -> Unit = {},
    val onSelectCity: (String) -> Unit = {},
    val onToggleHomeCity: () -> Unit = {},
    val onRandomStation: () -> Unit = {},
    val onToggleFullscreenMap: () -> Unit = {},
    val onSelectStationIndex: (Int) -> Unit = {},
    val onToggleListen: () -> Unit = {},
    val onNextStation: () -> Unit = {},
    val onToggleFavorite: () -> Unit = {},
    val onRetryLoad: () -> Unit = {},
    val onRetryOffAir: () -> Unit = {},
    val onListenNowFromRecovery: () -> Unit = {},
    val onSelectNearbyStation: (String) -> Unit = {},
    val onDismissOffAir: () -> Unit = {},
)
