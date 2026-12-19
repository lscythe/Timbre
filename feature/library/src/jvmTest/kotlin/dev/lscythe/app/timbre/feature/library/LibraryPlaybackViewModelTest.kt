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

import dev.lscythe.app.timbre.core.model.AlbumId
import dev.lscythe.app.timbre.core.model.PlaybackOrigin
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.ui.LibraryOriginJump
import dev.lscythe.app.timbre.core.ui.LibraryOriginJumpKey
import dev.lscythe.app.timbre.domain.library.collection.CollectionSort
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryPlaybackViewModelTest :
    BehaviorSpec({
        Given("whether any source holds tracks") {
            When("no source has synced a track") {
                Then("the flag reports there are no tracks") {
                    runTest {
                        val harness = createHarness()
                        val viewModel = harness.newViewModel(FakeLibraryCollectionRepository())

                        harness.settle(viewModel) { state -> !state.hasTracksInAnySource }

                        viewModel.uiState.value.hasTracksInAnySource shouldBe false
                    }
                }
            }

            When("a source has synced tracks") {
                Then("the flag reports tracks exist") {
                    runTest {
                        val harness = createHarness()
                        harness.syncLocal()
                        val viewModel = harness.newViewModel(FakeLibraryCollectionRepository())

                        harness.settle(viewModel) { state -> state.hasTracksInAnySource }

                        viewModel.uiState.value.hasTracksInAnySource shouldBe true
                    }
                }
            }
        }

        Given("liked tracks in the Songs view") {
            When("tapping a track") {
                Then("the visible list plays from that track with the liked songs origin") {
                    runTest {
                        val harness = createHarness()
                        harness.syncLocal()
                        val tracks = harness.libraryRepository.observeTracks().first()
                        val collection =
                            FakeLibraryCollectionRepository(
                                tracks.map { track -> trackEntry(track, savedAt = 1L) },
                            )
                        val viewModel = harness.newViewModel(collection)

                        viewModel.onChipSelected(LibraryChip.SONGS)
                        viewModel.onSortSelected(CollectionSort.TITLE_ASCENDING)
                        harness.settle(viewModel) { state -> state.items.size == tracks.size }
                        val titles = viewModel.uiState.value.items.map { item -> item.key }
                        val second = tracks.first { track ->
                            "track:${track.id.value}" == titles[1]
                        }

                        viewModel.onTrackClicked(second.id)
                        harness.settle(viewModel) { state ->
                            state.currentlyPlayingTrackId == second.id
                        }

                        harness.playbackController.state.value.currentTrack?.id shouldBe second.id
                        harness.playbackController.state.value.queue.items.map { item ->
                            "track:${item.trackId.value}"
                        } shouldContainExactly titles
                        harness.playbackController.state.value.queue.origin shouldBe
                            PlaybackOrigin.LikedSongs
                    }
                }

                Then("a track that is not listed starts nothing") {
                    runTest {
                        val harness = createHarness()
                        val viewModel = harness.newViewModel(FakeLibraryCollectionRepository())

                        viewModel.onTrackClicked(TrackId("missing"))
                        harness.settle(viewModel) { true }

                        harness.playbackController.state.value.currentTrack shouldBe null
                    }
                }
            }

            When("choosing Shuffle all") {
                Then("every visible track is queued") {
                    runTest {
                        val harness = createHarness()
                        harness.syncLocal()
                        val tracks = harness.libraryRepository.observeTracks().first()
                        val collection =
                            FakeLibraryCollectionRepository(
                                tracks.map { track -> trackEntry(track, savedAt = 1L) },
                            )
                        val viewModel = harness.newViewModel(collection)

                        viewModel.onChipSelected(LibraryChip.SONGS)
                        harness.settle(viewModel) { state -> state.items.size == tracks.size }

                        viewModel.onShuffleAll()
                        harness.settle(viewModel) { state -> state.currentlyPlayingTrackId != null }

                        harness.playbackController.state.value.queue.items
                            .map { item -> item.trackId }
                            .shouldContainExactlyInAnyOrder(tracks.map { track -> track.id })
                    }
                }
            }
        }

        Given("a pending jump from the player") {
            When("the jump targets songs") {
                Then("the Songs chip is selected and the jump is cleared") {
                    runTest {
                        val harness = createHarness()
                        val viewModel = harness.newViewModel(FakeLibraryCollectionRepository())

                        harness.stateStore.setState(LibraryOriginJumpKey, LibraryOriginJump.Songs)
                        harness.settle(viewModel) { state -> state.chip == LibraryChip.SONGS }

                        viewModel.uiState.value.chip shouldBe LibraryChip.SONGS
                        harness.stateStore.getState(LibraryOriginJumpKey).value shouldBe null
                    }
                }
            }

            When("the jump targets a search") {
                Then("the query is set on the default view") {
                    runTest {
                        val harness = createHarness()
                        val viewModel = harness.newViewModel(FakeLibraryCollectionRepository())
                        viewModel.onChipSelected(LibraryChip.ALBUMS)

                        harness.stateStore.setState(
                            LibraryOriginJumpKey,
                            LibraryOriginJump.Search("Einaudi"),
                        )
                        harness.settle(viewModel) { state ->
                            state.searchQuery == "Einaudi" && state.chip == null
                        }

                        viewModel.uiState.value.searchQuery shouldBe "Einaudi"
                        viewModel.uiState.value.chip shouldBe null
                    }
                }
            }

            When("the jump targets an album") {
                Then("an effect asks the route to open that album") {
                    runTest {
                        val harness = createHarness()
                        val viewModel = harness.newViewModel(FakeLibraryCollectionRepository())
                        val effects = mutableListOf<LibraryEffect>()
                        val collector = backgroundScope.launch {
                            viewModel.effects.collect { effect -> effects += effect }
                        }
                        advanceUntilIdle()

                        harness.stateStore.setState(
                            LibraryOriginJumpKey,
                            LibraryOriginJump.Album(AlbumId("divenire"), "Divenire"),
                        )
                        harness.settle(viewModel) { effects.isNotEmpty() }

                        effects shouldContainExactly
                            listOf(LibraryEffect.OpenAlbum(AlbumId("divenire")))
                        harness.stateStore.getState(LibraryOriginJumpKey).value shouldBe null
                        collector.cancel()
                    }
                }
            }
        }
    })
