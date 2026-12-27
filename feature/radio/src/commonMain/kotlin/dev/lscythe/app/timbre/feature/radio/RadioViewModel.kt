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

import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.lscythe.app.timbre.core.common.AppDispatchers
import dev.lscythe.app.timbre.core.common.localTimeLabel
import dev.lscythe.app.timbre.core.model.PlaybackStatus
import dev.lscythe.app.timbre.core.ui.state.launchUiStateTransform
import dev.lscythe.app.timbre.domain.playback.PlaybackController
import dev.lscythe.app.timbre.domain.radio.RadioCity
import dev.lscythe.app.timbre.domain.radio.RadioMode
import dev.lscythe.app.timbre.domain.radio.RadioRepository
import dev.lscythe.app.timbre.domain.radio.RadioStation
import dev.lscythe.app.timbre.domain.radio.playStations
import dev.lscythe.app.timbre.domain.radio.radioTrackId
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlin.time.Clock
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val MAX_NEARBY_STATIONS = 3

sealed interface RadioOffAirAction {
    data object Retry : RadioOffAirAction

    data object ListenNow : RadioOffAirAction

    data class SelectNearby(val stationId: String) : RadioOffAirAction

    data object Dismiss : RadioOffAirAction
}

@ContributesIntoMap(AppScope::class)
@ViewModelKey(RadioViewModel::class)
class RadioViewModel
internal constructor(
    private val radioRepository: RadioRepository,
    private val playbackController: PlaybackController,
    private val dispatchers: AppDispatchers,
    private val clockEpochMs: () -> Long = { Clock.System.now().toEpochMilliseconds() },
    scopeOverride: CoroutineScope? = null,
) : ViewModel() {

    private val scope: CoroutineScope = scopeOverride ?: viewModelScope
    private val rawState = MutableStateFlow(RadioInternalState())
    private var loadJob: Job? = null

    val uiState: State<RadioUiState> =
        launchUiStateTransform(
            scope = scope,
            dispatchers = dispatchers,
            initialValue = RadioUiState(),
        ) {
            val internal by rawState.collectAsState()
            val homeCity by remember {
                radioRepository.observeHomeCity()
            }
                .collectAsState(initial = null)
            val favorites by remember {
                radioRepository.observeFavoriteStationIds()
            }
                .collectAsState(initial = emptySet())
            val playback by playbackController.state.collectAsState()
            buildRadioUiState(
                RadioUiSnapshot(
                    internal = internal,
                    homeCityId = homeCity?.id,
                    favorites = favorites,
                    activeTrackId = playback.currentTrack?.id?.value,
                    playbackStatus = playback.status,
                    nowMs = clockEpochMs(),
                ),
            )
        }

    init {
        scope.launch {
            val cities = radioRepository.cities().toImmutableList()
            val initialCity = radioRepository.observeHomeCity().first() ?: cities.firstOrNull()
            rawState.update { current -> current.copy(cities = cities, selectedCity = initialCity) }
            loadCurrentMode()
        }
        scope.launch {
            playbackController.errors.collect { _ ->
                val failedTrackId = playbackController.state.value.currentTrack?.id?.value
                rawState.update { current -> current.withStoppedStream(failedTrackId) }
            }
        }
    }

    @Inject
    constructor(
        radioRepository: RadioRepository,
        playbackController: PlaybackController,
        dispatchers: AppDispatchers,
    ) : this(
        radioRepository = radioRepository,
        playbackController = playbackController,
        dispatchers = dispatchers,
        clockEpochMs = { Clock.System.now().toEpochMilliseconds() },
        scopeOverride = null,
    )

    fun onModeChange(mode: RadioMode) {
        if (rawState.value.mode == mode) return
        rawState.update { current ->
            current.copy(
                mode = mode,
                isFullscreenMap = if (mode == RadioMode.FOR_YOU) false else current.isFullscreenMap,
                offAirState = null,
            )
        }
        loadCurrentMode()
    }

    fun onSelectCity(cityId: String) {
        val state = rawState.value
        if (cityId == state.selectedCity?.id) return
        val city = state.cities.firstOrNull { candidate -> candidate.id == cityId } ?: return
        rawState.update { current -> current.copy(selectedCity = city) }
        if (state.mode == RadioMode.WORLD) loadCurrentMode()
    }

    fun onToggleHomeCity() {
        val city = rawState.value.selectedCity ?: return
        scope.launch {
            val currentHome = radioRepository.observeHomeCity().first()
            radioRepository.setHomeCityId(if (currentHome == city) null else city.id)
        }
    }

    fun onRandomStation() {
        val state = rawState.value
        if (state.mode == RadioMode.WORLD && state.cities.size > 1) {
            val city = (state.cities - state.selectedCity).random()
            rawState.update { current -> current.copy(selectedCity = city, offAirState = null) }
            loadCurrentMode(autoPlay = true)
        } else {
            onNextStation()
        }
    }

    fun onToggleFullscreenMap() {
        rawState.update { current -> current.copy(isFullscreenMap = !current.isFullscreenMap) }
    }

    fun onSelectStationIndex(index: Int) {
        if (index !in rawState.value.stations.indices) return
        rawState.update { current -> current.copy(selectedStationIndex = index) }
    }

    fun onToggleListen() {
        val station =
            rawState.value.stations.getOrNull(rawState.value.selectedStationIndex) ?: return
        val playback = playbackController.state.value
        val isThis = playback.currentTrack?.id?.value == radioTrackId(station.id)
        val isActive =
            playback.status == PlaybackStatus.PLAYING || playback.status == PlaybackStatus.BUFFERING
        if (isThis && isActive) {
            playbackController.pause()
        } else {
            playbackController.playStations(
                rawState.value.stations,
                rawState.value.selectedStationIndex,
            )
        }
    }

    fun onNextStation() {
        val stations = rawState.value.stations
        if (stations.isEmpty()) return
        val nextIndex = (rawState.value.selectedStationIndex + 1) % stations.size
        rawState.update { current ->
            current.copy(selectedStationIndex = nextIndex, offAirState = null)
        }
        playbackController.playStations(stations, nextIndex)
    }

    fun onToggleFavorite() {
        val station =
            rawState.value.stations.getOrNull(rawState.value.selectedStationIndex) ?: return
        scope.launch { radioRepository.toggleFavoriteStation(station.id) }
    }

    fun onOffAirAction(action: RadioOffAirAction) {
        when (action) {
            RadioOffAirAction.Retry -> {
                val state = rawState.value
                val station = state.offAirState?.station ?: return
                val index = state.stations.indexOfFirst { it.id == station.id }
                if (index >= 0) {
                    playbackController.playStations(state.stations, index)
                } else {
                    playbackController.playStations(listOf(station), startIndex = 0)
                }
            }
            is RadioOffAirAction.SelectNearby -> {
                val stations = rawState.value.stations
                val index = stations.indexOfFirst { st -> st.id == action.stationId }
                if (index >= 0) {
                    rawState.update { current ->
                        current.copy(selectedStationIndex = index, offAirState = null)
                    }
                    playbackController.playStations(stations, index)
                }
            }
            RadioOffAirAction.ListenNow,
            RadioOffAirAction.Dismiss -> {
                rawState.update { current -> current.copy(offAirState = null) }
            }
        }
    }

    fun onRetryLoad() {
        loadCurrentMode()
    }

    private fun loadCurrentMode(autoPlay: Boolean = false) {
        loadJob?.cancel()
        rawState.update { current ->
            current.copy(
                isLoading = true,
                isLoadFailed = false,
                stations = emptyList(),
                selectedStationIndex = 0,
            )
        }
        val mode = rawState.value.mode
        val city = rawState.value.selectedCity ?: return
        loadJob = scope.launch {
            val result =
                when (mode) {
                    RadioMode.WORLD -> radioRepository.stationsForCity(city)
                    RadioMode.FOR_YOU -> radioRepository.forYouStations()
                }
            val loaded = result.getOrNull().orEmpty()
            rawState.update { current ->
                current.copy(
                    isLoading = false,
                    isLoadFailed = result.isLeft(),
                    stations = loaded,
                )
            }
            if (autoPlay && loaded.isNotEmpty()) {
                playbackController.playStations(loaded, startIndex = 0)
            }
        }
    }
}

