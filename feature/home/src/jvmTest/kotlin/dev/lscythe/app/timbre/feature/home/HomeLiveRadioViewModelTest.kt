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

import androidx.compose.runtime.snapshots.Snapshot
import arrow.core.Either
import arrow.core.left
import arrow.core.right
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.domain.radio.RadioCity
import dev.lscythe.app.timbre.domain.radio.RadioRepository
import dev.lscythe.app.timbre.domain.radio.RadioStation
import dev.lscythe.app.timbre.domain.radio.RadioWorldCatalog
import dev.lscythe.app.timbre.domain.radio.radioTrackId
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldNotContain
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

private const val MIDNIGHT_UTC = 86_400_000L * 20_000
private const val SETTLE_ROUNDS = 5
private const val WORLD_CARDS = 4

private val Tokyo = RadioWorldCatalog.cities.first { city -> city.id == "tokyo" }

class HomeLiveRadioViewModelTest :
    BehaviorSpec({
        Given("a home city with stations") {
            When("Home opens") {
                Then("the featured card is its first station and no world card repeats the city") {
                    runTest {
                        val harness = createHarness(home = Tokyo)

                        val state = harness.viewModel.uiState.value
                        state.isLoading shouldBe false
                        state.isFeaturedFromHomeCity shouldBe true
                        val featured = state.featured.shouldNotBeNull()
                        featured.stationId shouldBe "tokyo-1"
                        featured.localTimeLabel shouldBe "09:00"
                        state.world.size shouldBe WORLD_CARDS
                        state.world.map(HomeRadioCardUi::cityName) shouldNotContain Tokyo.name
                    }
                }
            }

            When("a world card is tapped twice") {
                Then("that station plays once, from the stations shown on Home") {
                    runTest {
                        val harness = createHarness(home = Tokyo)
                        val card = harness.viewModel.uiState.value.world[1]

                        harness.viewModel.onPlayStation(card.stationId)
                        harness.viewModel.onPlayStation(card.stationId)

                        val call = harness.playback.recordedCalls.single()
                        call.tracks[call.startIndex].id.value shouldBe radioTrackId(card.stationId)
                        call.tracks.size shouldBe WORLD_CARDS + 1
                    }
                }
            }

            When("the home city is removed") {
                Then("the featured card switches to a For you station") {
                    runTest {
                        val harness = createHarness(home = Tokyo)

                        harness.radio.home.value = null
                        harness.settle()

                        val state = harness.viewModel.uiState.value
                        state.isFeaturedFromHomeCity shouldBe false
                        state.featured.shouldNotBeNull().stationId shouldBe "for-you"
                    }
                }
            }
        }

        Given("no connection") {
            When("Home opens and the connection comes back") {
                Then("no card is made up, and retrying loads the real ones") {
                    runTest {
                        val harness = createHarness(home = null, isOnline = false)
                        val offline = harness.viewModel.uiState.value
                        offline.isLoading shouldBe false
                        offline.featured.shouldBeNull()
                        offline.world.shouldBeEmpty()

                        harness.radio.isOnline = true
                        harness.viewModel.onRetry()
                        harness.settle()

                        harness.viewModel.uiState.value.featured.shouldNotBeNull()
                        harness.viewModel.uiState.value.world.size shouldBe WORLD_CARDS
                    }
                }
            }
        }
    })

private class LiveRadioHarness(
    private val testScope: TestScope,
    val viewModel: HomeLiveRadioViewModel,
    val radio: FakeRadioRepository,
    val playback: RecordingPlaybackController,
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    fun settle() {
        repeat(SETTLE_ROUNDS) {
            Snapshot.sendApplyNotifications()
            testScope.runCurrent()
        }
    }
}

private fun TestScope.createHarness(
    home: RadioCity?,
    isOnline: Boolean = true,
): LiveRadioHarness {
    val radio = FakeRadioRepository(home, isOnline)
    val playback = RecordingPlaybackController()
    val viewModel =
        HomeLiveRadioViewModel(
            radioRepository = radio,
            playbackController = playback,
            dispatchers = createTestDispatchers(),
            localTimeProvider = fixedTimeProvider(MIDNIGHT_UTC, localHour = 0),
            clockTicks = flowOf(MIDNIGHT_UTC),
            scope = backgroundScope,
        )
    return LiveRadioHarness(this, viewModel, radio, playback).also(LiveRadioHarness::settle)
}

private class FakeRadioRepository(home: RadioCity?, var isOnline: Boolean) : RadioRepository {
    val home = MutableStateFlow(home)

    override suspend fun cities(): List<RadioCity> = RadioWorldCatalog.cities

    override suspend fun stationsForCity(city: RadioCity): Either<AppError, List<RadioStation>> =
        respond(station("${city.id}-1", city), station("${city.id}-2", city))

    override suspend fun forYouStations(): Either<AppError, List<RadioStation>> =
        respond(station("for-you", Tokyo))

    override fun observeHomeCity(): Flow<RadioCity?> = home

    override suspend fun setHomeCityId(cityId: String?): Either<AppError.Storage, Unit> =
        Unit.right()

    override fun observeFavoriteStationIds(): Flow<Set<String>> = flowOf(emptySet())

    override suspend fun toggleFavoriteStation(stationId: String): Either<AppError.Storage, Unit> =
        Unit.right()

    private fun respond(vararg stations: RadioStation): Either<AppError, List<RadioStation>> =
        if (isOnline) {
            stations.toList().right()
        } else {
            AppError.Playback.StreamUnavailable("offline").left()
        }
}

private fun station(id: String, city: RadioCity): RadioStation =
    RadioStation(
        id = id,
        name = "Station $id",
        streamUrl = "https://radio.example/$id",
        cityName = city.name,
        country = city.country,
        genre = "JAZZ",
        frequencyMhz = null,
        subtitle = "",
        monogram = "S",
        timeZoneId = city.timeZoneId,
    )
