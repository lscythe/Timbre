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
import dev.lscythe.app.timbre.core.model.TrackId
import io.kotest.assertions.arrow.core.shouldBeLeft
import io.kotest.assertions.arrow.core.shouldBeRight
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class PlaylistRepositoryTest :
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

        test("creates a playlist that already holds the given tracks") {
            runTest {
                val database = createTimbreDatabase(JvmDatabaseDriverFactory.inMemory())
                database.seedTrack("track-1")
                val repo = DefaultPlaylistRepository(database, testDispatchers())

                val playlistId =
                    repo
                        .createPlaylistWithTracks(
                            name = "Road trip",
                            trackIds = listOf(TrackId("track-1")),
                        )
                        .shouldBeRight()

                database.timbreDatabaseQueries
                    .selectTrackIdsByPlaylistId(playlistId.value)
                    .executeAsList()
                    .shouldContainExactly("track-1")
            }
        }

        test("fails and leaves no empty playlist behind when the tracks cannot be added") {
            runTest {
                val database = createTimbreDatabase(JvmDatabaseDriverFactory.inMemory())
                val repo = DefaultPlaylistRepository(database, testDispatchers())

                repo
                    .createPlaylistWithTracks(
                        name = "Road trip",
                        trackIds = listOf(TrackId("missing")),
                    )
                    .shouldBeLeft()

                database.timbreDatabaseQueries
                    .selectPlaylistsGroupedByGenre()
                    .executeAsList()
                    .shouldBeEmpty()
            }
        }
    })
