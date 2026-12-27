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

package dev.lscythe.app.timbre.data.radio

import arrow.core.Either
import arrow.core.getOrElse
import arrow.core.left
import arrow.core.right
import dev.lscythe.app.timbre.core.common.AppDispatchers
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.preferences.TimbreSettingsRepository
import dev.lscythe.app.timbre.core.source.toAppError
import dev.lscythe.app.timbre.domain.radio.RadioCity
import dev.lscythe.app.timbre.domain.radio.RadioRepository
import dev.lscythe.app.timbre.domain.radio.RadioStation
import dev.lscythe.app.timbre.extension.api.ExtensionError
import dev.lscythe.app.timbre.source.radio.RadioBrowserApiClient
import dev.lscythe.app.timbre.source.radio.RadioBrowserMusicSource
import dev.lscythe.app.timbre.source.radio.RadioBrowserStationDto
import dev.lscythe.app.timbre.source.radio.RadioSourceIds
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private const val MAX_STATIONS_PER_CITY = 6
private const val SEARCH_LIMIT = 30
private const val NEARBY_SEARCH_LIMIT = 100
private val FOR_YOU_TAGS = listOf("indie", "lofi", "jazz", "alternative", "ambient", "soul")
private val RADIO_SOURCE = SourceId(RadioSourceIds.ID)

private typealias StationSearch = Either<ExtensionError, List<RadioBrowserStationDto>>

private fun RadioBrowserStationDto.position(): GeoPoint? {
    val lat = latitude ?: return null
    val lon = longitude ?: return null
    return GeoPoint(lat, lon)
}

