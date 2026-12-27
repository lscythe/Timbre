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

package dev.lscythe.app.timbre.feature.home

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.lscythe.app.timbre.core.common.AppDispatchers
import dev.lscythe.app.timbre.core.common.LocalTimeProvider
import dev.lscythe.app.timbre.core.common.localTimeLabel
import dev.lscythe.app.timbre.core.model.PlaybackStatus
import dev.lscythe.app.timbre.core.ui.state.launchUiStateTransform
import dev.lscythe.app.timbre.domain.playback.PlaybackController
import dev.lscythe.app.timbre.domain.radio.RadioCity
import dev.lscythe.app.timbre.domain.radio.RadioRepository
import dev.lscythe.app.timbre.domain.radio.RadioStation
import dev.lscythe.app.timbre.domain.radio.RadioWorldCatalog
import dev.lscythe.app.timbre.domain.radio.playStations
import dev.lscythe.app.timbre.domain.radio.radioTrackId
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlin.time.Duration.Companion.minutes
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val WORLD_CITY_COUNT = 4
private const val WORLD_CITY_STRIDE = 7

@Immutable
data class HomeLiveRadioUiState(
    val isLoading: Boolean = true,
    val featured: HomeRadioCardUi? = null,
    val isFeaturedFromHomeCity: Boolean = false,
    val world: ImmutableList<HomeRadioCardUi> = persistentListOf(),
)

@Immutable
data class HomeRadioCardUi(
    val stationId: String,
    val stationName: String,
    val monogram: String,
    val genre: String,
    val cityName: String,
    val localTimeLabel: String,
)

@ContributesIntoMap(AppScope::class)
@ViewModelKey
class HomeLiveRadioViewModel
internal constructor(
    private val radioRepository: RadioRepository,
    private val playbackController: PlaybackController,
    dispatchers: AppDispatchers,
    private val localTimeProvider: LocalTimeProvider,
    clockTicks: Flow<Long> = minuteTicks(localTimeProvider),
    scope: CoroutineScope? = null,
) : ViewModel() {
    private val activeScope = scope ?: viewModelScope
    private val shelf = MutableStateFlow<RadioShelf?>(null)
    private val reloads = MutableStateFlow(0)

    val uiState: State<HomeLiveRadioUiState> =
        launchUiStateTransform(
            initialValue = HomeLiveRadioUiState(),
            scope = activeScope,
            dispatchers = dispatchers,
        ) {
            val loaded by shelf.collectAsState()
            val nowMs by clockTicks.collectAsState(initial = localTimeProvider.nowEpochMs())
            loaded?.toUiState(nowMs) ?: HomeLiveRadioUiState()
        }

    init {
        activeScope.launch {
            combine(radioRepository.observeHomeCity(), reloads) { homeCity, _ -> homeCity }
                .collectLatest { homeCity ->
                    shelf.value = null
                    shelf.value = loadShelf(homeCity)
                }
        }
    }

    @Inject
    constructor(
        radioRepository: RadioRepository,
        playbackController: PlaybackController,
        dispatchers: AppDispatchers,
        localTimeProvider: LocalTimeProvider,
    ) : this(
        radioRepository = radioRepository,
        playbackController = playbackController,
        dispatchers = dispatchers,
        localTimeProvider = localTimeProvider,
        scope = null,
    )

    fun onPlayStation(stationId: String) {
        val playback = playbackController.state.value
        val isAlreadyOn =
            playback.currentTrack?.id?.value == radioTrackId(stationId) &&
                (playback.status == PlaybackStatus.PLAYING ||
                    playback.status == PlaybackStatus.BUFFERING)
        if (isAlreadyOn) return
        val stations = shelf.value?.stations.orEmpty()
        playbackController.playStations(stations, stations.indexOfFirst { it.id == stationId })
    }

    fun onRetry() {
        reloads.update { it + 1 }
    }

    private suspend fun loadShelf(homeCity: RadioCity?): RadioShelf = coroutineScope {
        val dayKey = localTimeProvider.localDayKey(localTimeProvider.nowEpochMs())
        val worldRequests =
            worldCitiesFor(dayKey, homeCity?.id).map { city -> async { topStation(city) } }
        val homeStation = homeCity?.let { city -> topStation(city) }
        val featured =
            homeStation ?: radioRepository.forYouStations().getOrNull().orEmpty().firstOrNull()
        RadioShelf(
            featured = featured,
            isFeaturedFromHomeCity = homeStation != null,
            world =
                worldRequests
                    .awaitAll()
                    .asSequence()
                    .filterNotNull()
                    .distinctBy(RadioStation::id)
                    .filter { station -> station.id != featured?.id }
                    .toList(),
        )
    }

    private suspend fun topStation(city: RadioCity): RadioStation? =
        radioRepository.stationsForCity(city).getOrNull().orEmpty().firstOrNull()
}

private data class RadioShelf(
    val featured: RadioStation?,
    val isFeaturedFromHomeCity: Boolean,
    val world: List<RadioStation>,
) {
    val stations: List<RadioStation> = listOfNotNull(featured) + world

    fun toUiState(nowMs: Long): HomeLiveRadioUiState =
        HomeLiveRadioUiState(
            isLoading = false,
            featured = featured?.toCardUi(nowMs),
            isFeaturedFromHomeCity = isFeaturedFromHomeCity,
            world = world.map { station -> station.toCardUi(nowMs) }.toImmutableList(),
        )
}

private fun RadioStation.toCardUi(nowMs: Long): HomeRadioCardUi =
    HomeRadioCardUi(
        stationId = id,
        stationName = name,
        monogram = monogram,
        genre = genre,
        cityName = cityName,
        localTimeLabel = timeZoneId?.let { zone -> localTimeLabel(zone, nowMs) }.orEmpty(),
    )

internal fun worldCitiesFor(dayKey: Long, homeCityId: String?): List<RadioCity> {
    val cities = RadioWorldCatalog.cities.filter { city -> city.id != homeCityId }
    return List(WORLD_CITY_COUNT) { index ->
        cities[(dayKey + index * WORLD_CITY_STRIDE).mod(cities.size)]
    }
}

private fun minuteTicks(localTimeProvider: LocalTimeProvider): Flow<Long> = flow {
    while (true) {
        emit(localTimeProvider.nowEpochMs())
        delay(1.minutes)
    }
}
