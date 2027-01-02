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

package dev.lscythe.app.timbre.feature.player.lyrics

import androidx.compose.runtime.snapshots.Snapshot
import arrow.core.left
import dev.lscythe.app.timbre.core.common.AppDispatchers
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.model.Lyrics
import dev.lscythe.app.timbre.core.model.LyricsLine
import dev.lscythe.app.timbre.core.model.LyricsSettings
import dev.lscythe.app.timbre.core.model.LyricsSource
import dev.lscythe.app.timbre.core.model.PlaybackState
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.domain.lyrics.LyricsResult
import dev.lscythe.app.timbre.domain.lyrics.TrackLyrics
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

private val Song =
    Track(id = TrackId("a"), title = "Harbour Lights", artistDisplayName = "M", durationMs = 1_000)

private val Station =
    Track(id = TrackId("radio:x"), title = "FM", artistDisplayName = "", durationMs = 0)

private val Synced =
    Lyrics(source = LyricsSource.LRCLIB, lines = listOf(LyricsLine("one", startMs = 1_000)))

class LyricsViewModelTest :
    BehaviorSpec({
        Given("the lyrics screen is not shown") {
            When("a song plays") {
                Then("nothing is looked up") {
                    runTest {
                        val harness = harness()
                        harness.play(Song)

                        harness.lyrics.observed.shouldBeEmpty()
                    }
                }
            }
        }

        Given("the lyrics screen is shown") {
            When("a song plays and then the screen is hidden") {
                Then("only the song shown is looked up") {
                    runTest {
                        val harness = harness()
                        harness.viewModel.onVisible(true)
                        harness.play(Song)
                        harness.viewModel.onVisible(false)
                        harness.play(Song.copy(id = TrackId("b")))

                        harness.lyrics.observed shouldContainExactly listOf(TrackId("a"))
                        harness.lyrics.lookedUpEverySource.shouldBeEmpty()
                    }
                }
            }

            When("radio plays") {
                Then("nothing is looked up") {
                    runTest {
                        val harness = harness()
                        harness.viewModel.onVisible(true)
                        harness.play(Station)

                        harness.lyrics.observed.shouldBeEmpty()
                    }
                }
            }

            When("the next song has not loaded yet") {
                Then("the previous lyrics are not shown for it") {
                    runTest {
                        val harness = harness()
                        harness.lyrics.lyricsFor(Song.id).value = found()
                        harness.viewModel.onVisible(true)
                        harness.play(Song)
                        harness.lyrics.silentTracks += TrackId("b")
                        harness.play(Song.copy(id = TrackId("b")))

                        harness.content shouldBe LyricsContent.Loading
                    }
                }
            }

            When("lookup was never asked and the song has no own lyrics") {
                Then("it asks, naming the switched on services, and remembers no") {
                    runTest {
                        val harness = harness()
                        harness.lyrics.lyricsFor(Song.id).value =
                            TrackLyrics(mapOf(LyricsSource.OWN to LyricsResult.NotFound))
                        harness.viewModel.onVisible(true)
                        harness.play(Song)

                        harness.content shouldBe
                            LyricsContent.Consent(
                                persistentListOf(
                                    LyricsSource.UNISON,
                                    LyricsSource.LRCLIB,
                                ),
                            )

                        harness.viewModel.onSetOnlineLookup(false)
                        harness.settle()

                        harness.settings.settings.value.isOnlineLookupEnabled shouldBe false
                        harness.content shouldBe LyricsContent.NotFound(isLookupOffered = true)
                    }
                }
            }

            When("lyrics are found") {
                Then("shows them and seeks to a line with the offset") {
                    runTest {
                        val harness = harness()
                        harness.lyrics.lyricsFor(Song.id).value = found(offsetMs = 200)
                        harness.viewModel.onVisible(true)
                        harness.play(Song.copy(artworkUri = "cover://a"))

                        val content = harness.content.shouldBeInstanceOf<LyricsContent.Found>()
                        content.source shouldBe LyricsSource.LRCLIB
                        harness.viewModel.uiState.value.artworkUri shouldBe "cover://a"

                        harness.viewModel.onSeekToLine(content.lines.first())
                        harness.viewModel.onStepOffset(1)
                        harness.settle()

                        harness.controller.seeks shouldContainExactly listOf(1_200L)
                        harness.lyrics.offsets shouldContainExactly listOf(Song.id to 300L)
                    }
                }
            }

            When("the source sheet opens") {
                Then("looks up every source and lists the usable ones") {
                    runTest {
                        val harness = harness(LyricsSettings(isOnlineLookupEnabled = true))
                        harness.lyrics.lyricsFor(Song.id).value = found()
                        harness.viewModel.onVisible(true)
                        harness.play(Song)
                        harness.viewModel.onOpenSources()
                        harness.settle()

                        harness.lyrics.lookedUpEverySource shouldContainExactly listOf(Song.id)
                        harness.viewModel.uiState.value.sourceRows.map { row ->
                            Triple(row.source, row.isSelected, row.isSelectable)
                        } shouldContainExactly
                            listOf(
                                Triple(LyricsSource.OWN, false, false),
                                Triple(LyricsSource.UNISON, false, false),
                                Triple(LyricsSource.LRCLIB, true, true),
                            )
                    }
                }
            }

            When("the choice cannot be saved") {
                Then("it says why") {
                    runTest {
                        val harness = harness()
                        harness.lyrics.chooseResult =
                            AppError.Storage.DatabaseFailure("disk full").left()
                        harness.viewModel.onVisible(true)
                        harness.play(Song)
                        harness.viewModel.onChooseSource(LyricsSource.LRCLIB)
                        harness.settle()

                        harness.messages shouldContainExactly listOf(UiText.Dynamic("disk full"))
                    }
                }
            }
        }
    })

private fun found(offsetMs: Long = 0) =
    TrackLyrics(
        results = mapOf(LyricsSource.LRCLIB to LyricsResult.Found(Synced)),
        shownSource = LyricsSource.LRCLIB,
        offsetMs = offsetMs,
    )

@OptIn(ExperimentalCoroutinesApi::class)
private class Harness(
    private val testScope: TestScope,
    val lyrics: FakeLyricsRepository,
    val settings: FakeLyricsSettingsRepository,
    val controller: FakePlaybackController,
    val viewModel: LyricsViewModel,
    val messages: List<UiText>,
) {
    val content: LyricsContent
        get() = viewModel.uiState.value.content

    fun play(track: Track) {
        controller.state.value = PlaybackState(currentTrack = track)
        settle()
    }

    fun settle() {
        repeat(20) {
            Snapshot.sendApplyNotifications()
            testScope.runCurrent()
        }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
private fun TestScope.harness(settings: LyricsSettings = LyricsSettings()): Harness {
    val dispatcher = StandardTestDispatcher(testScheduler)
    val dispatchers =
        object : AppDispatchers {
            override val main: CoroutineDispatcher = dispatcher
            override val io: CoroutineDispatcher = dispatcher
            override val default: CoroutineDispatcher = dispatcher
        }
    val lyrics = FakeLyricsRepository()
    val settingsRepository = FakeLyricsSettingsRepository(settings = settings)
    val controller = FakePlaybackController()
    val viewModel =
        LyricsViewModel(
            lyricsRepository = lyrics,
            settingsRepository = settingsRepository,
            playbackController = controller,
            dispatchers = dispatchers,
            scope = backgroundScope,
        )
    val messages = mutableListOf<UiText>()
    backgroundScope.launch(dispatcher) { viewModel.messages.collect { messages += it } }
    return Harness(this, lyrics, settingsRepository, controller, viewModel, messages)
}
