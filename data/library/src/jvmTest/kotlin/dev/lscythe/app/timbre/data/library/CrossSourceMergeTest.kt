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

import app.cash.sqldelight.db.SqlDriver
import arrow.core.right
import dev.lscythe.app.timbre.core.common.AppDispatchers
import dev.lscythe.app.timbre.core.database.JvmDatabaseDriverFactory
import dev.lscythe.app.timbre.core.database.TimbreDatabase
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.domain.library.LibraryRepository
import dev.lscythe.app.timbre.extension.api.SourceTrack
import io.kotest.assertions.arrow.core.shouldBeRight
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

internal val localId = SourceId("builtin.local")
internal val serverId = SourceId("server.alpha")

internal const val HARBOUR_DURATION_MS = 215_000L

internal fun harbourLights(
    providerTrackId: String,
    title: String = "Harbour Lights",
    albumTitle: String? = "Night Ferry",
    durationMs: Long = HARBOUR_DURATION_MS,
    artworkUri: String? = null,
    recordingMbid: String? = null,
    isrc: String? = null,
) =
    SourceTrack(
        providerTrackId = providerTrackId,
        title = title,
        artistName = "Marlowe Fen",
        albumTitle = albumTitle,
        durationMs = durationMs,
        artworkUri = artworkUri,
        recordingMbid = recordingMbid,
        isrc = isrc,
    )

internal class TwoSourceLibrary(
    val repository: LibraryRepository,
    val driver: SqlDriver,
    var local: List<SourceTrack>,
    var server: List<SourceTrack>,
    val dispatchers: AppDispatchers,
    var nowEpochMs: Long = 1_000L,
) {
    val queries = TimbreDatabase(driver).timbreDatabaseQueries
    var readProviderOrder: suspend () -> List<SourceId> = { emptyList() }

    fun rank(order: List<SourceId>) {
        readProviderOrder = { order }
    }

    fun pauseServer() {
        queries.upsertServerAccount(
            id = "alpha",
            source_id = serverId.value,
            display_name = "Alpha",
            base_url = "https://example.test",
            username = "user",
            credential_id = "credential",
            is_enabled = 0L,
            created_at = 1L,
            server_type = "OPENSUBSONIC",
            use_legacy_auth = 0L,
            last_synced_at = null,
            last_sync_error = null,
            track_count = 0L,
        )
    }

    suspend fun syncLocal() = repository.syncSource(localId).shouldBeRight()

    suspend fun syncServer() = repository.syncSource(serverId).shouldBeRight()

    suspend fun tracks(): List<Track> = repository.observeTracks().first()
}

internal fun TestScope.twoSourceLibrary(
    local: List<SourceTrack> = emptyList(),
    server: List<SourceTrack> = emptyList(),
): TwoSourceLibrary {
    val driver = JvmDatabaseDriverFactory.inMemory().createDriver()
    lateinit var library: TwoSourceLibrary
    val repository =
        DefaultLibraryRepository(
            database = TimbreDatabase(driver),
            sourceRegistry =
                testRegistry(
                    setOf(
                        fakeCatalogSource(localId.value) { library.local.right() },
                        fakeCatalogSource(serverId.value) { library.server.right() },
                    ),
                ),
            dispatchers = testDispatchers(),
            clockEpochMs = { library.nowEpochMs },
            providerOrder = { library.readProviderOrder() },
        )
    library = TwoSourceLibrary(repository, driver, local, server, testDispatchers())
    return library
}

