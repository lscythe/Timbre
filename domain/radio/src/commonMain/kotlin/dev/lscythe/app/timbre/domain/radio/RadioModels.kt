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

package dev.lscythe.app.timbre.domain.radio

import arrow.core.Either
import arrow.core.right
import dev.lscythe.app.timbre.core.common.AppError
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

enum class RadioMode {
    WORLD,
    FOR_YOU,
}

data class RadioCity(
    val id: String,
    val name: String,
    val country: String,
    val countryCode: String,
    val latitude: Double,
    val longitude: Double,
    val timeZoneId: String,
)

data class RadioStation(
    val id: String,
    val name: String,
    val streamUrl: String,
    val cityName: String,
    val country: String,
    val genre: String,
    val frequencyMhz: Double?,
    val subtitle: String,
    val monogram: String,
    val codec: String = "",
    val bitrateKbps: Int? = null,
    val artworkUrl: String? = null,
    val homepageUrl: String? = null,
    val timeZoneId: String? = null,
) {
    val frequencyLabel: String?
        get() = frequencyMhz?.let { mhz ->
            val tenths = (mhz * TENTHS_PER_UNIT).roundToInt()
            "${tenths / TENTHS_PER_UNIT}.${tenths % TENTHS_PER_UNIT}"
        }
}

private const val TENTHS_PER_UNIT = 10

interface RadioRepository {
    suspend fun cities(): List<RadioCity>

    suspend fun stationsForCity(city: RadioCity): Either<AppError, List<RadioStation>>

    suspend fun forYouStations(): Either<AppError, List<RadioStation>>

    suspend fun searchStations(query: String): Either<AppError, List<RadioStation>> =
        emptyList<RadioStation>().right()

    fun observeHomeCity(): Flow<RadioCity?>

    suspend fun setHomeCityId(cityId: String?): Either<AppError.Storage, Unit>

    fun observeFavoriteStationIds(): Flow<Set<String>>

    suspend fun toggleFavoriteStation(stationId: String): Either<AppError.Storage, Unit>

    fun observeCachedStations(): Flow<Map<String, RadioStation>> = emptyFlow()
}
