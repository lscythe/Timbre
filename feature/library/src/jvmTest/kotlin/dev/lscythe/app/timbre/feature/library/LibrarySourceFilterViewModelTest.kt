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

package dev.lscythe.app.timbre.feature.library

import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.ui.state.LibraryOriginJump
import dev.lscythe.app.timbre.core.ui.state.LibraryOriginJumpKey
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.collections.shouldNotBeEmpty
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

private fun List<Track>.asCollection() =
    FakeLibraryCollectionRepository(map { track -> trackEntry(track, savedAt = 1L) })

private fun Track.isOnServer() = sources.any { source -> source.sourceId == TestServerSourceId }

@OptIn(ExperimentalCoroutinesApi::class)
class LibrarySourceFilterViewModelTest :
    BehaviorSpec({
        Given("songs from the phone and an enabled server") {
            When("choosing the server and shuffling") {
                Then("only songs the server holds are shown and queued") {
                    runTest {
                        val harness = createHarness()
                        harness.syncBothSources()
                        val tracks = harness.libraryRepository.observeTracks().first()
                        val serverTrackIds = tracks.filter(Track::isOnServer).map(Track::id)
                        serverTrackIds.shouldNotBeEmpty()
                        val viewModel = harness.newViewModel(tracks.asCollection())
                        viewModel.onChipSelected(LibraryChip.SONGS)
                        harness.settle(viewModel) { state -> state.sources.size == 2 }

                        viewModel.onSourceSelected(TestServerSourceId)
                        harness.settle(viewModel) { state -> state.selectedSource != null }
                        viewModel.onShuffleAll()
                        harness.settle(viewModel) { state -> state.currentlyPlayingTrackId != null }

                        viewModel.uiState.value.keys() shouldContainExactlyInAnyOrder
                            serverTrackIds.map { trackId -> "track:${trackId.value}" }
                        harness.playbackController.state.value.queue.items
                            .map { item -> item.trackId }
                            .shouldContainExactlyInAnyOrder(serverTrackIds)
                    }
                }
            }

            When("the library is opened again after choosing the server") {
                Then("the choice is kept until all sources is chosen") {
                    runTest {
                        val harness = createHarness()
                        harness.syncBothSources()
                        val tracks = harness.libraryRepository.observeTracks().first()
                        harness
                            .newViewModel(tracks.asCollection())
                            .onSourceSelected(TestServerSourceId)

                        val reopened = harness.newViewModel(tracks.asCollection())
                        harness.settle(reopened) { state -> state.selectedSource != null }
                        reopened.uiState.value.selectedSource?.id shouldBe TestServerSourceId

                        reopened.onSourceSelected(null)
                        harness.settle(reopened) { state -> state.selectedSource == null }
                        reopened.uiState.value.selectedSource shouldBe null
                    }
                }
            }

            When("the player jumps to the songs list") {
                Then("the source filter is cleared") {
                    runTest {
                        val harness = createHarness()
                        harness.syncBothSources()
                        val viewModel = harness.newViewModel(FakeLibraryCollectionRepository())
                        viewModel.onSourceSelected(TestServerSourceId)
                        harness.settle(viewModel) { state -> state.selectedSource != null }
                        viewModel.uiState.value.selectedSource?.id shouldBe TestServerSourceId

                        harness.stateStore[LibraryOriginJumpKey] = LibraryOriginJump.Songs
                        harness.settle(viewModel) { state ->
                            state.chip == LibraryChip.SONGS && state.selectedSource == null
                        }

                        viewModel.uiState.value.selectedSource shouldBe null
                    }
                }
            }
        }

        Given("songs from the phone only") {
            When("opening the library") {
                Then("no source filter is offered") {
                    runTest {
                        val harness = createHarness()
                        harness.syncLocal()
                        val viewModel =
                            harness.newViewModel(FakeLibraryCollectionRepository(savedCollection()))

                        harness.settle(viewModel) { state -> state.items.isNotEmpty() }

                        viewModel.uiState.value.sources.shouldBeEmpty()
                        viewModel.uiState.value.items
                            .flatMap { item -> item.sourceBadges }
                            .shouldContainExactly(emptyList())
                    }
                }
            }
        }
    })
