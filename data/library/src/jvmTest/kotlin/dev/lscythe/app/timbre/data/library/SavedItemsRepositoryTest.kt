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
import dev.lscythe.app.timbre.core.database.createTimbreDatabase
import dev.lscythe.app.timbre.core.model.AlbumId
import dev.lscythe.app.timbre.core.model.ArtistId
import dev.lscythe.app.timbre.core.model.TrackId
import io.kotest.assertions.arrow.core.shouldBeRight
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.shouldBe
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Runnable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class SavedItemsRepositoryTest :
    FunSpec({
        fun TestScope.testDispatchers(): AppDispatchers {
            val dispatcher = StandardTestDispatcher(testScheduler)
            return object : AppDispatchers {
                override val main: CoroutineDispatcher = dispatcher
                override val io: CoroutineDispatcher = dispatcher
                override val default: CoroutineDispatcher = dispatcher
            }
        }

        test("toggles saved albums, followed artists and pinned tracks independently") {
            runTest {
                val database = createTimbreDatabase(JvmDatabaseDriverFactory.inMemory())
                val repo = DefaultSavedItemsRepository(database, testDispatchers())

                repo.toggleSavedAlbum(AlbumId("same-id")).shouldBeRight() shouldBe true
                repo.toggleFollowedArtist(ArtistId("artist-1")).shouldBeRight() shouldBe true
                repo.togglePinnedTrack(TrackId("track-1")).shouldBeRight() shouldBe true

                repo.observeSavedAlbumIds().first().shouldContainExactly(AlbumId("same-id"))
                repo.observeFollowedArtistIds().first().shouldContainExactly(ArtistId("artist-1"))
                repo.observePinnedTrackIds().first().shouldContainExactly(TrackId("track-1"))

                repo.toggleSavedAlbum(AlbumId("same-id")).shouldBeRight() shouldBe false
                repo.observeSavedAlbumIds().first().shouldBeEmpty()
                repo.observeFollowedArtistIds().first().shouldContainExactly(ArtistId("artist-1"))
            }
        }

        test("keeps saved items for a new repository on the same database") {
            runTest {
                val database = createTimbreDatabase(JvmDatabaseDriverFactory.inMemory())
                DefaultSavedItemsRepository(database, testDispatchers())
                    .toggleFollowedArtist(ArtistId("artist-1"))
                    .shouldBeRight()

                DefaultSavedItemsRepository(database, testDispatchers())
                    .observeFollowedArtistIds()
                    .first()
                    .shouldContainExactly(ArtistId("artist-1"))
            }
        }

        test("maps saved ids on the default dispatcher instead of the collector's") {
            runTest {
                val database = createTimbreDatabase(JvmDatabaseDriverFactory.inMemory())
                val collector = testDispatchers()
                var mappingDispatches = 0
                val mapping =
                    object : CoroutineDispatcher() {
                        override fun dispatch(context: CoroutineContext, block: Runnable) {
                            mappingDispatches++
                            collector.default.dispatch(context, block)
                        }
                    }
                val repo =
                    DefaultSavedItemsRepository(
                        database,
                        object : AppDispatchers by collector {
                            override val default: CoroutineDispatcher = mapping
                        },
                    )

                repo.observeSavedAlbumIds().first().shouldBeEmpty()

                mappingDispatches shouldBeGreaterThan 0
            }
        }
    })
