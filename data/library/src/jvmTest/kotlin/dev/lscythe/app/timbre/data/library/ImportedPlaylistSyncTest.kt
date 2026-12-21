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

import arrow.core.right
import dev.lscythe.app.timbre.core.database.JvmDatabaseDriverFactory
import dev.lscythe.app.timbre.core.database.createTimbreDatabase
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.domain.library.LibraryRepository
import dev.lscythe.app.timbre.extension.api.CatalogScan
import dev.lscythe.app.timbre.extension.api.ScanCoverage
import dev.lscythe.app.timbre.extension.api.SourcePlaylist
import dev.lscythe.app.timbre.extension.api.SourceTrack
import io.kotest.assertions.arrow.core.shouldBeRight
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class ImportedPlaylistSyncTest :
    FunSpec({
        val localId = SourceId("builtin.local")

        fun track(id: String) =
            SourceTrack(
                providerTrackId = id,
                title = id,
                artistName = "Artist",
                durationMs = 100_000L,
            )

        fun playlist(file: String, name: String, vararg trackIds: String) =
            SourcePlaylist(
                providerPlaylistId = file,
                name = name,
                trackProviderIds = trackIds.toList(),
            )

        class Harness(testScope: TestScope) {
            var scan =
                CatalogScan(
                    tracks = listOf(track("a"), track("b"), track("c")),
                    playlists = listOf(playlist("one.m3u8", "One", "a", "b")),
                )
            val database = createTimbreDatabase(JvmDatabaseDriverFactory.inMemory())
            val library: LibraryRepository =
                DefaultLibraryRepository(
                    database = database,
                    sourceRegistry =
                        testScope.testRegistry(setOf(fakeScanningSource { scan.right() })),
                    dispatchers = testScope.testDispatchers(),
                )
            val playlists = DefaultPlaylistRepository(database, testScope.testDispatchers())

            suspend fun sync() {
                library.syncSource(localId).shouldBeRight()
            }

            fun trackIdOf(providerId: String) =
                database.timbreDatabaseQueries
                    .selectTrackSourcesBySourceId(localId.value)
                    .executeAsList()
                    .single { it.provider_track_id == providerId }
                    .track_id

            fun importedRowCount() =
                database.timbreDatabaseQueries
                    .selectImportedPlaylistsBySourceId(localId.value)
                    .executeAsList()
                    .size

            suspend fun names() = library.observePlaylists().first().map { it.name }

            suspend fun trackTitles(name: String) =
                library
                    .observeTracksByPlaylist(
                        library.observePlaylists().first().single { it.name == name }.id,
                    )
                    .first()
                    .map { it.title }

            suspend fun playlistIdOf(name: String) =
                library.observePlaylists().first().single { it.name == name }.id
        }

        test("a renamed imported playlist keeps its name and tracks after a rescan") {
            runTest {
                val harness = Harness(this)
                harness.sync()
                val id = harness.playlistIdOf("One")
                harness.playlists.updatePlaylist(id, "Mine", null, null, null, null).shouldBeRight()
                harness.playlists.addTracksToPlaylist(id, listOf(TrackId(harness.trackIdOf("c"))))
                harness.scan =
                    harness.scan.copy(playlists = listOf(playlist("one.m3u8", "One", "a")))

                harness.sync()

                harness.names().shouldContainExactly("Mine")
                harness.trackTitles("Mine").shouldContainExactly("a", "b", "c")
            }
        }

        test("a deleted imported playlist stays deleted after a rescan") {
            runTest {
                val harness = Harness(this)
                harness.sync()
                harness.playlists.deletePlaylist(harness.playlistIdOf("One")).shouldBeRight()

                harness.sync()

                harness.names().shouldBeEmpty()
            }
        }

        test("an unedited imported playlist follows changes to its file") {
            runTest {
                val harness = Harness(this)
                harness.sync()
                val id = harness.playlistIdOf("One")
                harness.scan =
                    harness.scan.copy(playlists = listOf(playlist("one.m3u8", "Uno", "c")))

                harness.sync()

                harness.playlistIdOf("Uno") shouldBe id
                harness.trackTitles("Uno").shouldContainExactly("c")
            }
        }

        test("an unedited imported playlist missing from the scan is pruned") {
            runTest {
                val harness = Harness(this)
                harness.sync()
                harness.scan = harness.scan.copy(playlists = emptyList())

                harness.sync()

                harness.names().shouldBeEmpty()
                harness.importedRowCount() shouldBe 0
            }
        }

        test("an edited imported playlist missing from the scan is kept") {
            runTest {
                val harness = Harness(this)
                harness.sync()
                val id = harness.playlistIdOf("One")
                harness.playlists.reorderPlaylistTracks(
                    id,
                    listOf(TrackId(harness.trackIdOf("b")), TrackId(harness.trackIdOf("a"))),
                )
                harness.scan = harness.scan.copy(playlists = emptyList())

                harness.sync()

                harness.names().shouldContainExactly("One")
                harness.trackTitles("One").shouldContainExactly("b", "a")
            }
        }

        test("a partial scan coverage does not prune imported playlists") {
            runTest {
                val harness = Harness(this)
                harness.sync()
                harness.scan =
                    harness.scan.copy(
                        playlists = emptyList(),
                        coverage = ScanCoverage.AllExcept(setOf("content://unreachable")),
                    )

                harness.sync()

                harness.names().shouldContainExactly("One")
            }
        }

        test("a playlist the user made with the same id is left alone") {
            runTest {
                val harness = Harness(this)
                harness.sync()
                val id = harness.playlistIdOf("One")
                harness.database.timbreDatabaseQueries.deleteImportedPlaylistById(id.value)
                harness.playlists.updatePlaylist(id, "Mine", null, null, null, null).shouldBeRight()

                harness.sync()

                harness.names().shouldHaveSize(1)
                harness.names().shouldContainExactly("Mine")
            }
        }

        test("removing the source deletes unedited imports and keeps edited ones") {
            runTest {
                val harness = Harness(this)
                harness.scan =
                    harness.scan.copy(
                        playlists =
                            listOf(
                                playlist("one.m3u8", "One", "a"),
                                playlist("two.m3u8", "Two", "b"),
                            ),
                    )
                harness.sync()
                harness.playlists
                    .updatePlaylist(harness.playlistIdOf("Two"), "Mine", null, null, null, null)
                    .shouldBeRight()

                harness.library.removeSourceCatalog(localId).shouldBeRight()

                harness.names().shouldContainExactly("Mine")
            }
        }
    })