private fun RadioInternalState.withStoppedStream(failedTrackId: String?): RadioInternalState {
    val known = stations + listOfNotNull(offAirState?.station)
    val station = known.firstOrNull { radioTrackId(it.id) == failedTrackId } ?: return this
    val previousAttempts = offAirState?.takeIf { it.station.id == station.id }?.retryCount ?: 0
    return copy(offAirState = RadioOffAirInternalState(station, previousAttempts + 1))
}

private data class RadioUiSnapshot(
    val internal: RadioInternalState,
    val homeCityId: String?,
    val favorites: Set<String>,
    val activeTrackId: String?,
    val playbackStatus: PlaybackStatus,
    val nowMs: Long,
)

private data class RadioInternalState(
    val mode: RadioMode = RadioMode.WORLD,
    val isFullscreenMap: Boolean = false,
    val isLoading: Boolean = true,
    val isLoadFailed: Boolean = false,
    val cities: ImmutableList<RadioCity> = persistentListOf(),
    val selectedCity: RadioCity? = null,
    val stations: List<RadioStation> = emptyList(),
    val selectedStationIndex: Int = 0,
    val offAirState: RadioOffAirInternalState? = null,
)

private data class RadioOffAirInternalState(val station: RadioStation, val retryCount: Int)

private fun buildRadioUiState(snapshot: RadioUiSnapshot): RadioUiState {
    val internal = snapshot.internal
    val favorites = snapshot.favorites
    val stationUis = internal.stations.map { st -> st.toUi(favorites) }.toImmutableList()
    val selected = stationUis.getOrNull(internal.selectedStationIndex)
    val isActiveStation = selected != null && snapshot.activeTrackId == radioTrackId(selected.id)
    val playbackStatus = snapshot.playbackStatus
    return RadioUiState(
        mode = internal.mode,
        isFullscreenMap = internal.isFullscreenMap,
        isLoading = internal.isLoading,
        isLoadFailed = internal.isLoadFailed,
        cities = internal.cities,
        selectedCity = internal.selectedCity,
        localTimeLabel =
            internal.selectedCity
                ?.let { city -> localTimeLabel(city.timeZoneId, snapshot.nowMs) }
                .orEmpty(),
        stations = stationUis,
        selectedStationIndex = internal.selectedStationIndex,
        homeCityId = snapshot.homeCityId,
        isInPlayer = isActiveStation,
        isListening =
            isActiveStation &&
                (playbackStatus == PlaybackStatus.PLAYING ||
                    playbackStatus == PlaybackStatus.BUFFERING),
        isBuffering = isActiveStation && playbackStatus == PlaybackStatus.BUFFERING,
        offAirState = buildOffAirUiState(snapshot),
    )
}

