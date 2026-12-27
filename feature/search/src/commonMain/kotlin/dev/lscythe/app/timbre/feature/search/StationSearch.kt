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

package dev.lscythe.app.timbre.feature.search

import dev.lscythe.app.timbre.domain.library.search.SearchQueryParser
import dev.lscythe.app.timbre.domain.radio.RadioRepository
import dev.lscythe.app.timbre.domain.radio.RadioStation
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

internal const val MAX_STATION_SUGGESTIONS = 2

internal sealed interface StationSearch {
    data object NotSearched : StationSearch

    data object Searching : StationSearch

    data object Failed : StationSearch

    data class Found(val stations: List<RadioStation>) : StationSearch
}

internal val StationSearch.stations: List<RadioStation>
    get() = (this as? StationSearch.Found)?.stations.orEmpty()

internal class StationSearcher(
    private val radio: RadioRepository,
    private val scope: CoroutineScope,
) {
    val state: StateFlow<StationSearch>
        field = MutableStateFlow<StationSearch>(StationSearch.NotSearched)

    private var request: Job? = null

    fun search(rawQuery: String) {
        reset()
        val parsed = SearchQueryParser.parse(rawQuery)
        if (parsed.hasActiveFilters || parsed.freeTerms.isEmpty()) return
        state.value = StationSearch.Searching
        request = scope.launch {
            val answer = radio.searchStations(parsed.freeTerms.joinToString(" "))
            state.value =
                answer.fold(
                    ifLeft = { StationSearch.Failed },
                    ifRight = { stations ->
                        StationSearch.Found(stations.distinctBy(RadioStation::id))
                    },
                )
        }
    }

    fun reset() {
        request?.cancel()
        state.value = StationSearch.NotSearched
    }
}

internal fun Collection<RadioStation>.suggestedFor(query: String): List<RadioStation> {
    val wanted = query.trim()
    if (wanted.isEmpty()) return emptyList()
    return asSequence()
        .filter { station -> " ${station.name}".contains(" $wanted", ignoreCase = true) }
        .take(MAX_STATION_SUGGESTIONS)
        .toList()
}
