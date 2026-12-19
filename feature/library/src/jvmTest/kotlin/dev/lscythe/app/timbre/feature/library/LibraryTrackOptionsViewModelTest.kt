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

import androidx.compose.runtime.snapshots.Snapshot
import arrow.core.left
import arrow.core.right
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.common_message_merge_same_source
import dev.lscythe.app.timbre.core.i18n.common_message_track_split
import dev.lscythe.app.timbre.core.i18n.common_message_tracks_merged
import dev.lscythe.app.timbre.core.i18n.settings_sources_local_files_name
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.ui.trackoptions.TrackOptionsUiState
import dev.lscythe.app.timbre.data.library.DefaultPlaylistRepository
import dev.lscythe.app.timbre.data.library.DefaultSavedItemsRepository
import dev.lscythe.app.timbre.domain.library.TrackMergeResult
import dev.lscythe.app.timbre.domain.playback.QueueTrackUseCase
import dev.lscythe.app.timbre.domain.playback.StartTrackMixUseCase
import dev.lscythe.app.timbre.domain.playback.TrackPlaybackActions
import dev.lscythe.app.timbre.feature.library.sheets.LibraryTrackOptionsViewModel
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryTrackOptionsViewModelTest :
    BehaviorSpec({
        Given("a library with tracks from the phone only") {
            When("reading the track options state") {
                Then("multi source actions are not offered") {
                    runTest {
                        val harness = createHarness()
                        harness.scanAndSettle(expectedTrackCount = SampleTracks.size)
                        val options = createTrackOptionsHarness(harness)

                        options.settle { state -> state.sourceLabels.isNotEmpty() }

                        options.state().hasMultipleSources.shouldBeFalse()
                    }
                }
            }
        }

        Given("a library synced from a phone and a server") {
            When("reading the track options state") {
                Then("multi source actions are offered with a label per source") {
                    runTest {
                        val harness = createHarness()
                        harness.syncBothSources()
                        val options = createTrackOptionsHarness(harness)

                        options.settle { state -> state.hasMultipleSources }

                        options.state().sourceLabels.values.toList() shouldContainExactly
                            listOf(
                                UiText.Resource(I18nRes.string.settings_sources_local_files_name),
                                UiText.Dynamic(TestServerDisplayName),
                            )
                    }
                }
            }

            When("searching for a track to merge with") {
                Then("the results follow the query across every source") {
                    runTest {
                        val harness = createHarness()
                        harness.syncBothSources()
                        val options = createTrackOptionsHarness(harness)

                        options.viewModel.onMergeQueryChange("Salt")
                        options.settle { state -> state.mergeResults.isNotEmpty() }

                        options.state().mergeQuery shouldBe "Salt"
                        options.state().mergeResults.map { it.title } shouldBe listOf("Salt Road")

                        options.viewModel.onMergeQueryChange("")
                        options.settle { state -> state.mergeResults.isEmpty() }

                        options.state().mergeResults.shouldBeEmpty()
                    }
                }
            }

            When("picking a track to merge with") {
                Then("the repository merges the pair and confirms it") {
                    runTest {
                        val harness = createHarness()
                        harness.syncBothSources()
                        val options = createTrackOptionsHarness(harness)

                        options.viewModel.onMergeTracks(TrackId("a"), TrackId("b"), options.collect)
                        options.settle()

                        options.mergeRepository.merges shouldContainExactly
                            listOf(TrackId("a") to TrackId("b"))
                        options.messages shouldContainExactly
                            listOf(UiText.Resource(I18nRes.string.common_message_tracks_merged))
                    }
                }

                Then("tracks that share a source explain why they cannot merge") {
                    runTest {
                        val harness = createHarness()
                        harness.syncBothSources()
                        val options = createTrackOptionsHarness(harness)
                        options.mergeRepository.mergeResult = TrackMergeResult.SharesSource.right()

                        options.viewModel.onMergeTracks(TrackId("a"), TrackId("b"), options.collect)
                        options.settle()

                        options.messages shouldContainExactly
                            listOf(UiText.Resource(I18nRes.string.common_message_merge_same_source))
                    }
                }

                Then("an unchanged result stays silent") {
                    runTest {
                        val harness = createHarness()
                        harness.syncBothSources()
                        val options = createTrackOptionsHarness(harness)
                        options.mergeRepository.mergeResult = TrackMergeResult.Unchanged.right()

                        options.viewModel.onMergeTracks(TrackId("a"), TrackId("b"), options.collect)
                        options.settle()

                        options.messages.shouldBeEmpty()
                    }
                }

                Then("a storage failure shows its message") {
                    runTest {
                        val harness = createHarness()
                        harness.syncBothSources()
                        val options = createTrackOptionsHarness(harness)
                        options.mergeRepository.mergeResult =
                            AppError.Storage.DatabaseFailure("disk full").left()

                        options.viewModel.onMergeTracks(TrackId("a"), TrackId("b"), options.collect)
                        options.settle()

                        options.messages shouldContainExactly listOf(UiText.Dynamic("disk full"))
                    }
                }
            }

            When("splitting a source off a track") {
                Then("the repository unmerges that source and confirms it") {
                    runTest {
                        val harness = createHarness()
                        harness.syncBothSources()
                        val options = createTrackOptionsHarness(harness)

                        options.viewModel.onSplitSource(
                            TrackId("a"),
                            TestServerSourceId,
                            options.collect,
                        )
                        options.settle()

                        options.mergeRepository.unmerges shouldContainExactly
                            listOf(TrackId("a") to TestServerSourceId)
                        options.messages shouldContainExactly
                            listOf(UiText.Resource(I18nRes.string.common_message_track_split))
                    }
                }

                Then("a split that changes nothing stays silent") {
                    runTest {
                        val harness = createHarness()
                        harness.syncBothSources()
                        val options = createTrackOptionsHarness(harness)
                        options.mergeRepository.unmergeResult = null.right()

                        options.viewModel.onSplitSource(
                            TrackId("a"),
                            TestServerSourceId,
                            options.collect,
                        )
                        options.settle()

                        options.messages.shouldBeEmpty()
                    }
                }
            }
        }
    })