private fun buildOffAirUiState(snapshot: RadioUiSnapshot): RadioOffAirUiState? {
    val offAir = snapshot.internal.offAirState ?: return null
    val station = offAir.station
    val isCurrentTrack = snapshot.activeTrackId == radioTrackId(station.id)
    return RadioOffAirUiState(
        stationName = station.name,
        cityName = station.cityName,
        localTimeLabel =
            station.timeZoneId?.let { zone -> localTimeLabel(zone, snapshot.nowMs) }.orEmpty(),
        retryCount = offAir.retryCount,
        isRetrying = isCurrentTrack && snapshot.playbackStatus == PlaybackStatus.BUFFERING,
        isBackOnAir = isCurrentTrack && snapshot.playbackStatus == PlaybackStatus.PLAYING,
        nearbyStations =
            snapshot.internal.stations
                .asSequence()
                .filter { it.id != station.id && it.cityName == station.cityName }
                .take(MAX_NEARBY_STATIONS)
                .map { nearby -> nearby.toUi(snapshot.favorites) }
                .toImmutableList(),
    )
}

private fun RadioStation.toUi(favorites: Set<String>): RadioStationUi =
    RadioStationUi(
        id = id,
        name = name,
        genre = genre,
        frequencyLabel = frequencyLabel,
        subtitle = subtitle,
        monogram = monogram,
        isFavorite = id in favorites,
    )
