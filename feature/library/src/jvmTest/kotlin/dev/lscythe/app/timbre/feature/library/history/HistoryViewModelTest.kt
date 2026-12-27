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

package dev.lscythe.app.timbre.feature.library.history

import androidx.compose.runtime.snapshots.Snapshot
import dev.lscythe.app.timbre.core.common.LocalTimeProvider
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.history_cleared_message
import dev.lscythe.app.timbre.core.i18n.history_group_earlier
import dev.lscythe.app.timbre.core.i18n.history_group_this_week
import dev.lscythe.app.timbre.core.i18n.history_group_today
import dev.lscythe.app.timbre.core.i18n.history_group_yesterday
import dev.lscythe.app.timbre.core.model.PlayEvent
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.data.library.DefaultPlayHistoryRepository
import dev.lscythe.app.timbre.feature.library.TestLocalSourceId
import dev.lscythe.app.timbre.feature.library.createHarness
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import kotlin.random.Random
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield

private const val HOUR_MS = 3_600_000L
private const val DAY_MS = 24L * HOUR_MS
private const val FIXED_NOW_MS = 20L * DAY_MS + 12L * HOUR_MS
private const val MAX_SETTLE_STEPS = 50
private const val SHUFFLE_SEED = 42

private val FakeLocalTime =
    object : LocalTimeProvider {
        override fun nowEpochMs(): Long = FIXED_NOW_MS

        override fun localHourAt(epochMs: Long): Int = (epochMs / HOUR_MS).mod(24L).toInt()

        override fun localDayKey(epochMs: Long): Long = epochMs / DAY_MS

        override fun startOfLocalDayEpochMs(epochMs: Long): Long = epochMs / DAY_MS * DAY_MS

        override fun millisUntilNextHour(epochMs: Long): Long = HOUR_MS
    }

