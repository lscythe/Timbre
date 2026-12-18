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

import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.library_source_all
import dev.lscythe.app.timbre.core.i18n.library_source_phone
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest

private const val MERGED_LIBRARY_TRACK_COUNT = 4
private const val SERVER_TRACK_COUNT = 2

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryViewModelSourceScopeTest :
    BehaviorSpec({
        Given("a library holding only phone tracks") {
            When("reading the source scope options") {
                Then("no scope is offered") {
                    runTest {
                        val harness = createHarness()
                        harness.scanAndSettle(expectedTrackCount = SampleTracks.size)

                        harness.viewModel.uiState.value.sourceScopeOptions.shouldBeEmpty()
                        harness.viewModel.uiState.value.selectedSourceScope shouldBe null
                    }
                }
            }

            When("a stored scope exists but only one source holds tracks") {
                Then("the stored scope is ignored") {
                    runTest {
                        val harness = createHarness()
                        harness.stateStore.setState(
                            LibrarySourceScopeKey,
                            TestServerSourceId.value,
                        )
                        harness.scanAndSettle(expectedTrackCount = SampleTracks.size)

                        harness.viewModel.uiState.value.tracks shouldHaveSize SampleTracks.size
                    }
                }
            }
        }

        Given("a library synced from a phone and a server") {
            When("both sources hold tracks") {
                Then("the options list All, the phone and the server account name") {
                    runTest {
                        val harness = createHarness()
                        harness.syncBothSources()

                        val state = harness.viewModel.uiState.value
                        state.sourceScopeOptions
                            .map { option -> option.label }
                            .shouldContainExactly(
                                UiText.Resource(I18nRes.string.library_source_all),
                                UiText.Resource(I18nRes.string.library_source_phone),
                                UiText.Dynamic(TestServerDisplayName),
                            )
                        state.selectedSourceScope?.sourceId shouldBe null
                        state.tracks shouldHaveSize MERGED_LIBRARY_TRACK_COUNT
                    }
                }
            }

            When("selecting the server") {
                Then("tracks, albums and artists are scoped to the server") {
                    runTest {
                        val harness = createHarness()
                        harness.syncBothSources()

                        harness.viewModel.onSourceScopeSelected(TestServerSourceId)
                        harness.settleUiState { state -> state.tracks.size == SERVER_TRACK_COUNT }

                        val state = harness.viewModel.uiState.value
                        state.selectedSourceScope?.sourceId shouldBe TestServerSourceId
                        state.tracks
                            .map { track -> track.title }
                            .shouldContainExactlyInAnyOrder("Nuvole Bianche", "Salt Road")
                        state.albums
                            .map { album -> album.title }
                            .shouldContainExactlyInAnyOrder("Una Mattina", "Salt Flats")
                        state.artists
                            .map { artist -> artist.name }
                            .shouldContainExactlyInAnyOrder("Ludovico Einaudi", "Other Band")
                    }
                }
            }

            When("selecting the phone") {
                Then("server only entries disappear") {
                    runTest {
                        val harness = createHarness()
                        harness.syncBothSources()

                        harness.viewModel.onSourceScopeSelected(TestLocalSourceId)
                        harness.settleUiState { state -> state.tracks.size == SampleTracks.size }

                        harness.viewModel.uiState.value.tracks
                            .map { track -> track.title }
                            .shouldContainExactlyInAnyOrder(
                                "Nuvole Bianche",
                                "Divenire",
                                "On the Nature of Daylight",
                            )
                    }
                }
            }

            When("choosing All again") {
                Then("every track returns") {
                    runTest {
                        val harness = createHarness()
                        harness.syncBothSources()
                        harness.viewModel.onSourceScopeSelected(TestServerSourceId)
                        harness.settleUiState { state -> state.tracks.size == SERVER_TRACK_COUNT }

                        harness.viewModel.onSourceScopeSelected(null)
                        harness.settleUiState { state ->
                            state.tracks.size == MERGED_LIBRARY_TRACK_COUNT
                        }

                        harness.stateStore.getState(LibrarySourceScopeKey).value shouldBe ""
                    }
                }
            }

            When("the stored scope points at a source that disappears") {
                Then("the library falls back to All") {
                    runTest {
                        val harness = createHarness()
                        harness.syncBothSources()
                        harness.viewModel.onSourceScopeSelected(TestServerSourceId)
                        harness.settleUiState { state -> state.tracks.size == SERVER_TRACK_COUNT }

                        harness.libraryRepository.removeSourceCatalog(TestServerSourceId)
                        harness.settleUiState { state -> state.tracks.size == SampleTracks.size }

                        harness.viewModel.uiState.value.tracks shouldHaveSize SampleTracks.size
                        harness.viewModel.uiState.value.selectedSourceScope shouldBe null
                    }
                }
            }

            When("a new view model is created over the same StateStore") {
                Then("the selected scope survives") {
                    runTest {
                        val harness = createHarness()
                        harness.syncBothSources()
                        harness.viewModel.onSourceScopeSelected(TestServerSourceId)
                        harness.settleUiState { state -> state.tracks.size == SERVER_TRACK_COUNT }

                        val restored = harness.newViewModel()
                        harness.settleUiState(restored) { state ->
                            state.selectedSourceScope?.sourceId == TestServerSourceId &&
                                state.tracks.size == SERVER_TRACK_COUNT
                        }

                        restored.uiState.value.selectedSourceScope?.sourceId shouldBe
                            TestServerSourceId
                        restored.uiState.value.tracks shouldHaveSize SERVER_TRACK_COUNT
                    }
                }
            }

            When("resetting the songs filters") {
                Then("the source scope is kept") {
                    runTest {
                        val harness = createHarness()
                        harness.syncBothSources()
                        harness.viewModel.onSourceScopeSelected(TestServerSourceId)
                        harness.settleUiState { state -> state.tracks.size == SERVER_TRACK_COUNT }

                        harness.viewModel.onCatalogAction(
                            LibraryCatalogAction.ResetFiltersForTab(LibraryTab.TRACKS),
                        )
                        harness.settleUiState { state ->
                            state.songSortOrder == SongSortOrder.ADDED
                        }

                        harness.stateStore.getState(LibrarySourceScopeKey).value shouldBe
                            TestServerSourceId.value
                        harness.viewModel.uiState.value.tracks shouldHaveSize SERVER_TRACK_COUNT
                    }
                }
            }
        }
    })