class DefaultRadioRepository(
    private val apiClient: RadioBrowserApiClient,
    musicSource: RadioBrowserMusicSource,
    private val settingsRepository: TimbreSettingsRepository,
    placeFiles: RadioPlaceFiles,
    dispatchers: AppDispatchers,
) : RadioRepository {
    private val places = RadioPlaces(placeFiles, dispatchers)
    private val cacheMutex = Mutex()
    private val cityCache = mutableMapOf<String, List<RadioStation>>()
    private val knownStations = KnownStations(musicSource)
    private var picksCache: List<RadioStation> = emptyList()

    override suspend fun cities(): List<RadioCity> = places.index().cities

    override suspend fun searchStations(query: String): Either<AppError, List<RadioStation>> =
        apiClient
            .searchByName(query, SEARCH_LIMIT)
            .map { found -> found.playable().map { dto -> dto.toRadioStation() } }
            .onRight { stations -> knownStations.remember(stations) }
            .mapLeft { error -> error.toAppError(RADIO_SOURCE) }

    override suspend fun stationsForCity(city: RadioCity): Either<AppError, List<RadioStation>> {
        cacheMutex
            .withLock { cityCache[city.id] }
            ?.let { cached ->
                return cached.right()
            }
        return findCityStations(city)
            .mapLeft { error -> error.toAppError(RADIO_SOURCE) }
            .map { found ->
                val stations = found.map { dto -> dto.toRadioStation(city) }
                knownStations.remember(stations)
                if (stations.isNotEmpty()) {
                    cacheMutex.withLock { cityCache[city.id] = stations }
                }
                stations
            }
    }

    override suspend fun forYouStations(): Either<AppError, List<RadioStation>> = coroutineScope {
        val savedRequest = async { savedStations() }
        val picksRequest = async { genrePicks() }
        val saved = savedRequest.await()
        val picks = picksRequest.await()
        val stations =
            (saved.getOrElse { emptyList() } + picks.getOrElse { emptyList() }).distinctBy(
                RadioStation::id,
            )
        val failure = saved.leftOrNull() ?: picks.leftOrNull()
        if (stations.isEmpty() && failure != null) {
            failure.toAppError(RADIO_SOURCE).left()
        } else {
            stations.right()
        }
    }

    override fun observeHomeCity(): Flow<RadioCity?> =
        settingsRepository.settings
            .map { it.radioHomeCityId }
            .distinctUntilChanged()
            .map { homeId -> homeId?.let { id -> cities().firstOrNull { city -> city.id == id } } }

    override suspend fun setHomeCityId(cityId: String?): Either<AppError.Storage, Unit> =
        settingsRepository.update { current -> current.copy(radioHomeCityId = cityId) }.map {}

    override fun observeFavoriteStationIds(): Flow<Set<String>> =
        settingsRepository.settings.map { it.favoriteRadioStationIds }.distinctUntilChanged()

    override fun observeCachedStations(): Flow<Map<String, RadioStation>> = knownStations.byId

    override suspend fun toggleFavoriteStation(stationId: String): Either<AppError.Storage, Unit> =
        settingsRepository
            .update { current ->
                val updated =
                    if (stationId in current.favoriteRadioStationIds) {
                        current.favoriteRadioStationIds - stationId
                    } else {
                        current.favoriteRadioStationIds + stationId
                    }
                current.copy(favoriteRadioStationIds = updated)
            }
            .map {}

    private suspend fun findCityStations(city: RadioCity): StationSearch {
        val vaguePoints = places.index().vaguePoints
        val nearby =
            apiClient.searchNear(city.latitude, city.longitude, NEARBY_SEARCH_LIMIT).map { found ->
                found.playable().filterNot { station -> station.position() in vaguePoints }
            }
        if (nearby.getOrElse { emptyList() }.size >= MAX_STATIONS_PER_CITY) {
            return nearby.map { stations -> stations.take(MAX_STATIONS_PER_CITY) }
        }
        val inState =
            apiClient.searchByState(city.countryCode, city.name, SEARCH_LIMIT).map { it.playable() }
        val combined =
            (nearby.getOrElse { emptyList() } + inState.getOrElse { emptyList() })
                .distinctBy(RadioBrowserStationDto::stationUuid)
                .take(MAX_STATIONS_PER_CITY)
        return if (combined.isEmpty() && nearby.isLeft()) nearby else combined.right()
    }

    private suspend fun savedStations(): Either<ExtensionError, List<RadioStation>> {
        val savedIds = settingsRepository.settings.first().favoriteRadioStationIds
        val missingIds = savedIds - knownStations.byId.value.keys
        val lookup =
            if (missingIds.isEmpty()) {
                emptyList<RadioBrowserStationDto>().right()
            } else {
                apiClient.stationsByIds(missingIds)
            }
        lookup.onRight { found ->
            knownStations.remember(found.playable().map { dto -> dto.toRadioStation() })
        }
        val known = savedIds.mapNotNull(knownStations.byId.value::get)
        return if (known.isEmpty()) lookup.map { known } else known.right()
    }

    private suspend fun genrePicks(): Either<ExtensionError, List<RadioStation>> = coroutineScope {
        cacheMutex
            .withLock { picksCache }
            .takeIf { it.isNotEmpty() }
            ?.let { cached ->
                return@coroutineScope cached.right()
            }
        val searches =
            FOR_YOU_TAGS.map { tag -> async { apiClient.searchByTag(tag, SEARCH_LIMIT) } }
                .awaitAll()
        val topStations = searches.mapNotNull { search ->
            search.getOrNull()?.playable()?.firstOrNull()
        }
        val failure = searches.firstNotNullOfOrNull { search -> search.leftOrNull() }
        if (topStations.isEmpty() && failure != null) {
            failure.left()
        } else {
            val picks =
                topStations.distinctBy(RadioBrowserStationDto::stationUuid).map { dto ->
                    dto.toRadioStation()
                }
            knownStations.remember(picks)
            cacheMutex.withLock { picksCache = picks }
            picks.right()
        }
    }
}

private fun List<RadioBrowserStationDto>.playable(): List<RadioBrowserStationDto> =
    filter(RadioBrowserStationDto::isPlayable).distinctBy(RadioBrowserStationDto::stationUuid)
