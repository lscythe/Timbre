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

package dev.lscythe.app.timbre.data.playback

import dev.lscythe.app.timbre.core.common.AppDispatchers
import dev.lscythe.app.timbre.core.database.JvmDatabaseDriverFactory
import dev.lscythe.app.timbre.core.database.TimbreDatabase
import dev.lscythe.app.timbre.core.database.createTimbreDatabase
import dev.lscythe.app.timbre.core.model.AlbumId
import dev.lscythe.app.timbre.core.model.PlaybackOrigin
import dev.lscythe.app.timbre.core.model.QueueItem
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.domain.playback.SavedQueue
import io.kotest.assertions.arrow.core.shouldBeRight
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class QueueRepositoryTest :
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
                duration_ms = 180_000L,
                release_year = null,
                artwork_uri = null,
                is_favorite = 0L,
                added_at = 1_000L,
            )
        }

        val sourceId = SourceId("builtin.local")

        fun item(position: Int, trackId: String) =
            QueueItem(position, TrackId(trackId), sourceId, addedAtEpochMs = position * 100L)

        test("saves queue items and loads them ordered by position with the current position") {
            runTest {
                val database = createTimbreDatabase(JvmDatabaseDriverFactory.inMemory())
                listOf("track-1", "track-2", "track-3").forEach(database::seedTrack)
                val repo = DefaultQueueRepository(database, testDispatchers())

                repo.loadQueue().shouldBeRight() shouldBe SavedQueue()

                val item0 = item(0, "track-1")
                val item1 = item(1, "track-2")
                val item2 = item(2, "track-3")
                repo
                    .saveQueue(SavedQueue(listOf(item2, item0, item1), currentPosition = 1))
                    .shouldBeRight()

                repo.loadQueue().shouldBeRight() shouldBe
                    SavedQueue(listOf(item0, item1, item2), currentPosition = 1)
            }
        }

        test("replaces the previous queue on each save and supports clearing") {
            runTest {
                val database = createTimbreDatabase(JvmDatabaseDriverFactory.inMemory())
                listOf("track-1", "track-2", "track-3").forEach(database::seedTrack)
                val repo = DefaultQueueRepository(database, testDispatchers())

                repo
                    .saveQueue(SavedQueue(listOf(item(0, "track-1"), item(1, "track-2")), 0))
                    .shouldBeRight()

                val replacement = SavedQueue(listOf(item(0, "track-3")), currentPosition = 0)
                repo.saveQueue(replacement).shouldBeRight()
                repo.loadQueue().shouldBeRight() shouldBe replacement

                repo.saveQueue(SavedQueue()).shouldBeRight()
                repo.loadQueue().shouldBeRight() shouldBe SavedQueue()
            }
        }

        test("saves and loads the queue's origin") {
            runTest {
                val database = createTimbreDatabase(JvmDatabaseDriverFactory.inMemory())
                database.seedTrack("track-1")
                val repo = DefaultQueueRepository(database, testDispatchers())
                val album = PlaybackOrigin.Album(albumId = AlbumId("album-1"), title = "Low Tide")

                val queue = SavedQueue(listOf(item(0, "track-1")), currentPosition = 0, album)
                repo.saveQueue(queue).shouldBeRight()
                repo.loadQueue().shouldBeRight().origin shouldBe album

                repo
                    .saveQueue(queue.copy(origin = PlaybackOrigin.Search("Einaudi")))
                    .shouldBeRight()
                repo.loadQueue().shouldBeRight().origin shouldBe PlaybackOrigin.Search("Einaudi")
            }
        }

        test("skips items whose track was removed from the library instead of failing") {
            runTest {
                val database = createTimbreDatabase(JvmDatabaseDriverFactory.inMemory())
                listOf("track-1", "track-3").forEach(database::seedTrack)
                val repo = DefaultQueueRepository(database, testDispatchers())

                repo
                    .saveQueue(
                        SavedQueue(
                            listOf(item(0, "track-1"), item(1, "deleted"), item(2, "track-3")),
                            currentPosition = 2,
                        ),
                    )
                    .shouldBeRight()

                repo.loadQueue().shouldBeRight() shouldBe
                    SavedQueue(listOf(item(0, "track-1"), item(2, "track-3")), currentPosition = 2)
            }
        }
    })