class CrossSourceMergeTest :
    FunSpec({
        test("the same song from two sources becomes one track with two sources") {
            runTest {
                val library =
                    twoSourceLibrary(
                        local = listOf(harbourLights("file-1")),
                        server = listOf(harbourLights("srv-1")),
                    )

                library.syncLocal()
                library.syncServer()

                val track = library.tracks().single()
                track.sources.map { it.sourceId }.shouldContainExactly(localId, serverId)
                track.sources.map { it.providerTrackId }.shouldContainExactly("file-1", "srv-1")
            }
        }

        test("syncing again changes nothing") {
            runTest {
                val library =
                    twoSourceLibrary(
                        local = listOf(harbourLights("file-1")),
                        server = listOf(harbourLights("srv-1")),
                    )
                library.syncLocal()
                library.syncServer()
                val before = library.tracks().single()

                library.syncLocal()
                val summary = library.syncServer()

                summary.addedCount shouldBe 0
                library.tracks().single() shouldBe before
            }
        }

        test("a second source does not count its merged copy as an added track") {
            runTest {
                val library =
                    twoSourceLibrary(
                        local = listOf(harbourLights("file-1")),
                        server = listOf(harbourLights("srv-1")),
                    )
                library.syncLocal()

                val summary = library.syncServer()

                summary.scannedCount shouldBe 1
                summary.addedCount shouldBe 0
            }
        }

        test("different songs stay separate tracks") {
            runTest {
                val library =
                    twoSourceLibrary(
                        local = listOf(harbourLights("file-1")),
                        server = listOf(harbourLights("srv-1", title = "Night Ferry")),
                    )

                library.syncLocal()
                library.syncServer()

                library
                    .tracks()
                    .map { it.title }
                    .shouldContainExactlyInAnyOrder(
                        "Harbour Lights",
                        "Night Ferry",
                    )
            }
        }

        test("a live version on the server does not merge into the studio track") {
            runTest {
                val library =
                    twoSourceLibrary(
                        local = listOf(harbourLights("file-1")),
                        server = listOf(harbourLights("srv-1", title = "Harbour Lights (Live)")),
                    )

                library.syncLocal()
                library.syncServer()

                library.tracks() shouldHaveSize 2
            }
        }

        test("two copies inside one source never merge with each other") {
            runTest {
                val library =
                    twoSourceLibrary(
                        local = listOf(harbourLights("file-1"), harbourLights("file-2")),
                    )

                library.syncLocal()

                library.tracks() shouldHaveSize 2
            }
        }

        test(
            "a second copy inside one source does not merge into a track the other source joined",
        ) {
            runTest {
                val library =
                    twoSourceLibrary(
                        local = listOf(harbourLights("file-1")),
                        server = listOf(harbourLights("srv-1"), harbourLights("srv-2")),
                    )
                library.syncLocal()

                library.syncServer()

                val tracks = library.tracks()
                tracks shouldHaveSize 2
                tracks
                    .flatMap { it.sources }
                    .map { it.providerTrackId }
                    .shouldContainExactlyInAnyOrder("file-1", "srv-1", "srv-2")
            }
        }

        test("a missing album keeps the match possible only, so the tracks stay separate") {
            runTest {
                val library =
                    twoSourceLibrary(
                        local = listOf(harbourLights("file-1")),
                        server = listOf(harbourLights("srv-1", albumTitle = null)),
                    )

                library.syncLocal()
                library.syncServer()

                library.tracks() shouldHaveSize 2
            }
        }

        test("a shared recording MBID merges tracks whose text differs") {
            runTest {
                val library =
                    twoSourceLibrary(
                        local = listOf(harbourLights("file-1", recordingMbid = "mbid-1")),
                        server =
                            listOf(
                                harbourLights(
                                    "srv-1",
                                    title = "Hafenlichter",
                                    albumTitle = null,
                                    durationMs = 230_000L,
                                    recordingMbid = "mbid-1",
                                ),
                            ),
                    )

                library.syncLocal()
                library.syncServer()

                library.tracks().single().sources shouldHaveSize 2
            }
        }

        test("a shared ISRC merges tracks whose text differs") {
            runTest {
                val library =
                    twoSourceLibrary(
                        local = listOf(harbourLights("file-1", isrc = "GBABC2600001")),
                        server =
                            listOf(
                                harbourLights(
                                    "srv-1",
                                    title = "Hafenlichter",
                                    albumTitle = null,
                                    isrc = "GB-ABC-26-00001",
                                ),
                            ),
                    )

                library.syncLocal()
                library.syncServer()

                library.tracks().single().sources shouldHaveSize 2
            }
        }

        test("conflicting recording MBIDs keep identical text apart") {
            runTest {
                val library =
                    twoSourceLibrary(
                        local = listOf(harbourLights("file-1", recordingMbid = "mbid-studio")),
                        server = listOf(harbourLights("srv-1", recordingMbid = "mbid-live")),
                    )

                library.syncLocal()
                library.syncServer()

                library.tracks() shouldHaveSize 2
            }
        }

        test("the merged track keeps the first source's metadata and fills only gaps") {
            runTest {
                val library =
                    twoSourceLibrary(
                        local = listOf(harbourLights("file-1", artworkUri = null)),
                        server =
                            listOf(
                                harbourLights(
                                    "srv-1",
                                    title = "Harbour Lights",
                                    artworkUri = "opensubsonic://alpha/art",
                                    durationMs = HARBOUR_DURATION_MS + 1_000L,
                                ),
                            ),
                    )

                library.syncLocal()
                library.syncServer()

                val track = library.tracks().single()
                track.durationMs shouldBe HARBOUR_DURATION_MS
                track.artworkUri shouldBe "opensubsonic://alpha/art"
            }
        }

        test("favorites made before a second source joined survive the merge") {
            runTest {
                val library =
                    twoSourceLibrary(
                        local = listOf(harbourLights("file-1")),
                        server = listOf(harbourLights("srv-1")),
                    )
                library.syncLocal()
                val trackId = library.tracks().single().id
                library.repository.toggleFavorite(trackId).shouldBeRight()

                library.syncServer()

                val track = library.tracks().single()
                track.id shouldBe trackId
                track.isFavorite shouldBe true
            }
        }

        test("the first source stays preferred for playback") {
            runTest {
                val library =
                    twoSourceLibrary(
                        local = listOf(harbourLights("file-1")),
                        server = listOf(harbourLights("srv-1")),
                    )
                library.syncServer()
                library.syncLocal()

                library
                    .tracks()
                    .single()
                    .sources
                    .sortedBy { it.priority }
                    .map { it.sourceId }
                    .shouldContainExactly(serverId, localId)
            }
        }

        test("removing one source's catalog keeps the track playable from the other") {
            runTest {
                val library =
                    twoSourceLibrary(
                        local = listOf(harbourLights("file-1")),
                        server = listOf(harbourLights("srv-1")),
                    )
                library.syncLocal()
                library.syncServer()
                val trackId = library.tracks().single().id

                library.repository.removeSourceCatalog(serverId).shouldBeRight()

                val track = library.tracks().single()
                track.id shouldBe trackId
                track.sources.map { it.sourceId }.shouldContainExactly(localId)
            }
        }

        test("a track whose first source is removed survives under the remaining source") {
            runTest {
                val library =
                    twoSourceLibrary(
                        local = listOf(harbourLights("file-1")),
                        server = listOf(harbourLights("srv-1")),
                    )
                library.syncLocal()
                library.syncServer()
                val trackId = library.tracks().single().id

                library.repository.removeSourceCatalog(localId).shouldBeRight()
                library.syncServer()

                val track = library.tracks().single()
                track.id shouldBe trackId
                track.sources.map { it.sourceId }.shouldContainExactly(serverId)
            }
        }

        test("a source that comes back after removal rejoins the same track") {
            runTest {
                val library =
                    twoSourceLibrary(
                        local = listOf(harbourLights("file-1")),
                        server = listOf(harbourLights("srv-1")),
                    )
                library.syncLocal()
                library.syncServer()
                val trackId = library.tracks().single().id
                library.repository.removeSourceCatalog(serverId).shouldBeRight()

                library.syncServer()

                library.tracks().single().id shouldBe trackId
            }
        }

        test("a link pins a source track to a chosen track even when the text differs") {
            runTest {
                val library =
                    twoSourceLibrary(
                        local = listOf(harbourLights("file-1")),
                        server = listOf(harbourLights("srv-1", title = "Hafenlichter")),
                    )
                library.syncLocal()
                val trackId = library.tracks().single().id
                TimbreDatabase(library.driver)
                    .timbreDatabaseQueries
                    .upsertTrackLink(serverId.value, "srv-1", trackId.value)

                library.syncServer()

                val track = library.tracks().single()
                track.id shouldBe trackId
                track.sources shouldHaveSize 2
            }
        }

        test("a standalone link keeps a source track out of an automatic merge") {
            runTest {
                val library =
                    twoSourceLibrary(
                        local = listOf(harbourLights("file-1")),
                        server = listOf(harbourLights("srv-1")),
                    )
                library.syncLocal()
                TimbreDatabase(library.driver)
                    .timbreDatabaseQueries
                    .upsertTrackLink(serverId.value, "srv-1", null)

                library.syncServer()

                library.tracks() shouldHaveSize 2
            }
        }

        test("tracks stored before matching existed are matched on the next sync") {
            runTest {
                val library =
                    twoSourceLibrary(
                        local = listOf(harbourLights("file-1")),
                        server = listOf(harbourLights("srv-1")),
                    )
                library.syncLocal()
                library.driver.execute(null, "UPDATE track SET match_key = NULL", 0)

                library.syncServer()

                library.tracks().single().sources shouldHaveSize 2
            }
        }
    })
