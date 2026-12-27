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
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.domain.radio.RadioStation
import dev.lscythe.app.timbre.feature.player.QueueTrackUi
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

class RadioPlayerStateBuilderTest :
    FunSpec({
        test("a restored station without a frequency shows only its city") {
            val state = buildState(artistDisplayName = "Tokyo")

            state.frequencyLabel.shouldBeNull()
            state.cityName shouldBe "Tokyo"
            state.cityTimeZoneId shouldBe "Asia/Tokyo"
        }

        test("a restored station keeps the frequency it was saved with") {
            val state = buildState(artistDisplayName = "80.0 · Tokyo")

            state.frequencyLabel shouldBe "80.0"
            state.cityName shouldBe "Tokyo"
        }

        test("a station outside the catalog has no local time") {
            buildState(artistDisplayName = "Smallville").cityTimeZoneId.shouldBeNull()
        }

        test("a loaded station brings its website and wins over the saved text") {
            val station =
                RadioStation(
                    id = "a",
                    name = "Tokyo FM",
                    streamUrl = "https://radio.example/a",
                    cityName = "Tokyo",
                    country = "Japan",
                    genre = "Jazz",
                    frequencyMhz = 87.95,
                    subtitle = "",
                    monogram = "TF",
                    homepageUrl = "https://radio.example",
                    timeZoneId = "Asia/Seoul",
                )

            val state = buildState("80.0 · Osaka", mapOf("a" to station))

            state.frequencyLabel shouldBe station.frequencyLabel
            state.cityName shouldBe "Tokyo"
            state.cityTimeZoneId shouldBe "Asia/Seoul"
            state.homepageUrl shouldBe "https://radio.example"
        }

        test("names the queue after the city only when every station is from there") {
            val london = queuedStation(index = 0, artistDisplayName = "95.8 · London")
            val otherLondon = queuedStation(index = 1, artistDisplayName = "London")
            val athens = queuedStation(index = 1, artistDisplayName = "Athens")

            buildState("London", queueItems = persistentListOf(london, otherLondon))
                .queueCityName shouldBe "London"
            buildState("London", queueItems = persistentListOf(london, athens))
                .queueCityName
                .shouldBeNull()
        }
    })

private fun queuedStation(index: Int, artistDisplayName: String) =
    QueueTrackUi(
        index = index,
        trackId = TrackId("radio:$index"),
        title = "Station $index",
        artistDisplayName = artistDisplayName,
        artworkUri = null,
        durationMs = 0L,
        isCurrent = index == 0,
    )

private fun buildState(
    artistDisplayName: String,
    cachedStations: Map<String, RadioStation> = emptyMap(),
    queueItems: ImmutableList<QueueTrackUi> = persistentListOf(),
) =
    buildRadioPlayerUiState(
            currentTrack =
                Track(
                    id = TrackId("radio:a"),
                    title = "Station",
                    artistDisplayName = artistDisplayName,
                    durationMs = 0L,
                ),
            queueItems = queueItems,
            currentQueueIndex = 0,
            cachedStations = cachedStations,
        )
        .shouldNotBeNull()
