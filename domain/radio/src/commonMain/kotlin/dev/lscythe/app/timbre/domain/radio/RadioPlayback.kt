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

import dev.lscythe.app.timbre.core.model.PlaybackOrigin
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.model.TrackSource
import dev.lscythe.app.timbre.domain.playback.PlaybackController

val RadioSourceId = SourceId("builtin.radio")

fun radioTrackId(stationId: String): String = "radio:$stationId"

fun PlaybackController.playStations(stations: List<RadioStation>, startIndex: Int) {
    val active = stations.getOrNull(startIndex) ?: return
    playQueue(
        tracks = stations.map(RadioStation::toPlaybackTrack),
        startIndex = startIndex,
        origin = PlaybackOrigin.Autoplay(reason = "Live Radio · ${active.cityName}"),
    )
}

private fun RadioStation.toPlaybackTrack(): Track =
    Track(
        id = TrackId(radioTrackId(id)),
        title = name,
        artistDisplayName = listOfNotNull(frequencyLabel, cityName).joinToString(" · "),
        albumTitle = "$genre · $subtitle",
        durationMs = 0L,
        artworkUri = artworkUrl,
        sources =
            listOf(
                TrackSource(
                    sourceId = RadioSourceId,
                    providerTrackId = id,
                    uri = streamUrl,
                    mimeType = null,
                ),
            ),
    )