@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModelTest :
    BehaviorSpec({
        Given("a library with play events across multiple days") {
            When("opening the history screen") {
                Then("entries are ordered newest first and grouped into time buckets") {
                    runTest {
                        val harness = createHarness()
                        harness.syncLocal()
                        val tracks = harness.libraryRepository.observeTracks().first()
                        val repo =
                            DefaultPlayHistoryRepository(harness.database, harness.dispatchers)
                        seedEventsAcrossBuckets(repo, tracks)
                        val viewModel =
                            HistoryViewModel(
                                playHistoryRepository = repo,
                                libraryRepository = harness.libraryRepository,
                                playbackController = harness.playbackController,
                                localTimeProvider = FakeLocalTime,
                                dispatchers = harness.dispatchers,
                                random = Random(SHUFFLE_SEED),
                                scope = backgroundScope,
                            )

                        settleHistory(this, viewModel) { state -> state.entries.size == 4 }

                        val state = viewModel.uiState.value
                        state.totalPlayCount shouldBe 4
                        state.entries.map { it.track.title } shouldContainExactly
                            listOf(
                                tracks[0].title,
                                tracks[1].title,
                                tracks[2].title,
                                tracks[0].title,
                            )
                        state.entries.map { it.groupHeader } shouldContainExactly
                            listOf(
                                UiText.Resource(I18nRes.string.history_group_today),
                                UiText.Resource(I18nRes.string.history_group_yesterday),
                                UiText.Resource(I18nRes.string.history_group_this_week),
                                UiText.Resource(I18nRes.string.history_group_earlier),
                            )
                    }
                }
            }

            When("filtering by search query") {
                Then("only matching entries remain visible") {
                    runTest {
                        val harness = createHarness()
                        harness.syncLocal()
                        val tracks = harness.libraryRepository.observeTracks().first()
                        val repo =
                            DefaultPlayHistoryRepository(harness.database, harness.dispatchers)
                        seedEventsAcrossBuckets(repo, tracks)
                        val viewModel =
                            HistoryViewModel(
                                playHistoryRepository = repo,
                                libraryRepository = harness.libraryRepository,
                                playbackController = harness.playbackController,
                                localTimeProvider = FakeLocalTime,
                                dispatchers = harness.dispatchers,
                                scope = backgroundScope,
                            )

                        settleHistory(this, viewModel) { state -> state.entries.size == 4 }
                        viewModel.onSearchQueryChanged("Richter")
                        settleHistory(this, viewModel) { state -> state.entries.size == 1 }

                        viewModel.uiState.value.entries.single().track.title shouldBe
                            tracks[2].title
                    }
                }
            }

            When("tapping an entry, play all, or shuffle") {
                Then("playback controller receives the deduplicated queue") {
                    runTest {
                        val harness = createHarness()
                        harness.syncLocal()
                        val tracks = harness.libraryRepository.observeTracks().first()
                        val repo =
                            DefaultPlayHistoryRepository(harness.database, harness.dispatchers)
                        seedEventsAcrossBuckets(repo, tracks)
                        val viewModel =
                            HistoryViewModel(
                                playHistoryRepository = repo,
                                libraryRepository = harness.libraryRepository,
                                playbackController = harness.playbackController,
                                localTimeProvider = FakeLocalTime,
                                dispatchers = harness.dispatchers,
                                random = Random(SHUFFLE_SEED),
                                scope = backgroundScope,
                            )

                        settleHistory(this, viewModel) { state -> state.entries.size == 4 }
                        viewModel.onPlayEntry(tracks[1].id)
                        advanceUntilIdle()
                        harness.playbackController.state.value.currentTrack?.id shouldBe
                            tracks[1].id

                        viewModel.onPlayAll()
                        advanceUntilIdle()
                        harness.playbackController.state.value.queue.items.map {
                            it.trackId
                        } shouldBe listOf(tracks[0].id, tracks[1].id, tracks[2].id)

                        viewModel.onShuffleAll()
                        advanceUntilIdle()
                        harness.playbackController.state.value.queue.items shouldHaveSize 3
                    }
                }
            }

            When("clearing listening history") {
                Then("all play events are deleted and a confirmation message is emitted") {
                    runTest {
                        val harness = createHarness()
                        harness.syncLocal()
                        val tracks = harness.libraryRepository.observeTracks().first()
                        val repo =
                            DefaultPlayHistoryRepository(harness.database, harness.dispatchers)
                        seedEventsAcrossBuckets(repo, tracks)
                        val viewModel =
                            HistoryViewModel(
                                playHistoryRepository = repo,
                                libraryRepository = harness.libraryRepository,
                                playbackController = harness.playbackController,
                                localTimeProvider = FakeLocalTime,
                                dispatchers = harness.dispatchers,
                                scope = backgroundScope,
                            )
                        val emitted = mutableListOf<HistoryEffect>()
                        val collector = launch {
                            viewModel.effects.collect { effect -> emitted += effect }
                        }

                        settleHistory(this, viewModel) { state -> state.entries.size == 4 }
                        viewModel.onClearHistory()
                        settleHistory(this, viewModel) { state -> state.totalPlayCount == 0 }

                        viewModel.uiState.value.entries shouldHaveSize 0
                        emitted shouldContainExactly
                            listOf(
                                HistoryEffect.ShowMessage(
                                    UiText.Resource(I18nRes.string.history_cleared_message),
                                ),
                            )
                        collector.cancel()
                    }
                }
            }
        }
    })

private suspend fun seedEventsAcrossBuckets(
    repo: DefaultPlayHistoryRepository,
    tracks: List<Track>,
) {
    val startOfToday = FakeLocalTime.startOfLocalDayEpochMs(FIXED_NOW_MS)
    val timestamps =
        listOf(
            FIXED_NOW_MS - 15L * 60_000L,
            startOfToday - 2L * HOUR_MS,
            startOfToday - 3L * DAY_MS,
            startOfToday - 10L * DAY_MS,
        )
    val orderedTracks = listOf(tracks[0], tracks[1], tracks[2], tracks[0])
    orderedTracks.zip(timestamps).forEach { (track, ts) ->
        repo.recordPlayEvent(
            PlayEvent(
                trackId = track.id,
                sourceId = TestLocalSourceId,
                startedAtEpochMs = ts,
                playedDurationMs = 120_000L,
                isCompleted = true,
                isSkipped = false,
            ),
        )
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
private suspend fun settleHistory(
    testScope: TestScope,
    viewModel: HistoryViewModel,
    predicate: (HistoryUiState) -> Boolean,
) {
    repeat(MAX_SETTLE_STEPS) {
        Snapshot.sendApplyNotifications()
        testScope.advanceUntilIdle()
        if (predicate(viewModel.uiState.value)) {
            return
        }
        yield()
    }
    Snapshot.sendApplyNotifications()
    testScope.advanceUntilIdle()
}
