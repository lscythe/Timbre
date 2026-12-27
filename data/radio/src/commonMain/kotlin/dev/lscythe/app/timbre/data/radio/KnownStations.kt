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

import dev.lscythe.app.timbre.domain.radio.RadioStation
import dev.lscythe.app.timbre.source.radio.RadioBrowserMusicSource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

internal class KnownStations(private val musicSource: RadioBrowserMusicSource) {
    private val mutableById = MutableStateFlow<Map<String, RadioStation>>(emptyMap())
    val byId: StateFlow<Map<String, RadioStation>> = mutableById.asStateFlow()

    fun remember(stations: List<RadioStation>) {
        stations.forEach { station ->
            musicSource.registerStationStream(
                stationId = station.id,
                streamUrl = station.streamUrl,
                codec = station.codec,
                bitrateKbps = station.bitrateKbps,
            )
        }
        mutableById.update { current -> current + stations.associateBy(RadioStation::id) }
    }
}
