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

package dev.lscythe.app.timbre.data.library

import dev.lscythe.app.timbre.core.common.AppDispatchers
import dev.lscythe.app.timbre.core.database.JvmDatabaseDriverFactory
import dev.lscythe.app.timbre.core.database.TimbreDatabase
import dev.lscythe.app.timbre.core.database.createTimbreDatabase
import dev.lscythe.app.timbre.core.model.PlayEvent
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.model.TrackId
import io.kotest.assertions.arrow.core.shouldBeRight
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class PlayHistoryRepositoryTest :
    FunSpec({
        fun TestScope.testDispatchers(): AppDispatchers {
            val dispatcher = StandardTestDispatcher(testScheduler)
            return object : AppDispatchers {
                override val main: CoroutineDispatcher = dispatcher
                override val io: CoroutineDispatcher = dispatcher
                override val default: CoroutineDispatcher = dispatcher
            }
        }

        fun TimbreDatabase.seedTrack(id: String) {
            timbreDatabaseQueries.upsertTrack(
                id = id,
                title = "Track $id",
                album_id = null,
                artist_display_name = "Artist",
                track_number = null,
                disc_number = null,
                duration_ms = 240_000L,
                release_year = null,
                artwork_uri = null,
                is_favorite = 0L,
                added_at = 1_000L,
            )
        }

        test("records play events and observes them in descending startedAt order with limit") {
            runTest {
                val database = createTimbreDatabase(JvmDatabaseDriverFactory.inMemory())
                database.seedTrack("track-1")
                database.seedTrack("track-2")
                database.seedTrack("track-3")
                val repo = DefaultPlayHistoryRepository(database, testDispatchers())
                val sourceId = SourceId("builtin.local")

                repo
                    .recordPlayEvent(
                        PlayEvent(
                            trackId = TrackId("track-1"),
                            sourceId = sourceId,
                            startedAtEpochMs = 1_000L,
                            playedDurationMs = 240_000L,
                            isCompleted = true,
                            isSkipped = false,
                        ),
                    )
                    .shouldBeRight()
                repo
                    .recordPlayEvent(
                        PlayEvent(
                            trackId = TrackId("track-3"),
                            sourceId = sourceId,
                            startedAtEpochMs = 3_000L,
                            playedDurationMs = 45_000L,
                            isCompleted = false,
                            isSkipped = true,
                        ),
                    )
                    .shouldBeRight()
                repo
                    .recordPlayEvent(
                        PlayEvent(
                            trackId = TrackId("track-2"),
                            sourceId = sourceId,
                            startedAtEpochMs = 2_000L,
                            playedDurationMs = 240_000L,
                            isCompleted = true,
                            isSkipped = false,
                        ),
                    )
                    .shouldBeRight()

                val recentTwo = repo.observeRecentPlayEvents(limit = 2L).first()
                recentTwo
                    .map { event -> event.trackId }
                    .shouldContainExactly(
                        TrackId("track-3"),
                        TrackId("track-2"),
                    )
                recentTwo[0].isCompleted shouldBe false
                recentTwo[0].isSkipped shouldBe true
                recentTwo[0].playedDurationMs shouldBe 45_000L
                recentTwo[1].isCompleted shouldBe true
                recentTwo[1].isSkipped shouldBe false

                val allRecent = repo.observeRecentPlayEvents().first()
                allRecent
                    .map { event -> event.trackId }
                    .shouldContainExactly(
                        TrackId("track-3"),
                        TrackId("track-2"),
                        TrackId("track-1"),
                    )
            }
        }

        test("aggregates report no last non skipped play for a track that was only skipped") {
            runTest {
                val database = createTimbreDatabase(JvmDatabaseDriverFactory.inMemory())
                database.seedTrack("skipped-only")
                database.seedTrack("played")
                val repo = DefaultPlayHistoryRepository(database, testDispatchers())
                val sourceId = SourceId("builtin.local")

                repo
                    .recordPlayEvent(
                        PlayEvent(
                            trackId = TrackId("skipped-only"),
                            sourceId = sourceId,
                            startedAtEpochMs = 5_000L,
                            playedDurationMs = 10_000L,
                            isCompleted = false,
                            isSkipped = true,
                        ),
                    )
                    .shouldBeRight()
                repo
                    .recordPlayEvent(
                        PlayEvent(
                            trackId = TrackId("played"),
                            sourceId = sourceId,
                            startedAtEpochMs = 6_000L,
                            playedDurationMs = 240_000L,
                            isCompleted = true,
                            isSkipped = false,
                        ),
                    )
                    .shouldBeRight()

                val aggregates =
                    repo
                        .observeTrackPlayAggregates(
                            recentCutoffEpochMs = 0L,
                            beforeDayStartEpochMs = 10_000L,
                        )
                        .first()
                        .associateBy { it.trackId }

                aggregates.getValue(TrackId("skipped-only")).lastNonSkippedAtEpochMs shouldBe null
                aggregates.getValue(TrackId("played")).lastNonSkippedAtEpochMs shouldBe 6_000L
            }
        }
    })
