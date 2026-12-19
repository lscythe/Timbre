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

import dev.lscythe.app.timbre.domain.library.collection.CollectionSort
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryViewModelTest :
    BehaviorSpec({
        Given("a collection with liked songs, playlists, an album and an artist") {
            When("opening the library") {
                Then("liked songs come first and the rest follow recent activity without tracks") {
                    runTest {
                        val harness = createHarness()
                        val collection = FakeLibraryCollectionRepository(savedCollection())
                        val viewModel = harness.newViewModel(collection)

                        harness.settle(viewModel) { state -> state.items.isNotEmpty() }

                        viewModel.uiState.value.keys() shouldContainExactly
                            listOf(
                                "liked",
                                "playlist:chill",
                                "artist:richter",
                                "playlist:pop",
                                "album:divenire",
                            )
                        viewModel.uiState.value.chip shouldBe null
                        viewModel.uiState.value.sort shouldBe CollectionSort.RECENT_ACTIVITY
                    }
                }

                Then("tracks stay out of the default list") {
                    runTest {
                        val harness = createHarness()
                        harness.syncLocal()
                        val tracks = harness.libraryRepository.observeTracks().first()
                        val collection =
                            FakeLibraryCollectionRepository(
                                savedCollection() + trackEntry(tracks.first(), savedAt = 900L),
                            )
                        val viewModel = harness.newViewModel(collection)

                        harness.settle(viewModel) { state -> state.items.isNotEmpty() }

                        viewModel.uiState.value.keys().none { key ->
                            key.startsWith("track:")
                        } shouldBe true
                    }
                }
            }

            When("selecting chips and sub chips") {
                Then("the Playlists chip lists liked songs and playlists") {
                    runTest {
                        val harness = createHarness()
                        val viewModel =
                            harness.newViewModel(FakeLibraryCollectionRepository(savedCollection()))

                        viewModel.onChipSelected(LibraryChip.PLAYLISTS)
                        harness.settle(viewModel) { state ->
                            state.chip == LibraryChip.PLAYLISTS && state.items.isNotEmpty()
                        }

                        viewModel.uiState.value.keys() shouldContainExactly
                            listOf("liked", "playlist:pop", "playlist:chill")
                    }
                }

                Then("the Albums and Artists chips list only their own entries") {
                    runTest {
                        val harness = createHarness()
                        val viewModel =
                            harness.newViewModel(FakeLibraryCollectionRepository(savedCollection()))

                        viewModel.onChipSelected(LibraryChip.ALBUMS)
                        harness.settle(viewModel) { state ->
                            state.chip == LibraryChip.ALBUMS && state.items.isNotEmpty()
                        }
                        viewModel.uiState.value.keys() shouldContainExactly listOf("album:divenire")

                        viewModel.onChipSelected(LibraryChip.ARTISTS)
                        harness.settle(viewModel) { state ->
                            state.chip == LibraryChip.ARTISTS &&
                                state.keys() == listOf("artist:richter")
                        }
                        viewModel.uiState.value.keys() shouldContainExactly listOf("artist:richter")
                    }
                }

                Then("Downloads offers sub chips and a sub chip narrows the list") {
                    runTest {
                        val harness = createHarness()
                        harness.syncLocal()
                        val tracks = harness.libraryRepository.observeTracks().first()
                        val downloads =
                            listOf(
                                trackEntry(tracks.first(), savedAt = 50L),
                                PopPlaylist,
                                DivenireAlbum,
                            )
                        val viewModel =
                            harness.newViewModel(
                                FakeLibraryCollectionRepository(downloads = downloads),
                            )

                        viewModel.onChipSelected(LibraryChip.DOWNLOADS)
                        harness.settle(viewModel) { state -> state.items.size == 3 }
                        viewModel.uiState.value.subChips shouldContainExactly
                            listOf(
                                LibrarySubChip.PLAYLISTS,
                                LibrarySubChip.SONGS,
                                LibrarySubChip.ALBUMS,
                            )

                        viewModel.onSubChipSelected(LibrarySubChip.PLAYLISTS)
                        harness.settle(viewModel) { state -> state.items.size == 1 }
                        viewModel.uiState.value.keys() shouldContainExactly listOf("playlist:pop")
                        viewModel.uiState.value.subChip shouldBe LibrarySubChip.PLAYLISTS
                    }
                }

                Then("selecting the active sub chip again unselects only the sub chip") {
                    runTest {
                        val harness = createHarness()
                        val viewModel =
                            harness.newViewModel(
                                FakeLibraryCollectionRepository(
                                    downloads = listOf(PopPlaylist, DivenireAlbum),
                                ),
                            )

                        viewModel.onChipSelected(LibraryChip.DOWNLOADS)
                        viewModel.onSubChipSelected(LibrarySubChip.ALBUMS)
                        harness.settle(viewModel) { state ->
                            state.subChip == LibrarySubChip.ALBUMS
                        }

                        viewModel.onSubChipSelected(LibrarySubChip.ALBUMS)
                        harness.settle(viewModel) { state -> state.subChip == null }

                        viewModel.uiState.value.chip shouldBe LibraryChip.DOWNLOADS
                        viewModel.uiState.value.items.size shouldBe 2
                    }
                }

                Then("clearing the chip resets both chip and sub chip") {
                    runTest {
                        val harness = createHarness()
                        val viewModel =
                            harness.newViewModel(
                                FakeLibraryCollectionRepository(
                                    saved = savedCollection(),
                                    downloads = listOf(PopPlaylist),
                                ),
                            )

                        viewModel.onChipSelected(LibraryChip.DOWNLOADS)
                        viewModel.onSubChipSelected(LibrarySubChip.PLAYLISTS)
                        harness.settle(viewModel) { state -> state.subChip != null }

                        viewModel.onChipCleared()
                        harness.settle(viewModel) { state ->
                            state.chip == null && state.items.size == 5
                        }

                        viewModel.uiState.value.subChip shouldBe null
                        viewModel.uiState.value.keys().size shouldBe 5
                    }
                }

                Then("Device files lists songs and sub chips narrow to albums and artists") {
                    runTest {
                        val harness = createHarness()
                        harness.syncLocal()
                        val tracks = harness.libraryRepository.observeTracks().first()
                        val device =
                            tracks.map { track -> trackEntry(track, savedAt = 1L) } +
                                DivenireAlbum +
                                RichterArtist
                        val viewModel =
                            harness.newViewModel(
                                FakeLibraryCollectionRepository(deviceFiles = device),
                            )

                        viewModel.onChipSelected(LibraryChip.DEVICE_FILES)
                        harness.settle(viewModel) { state -> state.items.size == tracks.size }
                        viewModel.uiState.value.subChips shouldContainExactly
                            listOf(
                                LibrarySubChip.PLAYLISTS,
                                LibrarySubChip.ALBUMS,
                                LibrarySubChip.ARTISTS,
                            )

                        viewModel.onSubChipSelected(LibrarySubChip.ARTISTS)
                        harness.settle(viewModel) { state ->
                            state.keys() == listOf("artist:richter")
                        }

                        viewModel.uiState.value.keys() shouldContainExactly listOf("artist:richter")
                    }
                }
            }
        }

        Given("sort options per view") {
            When("choosing a view") {
                Then("each view offers its own options and defaults to the first") {
                    runTest {
                        val harness = createHarness()
                        val viewModel = harness.newViewModel(FakeLibraryCollectionRepository())

                        harness.settle(viewModel) { state -> state.sortOptions.isNotEmpty() }
                        viewModel.uiState.value.sortOptions shouldContainExactly
                            listOf(
                                CollectionSort.RECENT_ACTIVITY,
                                CollectionSort.RECENTLY_SAVED,
                                CollectionSort.RECENTLY_PLAYED,
                                CollectionSort.TITLE_ASCENDING,
                                CollectionSort.TITLE_DESCENDING,
                            )

                        viewModel.onChipSelected(LibraryChip.PLAYLISTS)
                        harness.settle(viewModel) { state -> state.chip == LibraryChip.PLAYLISTS }
                        viewModel.uiState.value.sortOptions shouldContainExactly
                            listOf(
                                CollectionSort.RECENTLY_SAVED,
                                CollectionSort.TITLE_ASCENDING,
                                CollectionSort.TITLE_DESCENDING,
                            )

                        viewModel.onChipSelected(LibraryChip.DEVICE_FILES)
                        harness.settle(viewModel) { state ->
                            state.chip == LibraryChip.DEVICE_FILES
                        }
                        viewModel.uiState.value.sortOptions shouldContainExactly
                            listOf(
                                CollectionSort.RECENTLY_ADDED,
                                CollectionSort.TITLE_ASCENDING,
                                CollectionSort.TITLE_DESCENDING,
                            )
                        viewModel.uiState.value.sort shouldBe CollectionSort.RECENTLY_ADDED
                    }
                }

                Then("a stored sort that the view does not offer falls back to the default") {
                    runTest {
                        val harness = createHarness()
                        harness.stateStore.setState(
                            LibrarySortsKey,
                            mapOf("DEFAULT" to CollectionSort.RECENTLY_ADDED.name),
                        )
                        val viewModel = harness.newViewModel(FakeLibraryCollectionRepository())

                        harness.settle(viewModel) { state -> state.sortOptions.isNotEmpty() }

                        viewModel.uiState.value.sort shouldBe CollectionSort.RECENT_ACTIVITY
                    }
                }
            }

            When("picking a sort") {
                Then("it applies to the list and is remembered per view") {
                    runTest {
                        val harness = createHarness()
                        val viewModel =
                            harness.newViewModel(FakeLibraryCollectionRepository(savedCollection()))

                        viewModel.onSortSelected(CollectionSort.TITLE_ASCENDING)
                        harness.settle(viewModel) { state ->
                            state.sort == CollectionSort.TITLE_ASCENDING && state.items.isNotEmpty()
                        }
                        viewModel.uiState.value.keys() shouldContainExactly
                            listOf(
                                "liked",
                                "playlist:chill",
                                "album:divenire",
                                "artist:richter",
                                "playlist:pop",
                            )

                        viewModel.onChipSelected(LibraryChip.ALBUMS)
                        harness.settle(viewModel) { state -> state.chip == LibraryChip.ALBUMS }
                        viewModel.uiState.value.sort shouldBe CollectionSort.RECENTLY_SAVED

                        viewModel.onChipCleared()
                        harness.settle(viewModel) { state -> state.chip == null }
                        viewModel.uiState.value.sort shouldBe CollectionSort.TITLE_ASCENDING
                        harness.stateStore.getState(LibrarySortsKey).value shouldBe
                            mapOf("DEFAULT" to CollectionSort.TITLE_ASCENDING.name)
                    }
                }

                Then("a sort the view does not offer is ignored") {
                    runTest {
                        val harness = createHarness()
                        val viewModel = harness.newViewModel(FakeLibraryCollectionRepository())

                        viewModel.onChipSelected(LibraryChip.PLAYLISTS)
                        viewModel.onSortSelected(CollectionSort.RECENTLY_ADDED)
                        harness.settle(viewModel) { state -> state.chip == LibraryChip.PLAYLISTS }

                        viewModel.uiState.value.sort shouldBe CollectionSort.RECENTLY_SAVED
                    }
                }
            }

            When("switching between grid and list") {
                Then("the layout is shared across every view") {
                    runTest {
                        val harness = createHarness()
                        val viewModel = harness.newViewModel(FakeLibraryCollectionRepository())

                        viewModel.onLayoutSelected(LibraryLayout.GRID)
                        viewModel.onChipSelected(LibraryChip.ARTISTS)
                        harness.settle(viewModel) { state ->
                            state.layout == LibraryLayout.GRID && state.chip == LibraryChip.ARTISTS
                        }

                        viewModel.uiState.value.layout shouldBe LibraryLayout.GRID
                        harness.stateStore.getState(LibraryLayoutKey).value shouldBe
                            LibraryLayout.GRID.name
                    }
                }
            }
        }

        Given("a search query") {
            When("typing it") {
                Then("only saved entries are filtered by title and by artist name") {
                    runTest {
                        val harness = createHarness()
                        val viewModel =
                            harness.newViewModel(FakeLibraryCollectionRepository(savedCollection()))

                        viewModel.onSearchQueryChanged("pop")
                        harness.settle(viewModel) { state ->
                            state.keys() == listOf("playlist:pop")
                        }
                        viewModel.uiState.value.keys() shouldContainExactly listOf("playlist:pop")

                        viewModel.onSearchQueryChanged("EINAUDI")
                        harness.settle(viewModel) { state ->
                            state.keys() == listOf("album:divenire")
                        }
                        viewModel.uiState.value.keys() shouldContainExactly listOf("album:divenire")

                        viewModel.onSearchQueryChanged("nothing like this")
                        harness.settle(viewModel) { state -> state.items.isEmpty() }
                        viewModel.uiState.value.emptyState shouldBe LibraryEmptyState.NO_MATCHES
                    }
                }
            }
        }

        Given("the floating button") {
            When("moving between views") {
                Then("it is New, Shuffle all or hidden depending on the view") {
                    runTest {
                        val harness = createHarness()
                        val viewModel = harness.newViewModel(FakeLibraryCollectionRepository())

                        harness.settle(viewModel) { state -> state.sortOptions.isNotEmpty() }
                        viewModel.uiState.value.fab shouldBe LibraryFabKind.NEW

                        viewModel.onChipSelected(LibraryChip.PLAYLISTS)
                        harness.settle(viewModel) { state -> state.chip == LibraryChip.PLAYLISTS }
                        viewModel.uiState.value.fab shouldBe LibraryFabKind.NEW

                        viewModel.onChipSelected(LibraryChip.SONGS)
                        harness.settle(viewModel) { state -> state.chip == LibraryChip.SONGS }
                        viewModel.uiState.value.fab shouldBe LibraryFabKind.SHUFFLE_ALL

                        viewModel.onChipSelected(LibraryChip.ALBUMS)
                        harness.settle(viewModel) { state -> state.chip == LibraryChip.ALBUMS }
                        viewModel.uiState.value.fab shouldBe LibraryFabKind.NONE

                        viewModel.onChipSelected(LibraryChip.DEVICE_FILES)
                        harness.settle(viewModel) { state ->
                            state.chip == LibraryChip.DEVICE_FILES
                        }
                        viewModel.uiState.value.fab shouldBe LibraryFabKind.SHUFFLE_ALL

                        viewModel.onSubChipSelected(LibrarySubChip.ALBUMS)
                        harness.settle(viewModel) { state ->
                            state.subChip == LibrarySubChip.ALBUMS
                        }
                        viewModel.uiState.value.fab shouldBe LibraryFabKind.NONE

                        viewModel.onChipSelected(LibraryChip.DOWNLOADS)
                        harness.settle(viewModel) { state -> state.chip == LibraryChip.DOWNLOADS }
                        viewModel.uiState.value.fab shouldBe LibraryFabKind.NONE
                    }
                }
            }
        }

        Given("views without content") {
            When("opening Podcasts") {
                Then("it shows the coming soon state and no sort row") {
                    runTest {
                        val harness = createHarness()
                        val viewModel =
                            harness.newViewModel(FakeLibraryCollectionRepository(savedCollection()))

                        viewModel.onChipSelected(LibraryChip.PODCASTS)
                        harness.settle(viewModel) { state ->
                            state.emptyState == LibraryEmptyState.PODCASTS
                        }

                        viewModel.uiState.value.items.size shouldBe 0
                        viewModel.uiState.value.hasSortRow shouldBe false
                    }
                }
            }

            When("opening Device files playlists") {
                Then("it explains that no playlists exist on the device") {
                    runTest {
                        val harness = createHarness()
                        val viewModel =
                            harness.newViewModel(
                                FakeLibraryCollectionRepository(
                                    deviceFiles = listOf(DivenireAlbum),
                                ),
                            )

                        viewModel.onChipSelected(LibraryChip.DEVICE_FILES)
                        viewModel.onSubChipSelected(LibrarySubChip.PLAYLISTS)
                        harness.settle(viewModel) { state ->
                            state.emptyState == LibraryEmptyState.NO_DEVICE_PLAYLISTS
                        }

                        viewModel.uiState.value.emptyState shouldBe
                            LibraryEmptyState.NO_DEVICE_PLAYLISTS
                    }
                }
            }

            When("nothing is saved, downloaded or on the device") {
                Then("each view shows its own empty state") {
                    runTest {
                        val harness = createHarness()
                        val viewModel = harness.newViewModel(FakeLibraryCollectionRepository())

                        harness.settle(viewModel) { state ->
                            state.emptyState == LibraryEmptyState.NOTHING_SAVED
                        }
                        viewModel.uiState.value.emptyState shouldBe LibraryEmptyState.NOTHING_SAVED

                        viewModel.onChipSelected(LibraryChip.DOWNLOADS)
                        harness.settle(viewModel) { state ->
                            state.emptyState == LibraryEmptyState.NO_DOWNLOADS
                        }
                        viewModel.uiState.value.emptyState shouldBe LibraryEmptyState.NO_DOWNLOADS

                        viewModel.onChipSelected(LibraryChip.DEVICE_FILES)
                        harness.settle(viewModel) { state ->
                            state.emptyState == LibraryEmptyState.NO_DEVICE_FILES
                        }
                        viewModel.uiState.value.emptyState shouldBe
                            LibraryEmptyState.NO_DEVICE_FILES
                    }
                }
            }
        }
    })