@OptIn(ExperimentalCoroutinesApi::class)
private class TrackOptionsHarness(
    private val testScope: TestScope,
    val viewModel: LibraryTrackOptionsViewModel,
    val mergeRepository: FakeTrackMergeRepository,
) {
    val messages = mutableListOf<UiText>()
    val collect: (UiText) -> Unit = { message -> messages += message }

    fun state(): TrackOptionsUiState = viewModel.uiState.value

    suspend fun settle(predicate: (TrackOptionsUiState) -> Boolean = { false }) {
        repeat(SETTLE_ITERATIONS) {
            Snapshot.sendApplyNotifications()
            testScope.advanceUntilIdle()
            if (predicate(state())) return
            yield()
        }
    }
}

private const val SETTLE_ITERATIONS = 20

private fun TestScope.createTrackOptionsHarness(harness: LibraryTestHarness): TrackOptionsHarness {
    val mergeRepository = FakeTrackMergeRepository()
    val viewModel =
        LibraryTrackOptionsViewModel(
            libraryRepository = harness.libraryRepository,
            playlistRepository = DefaultPlaylistRepository(harness.database, harness.dispatchers),
            savedItemsRepository =
                DefaultSavedItemsRepository(harness.database, harness.dispatchers),
            trackMergeRepository = mergeRepository,
            playbackActions =
                TrackPlaybackActions(
                    queueTrack =
                        QueueTrackUseCase(harness.libraryRepository, harness.playbackController),
                    startTrackMix =
                        StartTrackMixUseCase(harness.libraryRepository, harness.playbackController),
                ),
            dispatchers = harness.dispatchers,
            scope = harness.viewModelScope,
        )
    return TrackOptionsHarness(this, viewModel, mergeRepository)
}
