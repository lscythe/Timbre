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

package dev.lscythe.app.timbre.feature.radio

import androidx.compose.runtime.snapshots.Snapshot
import arrow.core.Either
import arrow.core.left
import arrow.core.right
import dev.lscythe.app.timbre.core.common.AppDispatchers
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.model.PlaybackOrigin
import dev.lscythe.app.timbre.core.model.PlaybackState
import dev.lscythe.app.timbre.core.model.PlaybackStatus
import dev.lscythe.app.timbre.core.model.RepeatMode
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.domain.playback.AutoplayContinuation
import dev.lscythe.app.timbre.domain.playback.PlaybackController
import dev.lscythe.app.timbre.domain.radio.RadioCity
import dev.lscythe.app.timbre.domain.radio.RadioRepository
import dev.lscythe.app.timbre.domain.radio.RadioStation
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

private val Jakarta =
    RadioCity(
        id = "jakarta",
        name = "Jakarta",
        country = "Indonesia",
        countryCode = "ID",
        latitude = -6.2,
        longitude = 106.8,
        timeZoneId = "Asia/Jakarta",
    )

private val Deols =
    RadioCity(
        id = "3021372",
        name = "Déols",
        country = "France",
        countryCode = "FR",
        latitude = 46.83,
        longitude = 1.70,
        timeZoneId = "Europe/Paris",
    )

private val StreamError = AppError.Playback.StreamUnavailable("gone")

class RadioViewModelTest : BehaviorSpec() {
    init {
        given("a playing station") {
            `when`("its stream stops twice") {
                then("the off-air page counts the real attempts and Try again plays it") {
                    runTest {
                        val harness = createHarness(this)
                        harness.viewModel.onToggleListen()
                        harness.failStream()
                        harness.offAir().retryCount shouldBe 1

                        harness.viewModel.onOffAirAction(RadioOffAirAction.Retry)
                        harness.settle()
                        harness.playback.playedTrackIds shouldBe listOf("radio:a", "radio:a")
                        harness.offAir().isRetrying shouldBe true

                        harness.failStream()
                        harness.offAir().retryCount shouldBe 2
                        harness.offAir().isRetrying shouldBe false
                    }
                }
            }

            `when`("a retry reaches the stream") {
                then("the page says it is back on air and Listen now closes it") {
                    runTest {
                        val harness = createHarness(this)
                        harness.viewModel.onToggleListen()
                        harness.failStream()
                        harness.viewModel.onOffAirAction(RadioOffAirAction.Retry)
                        harness.playback.setStatus(PlaybackStatus.PLAYING)
                        harness.settle()
                        harness.offAir().isBackOnAir shouldBe true

                        harness.viewModel.onOffAirAction(RadioOffAirAction.ListenNow)
                        harness.settle()
                        harness.viewModel.uiState.value.offAirState.shouldBeNull()
                        harness.playback.playedTrackIds.size shouldBe 2
                    }
                }
            }
        }

        given("a library song that fails to play") {
            `when`("the radio page is open") {
                then("the off-air page stays closed") {
                    runTest {
                        val harness = createHarness(this)
                        harness.playback.playQueue(
                            listOf(
                                Track(
                                    id = TrackId("local:1"),
                                    title = "Song",
                                    artistDisplayName = "Artist",
                                    durationMs = 1_000L,
                                ),
                            ),
                            startIndex = 0,
                            origin = PlaybackOrigin.Autoplay("test"),
                        )
                        harness.failStream()
                        harness.viewModel.uiState.value.offAirState.shouldBeNull()
                    }
                }
            }
        }

        given("a station search that fails") {
            `when`("the user retries after the connection returns") {
                then("the error is replaced by the stations") {
                    runTest {
                        val harness =
                            createHarness(
                                this,
                                AppError.Source.ProviderFailure("radio", "offline").left(),
                            )
                        harness.viewModel.uiState.value.isLoadFailed shouldBe true

                        harness.radio.result = listOf(station("a", 101.4)).right()
                        harness.viewModel.onRetryLoad()
                        harness.settle()

                        val state = harness.viewModel.uiState.value
                        state.isLoadFailed shouldBe false
                        state.stations.map { it.id } shouldBe listOf("a")
                    }
                }
            }
        }

        given("a home saved in a place that is not the first one") {
            `when`("the radio page opens") {
                then("it starts at home with that place's local time") {
                    runTest {
                        val harness = createHarness(this, home = Deols)

                        val state = harness.viewModel.uiState.value
                        state.cities shouldBe listOf(Jakarta, Deols)
                        state.selectedCity shouldBe Deols
                        state.localTimeLabel shouldBe "01:00"
                        state.isCurrentCityHome shouldBe true
                    }
                }
            }
        }

        given("the radio page at the first place") {
            `when`("another place is chosen on the map") {
                then("its stations load") {
                    runTest {
                        val harness = createHarness(this)
                        harness.viewModel.uiState.value.selectedCity shouldBe Jakarta

                        harness.viewModel.onSelectCity(Deols.id)
                        harness.settle()

                        harness.viewModel.uiState.value.selectedCity shouldBe Deols
                        harness.radio.requestedCityIds shouldBe listOf(Jakarta.id, Deols.id)
                    }
                }
            }

            `when`("a random station is asked for") {
                then("it plays one from another place") {
                    runTest {
                        val harness = createHarness(this)

                        harness.viewModel.onRandomStation()
                        harness.settle()

                        harness.viewModel.uiState.value.selectedCity shouldBe Deols
                        harness.playback.playedTrackIds shouldBe listOf("radio:a")
                    }
                }
            }
        }

        given("a station that was started and paused") {
            `when`("the radio page shows it") {
                then("its player can still be opened") {
                    runTest {
                        val harness = createHarness(this)
                        harness.viewModel.uiState.value.isInPlayer shouldBe false

                        harness.viewModel.onToggleListen()
                        harness.playback.setStatus(PlaybackStatus.PAUSED)
                        harness.settle()

                        harness.viewModel.uiState.value.isListening shouldBe false
                        harness.viewModel.uiState.value.isInPlayer shouldBe true
                    }
                }
            }
        }

        given("stations with and without a known frequency") {
            `when`("they load") {
                then("only the known frequency is shown") {
                    runTest {
                        val harness = createHarness(this)
                        harness.viewModel.uiState.value.stations.map { it.frequencyLabel } shouldBe
                            listOf("101.4", null)
                    }
                }
            }
        }
    }
}

