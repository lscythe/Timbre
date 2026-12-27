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

import dev.lscythe.app.timbre.core.common.AppDispatchers
import dev.lscythe.app.timbre.domain.radio.RadioCity
import dev.lscythe.app.timbre.domain.radio.RadioWorldCatalog
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

internal class PlaceIndex(val cities: List<RadioCity>, val vaguePoints: Set<GeoPoint>)

internal class RadioPlaces(
    private val placeFiles: RadioPlaceFiles,
    private val dispatchers: AppDispatchers,
) {
    private val mutex = Mutex()
    private var loaded: PlaceIndex? = null

    suspend fun index(): PlaceIndex = mutex.withLock {
        loaded
            ?: withContext(dispatchers.default) {
                    PlaceIndex(
                        cities = RadioWorldCatalog.cities + parsePlaces(placeFiles.places()),
                        vaguePoints = parseVaguePoints(placeFiles.vaguePoints()),
                    )
                }
                .also { index -> loaded = index }
    }
}
