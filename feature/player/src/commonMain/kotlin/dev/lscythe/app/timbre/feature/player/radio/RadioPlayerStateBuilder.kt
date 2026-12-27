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

package dev.lscythe.app.timbre.feature.player.radio

import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.domain.radio.RadioStation
import dev.lscythe.app.timbre.domain.radio.RadioWorldCatalog
import dev.lscythe.app.timbre.feature.player.QueueTrackUi
import dev.lscythe.app.timbre.feature.player.RadioPlayerUiState
import dev.lscythe.app.timbre.feature.player.RadioQueueStationUi
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList

internal const val RADIO_TRACK_ID_PREFIX: String = "radio:"

private const val MAX_INITIALS = 2
private const val FALLBACK_MONOGRAM = "FM"
private const val META_SEPARATOR = "·"
private const val SHOW_SEPARATOR = " - "

internal fun isRadioTrackId(trackId: String?): Boolean =
    trackId?.startsWith(RADIO_TRACK_ID_PREFIX) == true

internal fun extractRadioStationId(trackId: String): String =
    trackId.removePrefix(RADIO_TRACK_ID_PREFIX)

internal fun buildRadioPlayerUiState(
    currentTrack: Track?,
    queueItems: ImmutableList<QueueTrackUi>,
    currentQueueIndex: Int,
    cachedStations: Map<String, RadioStation>,
): RadioPlayerUiState? {
    val track = currentTrack ?: return null
    if (!isRadioTrackId(track.id.value)) return null
    val stationId = extractRadioStationId(track.id.value)
    val activeCached = cachedStations[stationId]
    val [parsedFreq, parsedCity] = parseFrequencyAndCity(track.artistDisplayName)
    val [parsedGenre, parsedSubtitle] = parseGenreAndSubtitle(track.albumTitle)
    val cityName = activeCached?.cityName?.ifBlank { parsedCity } ?: parsedCity
    val genre = activeCached?.genre?.ifBlank { parsedGenre } ?: parsedGenre
    val rawSubtitle = activeCached?.subtitle?.ifBlank { parsedSubtitle } ?: parsedSubtitle
    val [showTitle, showSubtitle] =
        resolveShowCopy(trackTitle = track.title, genre = genre, rawSubtitle = rawSubtitle)
    val cityStations = buildRadioCityStations(queueItems, currentQueueIndex, cachedStations)
    val nextStation = resolveNextStation(cityStations, currentQueueIndex)
    return RadioPlayerUiState(
        stationId = stationId,
        stationName = activeCached?.name ?: track.title,
        monogram = activeCached?.monogram ?: extractRadioMonogram(track.title),
        frequencyLabel = if (activeCached != null) activeCached.frequencyLabel else parsedFreq,
        cityName = cityName,
        cityTimeZoneId = activeCached?.timeZoneId ?: timeZoneIdOf(cityName),
        genre = genre,
        showTitle = showTitle,
        showSubtitle = showSubtitle,
        streamUrl = activeCached?.streamUrl ?: track.sources.firstOrNull()?.uri.orEmpty(),
        homepageUrl = activeCached?.homepageUrl,
        nextStationFrequencyLabel = nextStation?.frequencyLabel,
        nextStationName = nextStation?.name,
        queueCityName = cityName.takeIf { queueCities(queueItems, cachedStations).size <= 1 },
        cityStations = cityStations,
    )
}

private fun queueCities(
    queueItems: ImmutableList<QueueTrackUi>,
    cachedStations: Map<String, RadioStation>,
): Set<String> =
    queueItems
        .map { item ->
            cachedStations[extractRadioStationId(item.trackId.value)]?.cityName
                ?: parseFrequencyAndCity(item.artistDisplayName).second
        }
        .toSet()

private fun resolveShowCopy(
    trackTitle: String,
    genre: String,
    rawSubtitle: String,
): Pair<String, String> {
    if (rawSubtitle.contains(SHOW_SEPARATOR)) {
        return rawSubtitle.substringBefore(SHOW_SEPARATOR).trim() to rawSubtitle
    }
    val subtitle =
        when {
            genre.isNotBlank() && rawSubtitle.isNotBlank() -> "$genre · $rawSubtitle"
            rawSubtitle.isNotBlank() -> rawSubtitle
            else -> genre
        }
    return trackTitle to subtitle
}

private fun buildRadioCityStations(
    queueItems: ImmutableList<QueueTrackUi>,
    currentQueueIndex: Int,
    cachedStations: Map<String, RadioStation>,
): ImmutableList<RadioQueueStationUi> =
    queueItems
        .map { item ->
            val stationId = extractRadioStationId(item.trackId.value)
            val cached = cachedStations[stationId]
            val [parsedFreq, _] = parseFrequencyAndCity(item.artistDisplayName)
            val [parsedGenre, _] = parseGenreAndSubtitle(item.albumTitle)
            val name = cached?.name ?: item.title
            RadioQueueStationUi(
                index = item.index,
                stationId = stationId,
                name = name,
                monogram = cached?.monogram ?: extractRadioMonogram(name),
                frequencyLabel = if (cached != null) cached.frequencyLabel else parsedFreq,
                genre = cached?.genre?.ifBlank { parsedGenre } ?: parsedGenre,
                isCurrent = item.index == currentQueueIndex,
            )
        }
        .toImmutableList()

private fun resolveNextStation(
    cityStations: ImmutableList<RadioQueueStationUi>,
    currentQueueIndex: Int,
): RadioQueueStationUi? {
    if (cityStations.size <= 1) return null
    val nextIndex = (currentQueueIndex + 1).coerceAtLeast(0) % cityStations.size
    return cityStations.getOrNull(nextIndex)
}

private fun parseFrequencyAndCity(artistDisplayName: String): Pair<String?, String> {
    val parts = artistDisplayName.split(META_SEPARATOR).map(String::trim)
    return if (parts.size >= 2) {
        parts[0].ifBlank { null } to parts[1]
    } else {
        null to artistDisplayName.trim()
    }
}

private fun parseGenreAndSubtitle(albumTitle: String?): Pair<String, String> {
    if (albumTitle.isNullOrBlank()) return "" to ""
    val parts = albumTitle.split(META_SEPARATOR).map(String::trim)
    return if (parts.size >= 2) {
        parts[0] to parts.drop(1).joinToString(" $META_SEPARATOR ")
    } else {
        albumTitle.trim() to ""
    }
}

private fun extractRadioMonogram(name: String): String {
    val words =
        name
            .trim()
            .split(' ', '-', '/', META_SEPARATOR.first())
            .asSequence()
            .map { word -> word.filter(Char::isLetterOrDigit) }
            .filter(String::isNotEmpty)
            .toList()
    return when {
        words.isEmpty() -> FALLBACK_MONOGRAM
        words.size == 1 -> words.first().take(MAX_INITIALS).uppercase()
        else ->
            buildString(MAX_INITIALS) {
                append(words[0].first().uppercaseChar())
                append(words[1].first().uppercaseChar())
            }
    }
}

private fun timeZoneIdOf(cityName: String): String? =
    RadioWorldCatalog.cities
        .firstOrNull { city -> city.name.equals(cityName, ignoreCase = true) }
        ?.timeZoneId