private class RadioHarness(
    val testScope: TestScope,
    val viewModel: RadioViewModel,
    val radio: FakeRadioRepository,
    val playback: FakePlaybackController,
) {
    fun offAir(): RadioOffAirUiState = viewModel.uiState.value.offAirState.shouldNotBeNull()

    suspend fun failStream() {
        playback.setStatus(PlaybackStatus.ERROR)
        playback.errors.emit(StreamError)
        settle()
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun settle() {
        repeat(SETTLE_ROUNDS) {
            Snapshot.sendApplyNotifications()
            testScope.runCurrent()
        }
    }
}

private const val SETTLE_ROUNDS = 5

private fun createHarness(
    testScope: TestScope,
    result: Either<AppError, List<RadioStation>> =
        listOf(station("a", 101.4), station("b", null)).right(),
    home: RadioCity? = null,
): RadioHarness {
    val dispatcher = StandardTestDispatcher(testScope.testScheduler)
    val radio = FakeRadioRepository(result, home)
    val playback = FakePlaybackController()
    val viewModel =
        RadioViewModel(
            radioRepository = radio,
            playbackController = playback,
            dispatchers =
                object : AppDispatchers {
                    override val main: CoroutineDispatcher = dispatcher
                    override val io: CoroutineDispatcher = dispatcher
                    override val default: CoroutineDispatcher = dispatcher
                },
            clockEpochMs = { 0L },
            scopeOverride = testScope.backgroundScope,
        )
    return RadioHarness(testScope, viewModel, radio, playback).also(RadioHarness::settle)
}

private fun station(id: String, frequencyMhz: Double?): RadioStation =
    RadioStation(
        id = id,
        name = "Station $id",
        streamUrl = "https://radio.example/$id",
        cityName = Jakarta.name,
        country = Jakarta.country,
        genre = "Jazz",
        frequencyMhz = frequencyMhz,
        subtitle = "",
        monogram = "S",
    )

private class FakeRadioRepository(
    var result: Either<AppError, List<RadioStation>>,
    private val home: RadioCity?,
) : RadioRepository {
    val requestedCityIds = mutableListOf<String>()

    override suspend fun cities(): List<RadioCity> = listOf(Jakarta, Deols)

    override suspend fun stationsForCity(city: RadioCity): Either<AppError, List<RadioStation>> {
        requestedCityIds += city.id
        return result
    }

    override suspend fun forYouStations(): Either<AppError, List<RadioStation>> = result

    override fun observeHomeCity(): Flow<RadioCity?> = flowOf(home)

    override suspend fun setHomeCityId(cityId: String?): Either<AppError.Storage, Unit> =
        Unit.right()

    override fun observeFavoriteStationIds(): Flow<Set<String>> = flowOf(emptySet())

    override suspend fun toggleFavoriteStation(stationId: String): Either<AppError.Storage, Unit> =
        Unit.right()
}

private class FakePlaybackController : PlaybackController {
    val playedTrackIds = mutableListOf<String>()
    override val state = MutableStateFlow(PlaybackState())
    override val errors = MutableSharedFlow<AppError.Playback>()
    override val queuePlayRequests: SharedFlow<Unit> = MutableSharedFlow()
    override var autoplayProvider: (() -> AutoplayContinuation?)? = null

    fun setStatus(status: PlaybackStatus) {
        state.update { it.copy(status = status) }
    }

    override fun playQueue(tracks: List<Track>, startIndex: Int, origin: PlaybackOrigin) {
        playedTrackIds += tracks[startIndex].id.value
        state.value =
            PlaybackState(status = PlaybackStatus.BUFFERING, currentTrack = tracks[startIndex])
    }

    override suspend fun restoreSavedQueue() = Unit

    override fun togglePlayPause() = Unit

    override fun play() = Unit

    override fun pause() = Unit

    override fun stop() = Unit

    override fun seekTo(positionMs: Long) = Unit

    override fun skipNext() = Unit

    override fun skipPrevious() = Unit

    override fun jumpToQueueIndex(index: Int) = Unit

    override fun enqueueTracks(tracks: List<Track>, playNext: Boolean) = Unit

    override fun playNext(track: Track) = Unit

    override fun removeFromQueue(index: Int) = Unit

    override fun moveQueueItem(fromIndex: Int, toIndex: Int) = Unit

    override fun toggleShuffle() = Unit

    override fun cycleRepeatMode() = Unit

    override fun setRepeatMode(mode: RepeatMode) = Unit
}
