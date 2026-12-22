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

package dev.lscythe.app.timbre.feature.settings.duplicates

import androidx.compose.runtime.snapshots.Snapshot
import arrow.core.left
import arrow.core.right
import dev.lscythe.app.timbre.core.common.AppDispatchers
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.common_message_merge_same_source
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.model.TrackSource
import dev.lscythe.app.timbre.domain.library.PossibleDuplicate
import dev.lscythe.app.timbre.domain.library.TrackMergeResult
import dev.lscythe.app.timbre.feature.settings.common.FakeTrackMergeRepository
import dev.lscythe.app.timbre.feature.settings.hub.FakeSettingsLibraryRepository
import dev.lscythe.app.timbre.feature.settings.hub.SettingsEffect
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield

class DuplicatesViewModelTest :
    BehaviorSpec({
        Given("two possible duplicates from different sources") {
            When("the screen opens") {
                Then("each pair lists both tracks with their source labels") {
                    runTest {
                        val harness = createDuplicatesHarness(listOf(harbourPair()))
                        harness.settle()

                        val pair = harness.viewModel.uiState.value.pairs.single()
                        pair.first.title shouldBe "Harbour Lights"
                        pair.first.artist shouldBe "The Ferries"
                        pair.first.album shouldBe "Night Ferry"
                        pair.first.sourceLabels shouldBe listOf(UiText.Dynamic("local-src"))
                        pair.second.album shouldBe null
                        pair.second.sourceLabels shouldBe listOf(UiText.Dynamic("server-src"))
                    }
                }
            }

            When("merging a pair") {
                Then("the repository merges the pair and it disappears from the list") {
                    runTest {
                        val harness = createDuplicatesHarness(listOf(harbourPair()))
                        harness.settle()
                        val pair = harness.viewModel.uiState.value.pairs.single()

                        harness.viewModel.onMerge(pair)
                        harness.settle()

                        harness.repository.merges shouldContainExactly
                            listOf(TrackId("a") to TrackId("b"))
                        harness.viewModel.uiState.value.pairs.shouldBeEmpty()
                        harness.messages.shouldBeEmpty()
                    }
                }
            }

            When("merging a pair that shares a source") {
                Then("it reports that they cannot be merged") {
                    runTest {
                        val harness = createDuplicatesHarness(listOf(harbourPair()))
                        harness.repository.mergeResult = TrackMergeResult.SharesSource.right()
                        harness.settle()
                        val pair = harness.viewModel.uiState.value.pairs.single()

                        harness.viewModel.onMerge(pair)
                        harness.settle()

                        harness.messages shouldContainExactly
                            listOf(
                                SettingsEffect.ShowMessage(
                                    UiText.Resource(
                                        I18nRes.string.common_message_merge_same_source,
                                    ),
                                ),
                            )
                        harness.viewModel.uiState.value.pairs shouldHaveSize 1
                    }
                }
            }

            When("the merge fails in storage") {
                Then("it shows the error message") {
                    runTest {
                        val harness = createDuplicatesHarness(listOf(harbourPair()))
                        harness.repository.mergeResult =
                            AppError.Storage.DatabaseFailure("disk full").left()
                        harness.settle()
                        val pair = harness.viewModel.uiState.value.pairs.single()

                        harness.viewModel.onMerge(pair)
                        harness.settle()

                        harness.messages shouldContainExactly
                            listOf(SettingsEffect.ShowMessage(UiText.Dynamic("disk full")))
                    }
                }
            }

            When("marking a pair as not the same") {
                Then("the repository dismisses it and it disappears") {
                    runTest {
                        val harness = createDuplicatesHarness(listOf(harbourPair()))
                        harness.settle()
                        val pair = harness.viewModel.uiState.value.pairs.single()

                        harness.viewModel.onNotTheSame(pair)
                        harness.settle()

                        harness.repository.dismissals shouldContainExactly
                            listOf(TrackId("a") to TrackId("b"))
                        harness.viewModel.uiState.value.pairs.shouldBeEmpty()
                    }
                }
            }
        }
    })

private fun harbourPair(): PossibleDuplicate =
    PossibleDuplicate(
        first =
            duplicateTrack(
                id = "a",
                title = "Harbour Lights",
                album = "Night Ferry",
                sourceId = "local-src",
            ),
        second =
            duplicateTrack(
                id = "b",
                title = "Harbour Lights",
                album = null,
                sourceId = "server-src",
            ),
        confidence = 0.9,
    )

private fun duplicateTrack(id: String, title: String, album: String?, sourceId: String): Track =
    Track(
        id = TrackId(id),
        title = title,
        artistDisplayName = "The Ferries",
        albumTitle = album,
        durationMs = 215_000L,
        sources =
            listOf(
                TrackSource(
                    sourceId = SourceId(sourceId),
                    providerTrackId = "p-$id",
                    uri = "uri-$id",
                ),
            ),
    )

@OptIn(ExperimentalCoroutinesApi::class)
private class DuplicatesHarness(
    private val testScope: TestScope,
    val repository: FakeTrackMergeRepository,
    val viewModel: DuplicatesViewModel,
    val messages: MutableList<SettingsEffect>,
) {
    suspend fun settle() {
        repeat(SETTLE_PASSES) {
            Snapshot.sendApplyNotifications()
            testScope.advanceUntilIdle()
            yield()
        }
    }
}

private const val SETTLE_PASSES = 20

@OptIn(ExperimentalCoroutinesApi::class)
private fun TestScope.createDuplicatesHarness(
    initial: List<PossibleDuplicate>,
): DuplicatesHarness {
    val dispatcher = StandardTestDispatcher(testScheduler)
    val dispatchers =
        object : AppDispatchers {
            override val main: CoroutineDispatcher = dispatcher
            override val io: CoroutineDispatcher = dispatcher
            override val default: CoroutineDispatcher = dispatcher
        }
    val repository = FakeTrackMergeRepository(initial)
    val libraryRepository = FakeSettingsLibraryRepository(onSyncSource = { error("unused") })
    val viewModel =
        DuplicatesViewModel(
            trackMergeRepository = repository,
            libraryRepository = libraryRepository,
            dispatchers = dispatchers,
            scope = backgroundScope,
        )
    val messages = mutableListOf<SettingsEffect>()
    backgroundScope.launch(dispatcher) { viewModel.effects.collect { messages += it } }
    return DuplicatesHarness(this, repository, viewModel, messages)
}
