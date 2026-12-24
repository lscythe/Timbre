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

import dev.lscythe.app.timbre.core.model.GenreTag
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

private const val OLDER_TRACK = "builtin.local:track:file-1"
private const val NEWER_TRACK = "server.alpha:track:srv-1"
private const val PINNED_TRACK_KIND = "PINNED_TRACK"

private suspend fun TwoSourceLibrary.withLegacyDuplicates() {
    nowEpochMs = 1_000L
    syncLocal()
    queries.upsertTrackLink(serverId.value, "srv-1", null)
    nowEpochMs = 2_000L
    syncServer()
    queries.deleteTrackLink(serverId.value, "srv-1")
}

private fun TestScope.duplicatesLibrary() =
    twoSourceLibrary(
        local = listOf(harbourLights("file-1")),
        server = listOf(harbourLights("srv-1")),
    )

class DuplicateTrackReconcileTest :
    FunSpec({
        test("legacy duplicates merge into the older track on the next sync") {
            runTest {
                val library = duplicatesLibrary()
                library.withLegacyDuplicates()
                library.tracks() shouldHaveSize 2

                library.syncServer()

                val track = library.tracks().single()
                track.id.value shouldBe OLDER_TRACK
                track.sources.map { it.sourceId }.shouldContainExactly(localId, serverId)
            }
        }

        test("merged duplicates show the details of the highest ranked source right away") {
            runTest {
                val library =
                    twoSourceLibrary(
                        local = listOf(harbourLights("file-1", recordingMbid = "mbid-1")),
                        server =
                            listOf(
                                harbourLights(
                                    "srv-1",
                                    title = "Harbour Lights (Remaster)",
                                    recordingMbid = "mbid-1",
                                ),
                            ),
                    )
                library.withLegacyDuplicates()
                library.rank(listOf(serverId, localId))

                library.syncLocal()

                val track = library.tracks().single()
                track.id.value shouldBe OLDER_TRACK
                track.title shouldBe "Harbour Lights (Remaster)"
            }
        }

        test("the older track wins even when it came from the server") {
            runTest {
                val library = duplicatesLibrary()
                library.nowEpochMs = 1_000L
                library.syncServer()
                library.queries.upsertTrackLink(localId.value, "file-1", null)
                library.nowEpochMs = 2_000L
                library.syncLocal()
                library.queries.deleteTrackLink(localId.value, "file-1")

                library.syncLocal()

                library.tracks().single().id.value shouldBe NEWER_TRACK
            }
        }

        test("play history moves to the surviving track and keeps its source") {
            runTest {
                val library = duplicatesLibrary()
                library.withLegacyDuplicates()
                library.queries.insertPlayEvent(
                    NEWER_TRACK,
                    serverId.value,
                    5_000L,
                    200_000L,
                    1L,
                    0L,
                )
                library.queries.insertPlayEvent(
                    OLDER_TRACK,
                    localId.value,
                    6_000L,
                    100_000L,
                    0L,
                    1L,
                )

                library.syncServer()

                val events = library.queries.selectRecentPlayEvents(10L).executeAsList()
                events.map { it.track_id }.shouldContainExactly(OLDER_TRACK, OLDER_TRACK)
                events
                    .map { it.source_id }
                    .shouldContainExactlyInAnyOrder(
                        serverId.value,
                        localId.value,
                    )
            }
        }

        test("a favorite on the duplicate survives on the merged track") {
            runTest {
                val library = duplicatesLibrary()
                library.withLegacyDuplicates()
                library.queries.updateTrackFavorite(
                    is_favorite = 1L,
                    favorited_at = 3_000L,
                    id = NEWER_TRACK,
                )

                library.syncServer()

                library.tracks().single().isFavorite shouldBe true
            }
        }

        test("playlist entries move to the surviving track") {
            runTest {
                val library = duplicatesLibrary()
                library.withLegacyDuplicates()
                library.queries.upsertPlaylist("pl-1", "Mix", null, null, null, null, 0L, 1L, 1L)
                library.queries.insertPlaylistTrack("pl-1", NEWER_TRACK, 0L, 1L)

                library.syncServer()

                library.queries
                    .selectAllPlaylistTracks()
                    .executeAsList()
                    .map { it.track_id }
                    .shouldContainExactly(OLDER_TRACK)
            }
        }

        test("a playlist holding both copies keeps one entry") {
            runTest {
                val library = duplicatesLibrary()
                library.withLegacyDuplicates()
                library.queries.upsertPlaylist("pl-1", "Mix", null, null, null, null, 0L, 1L, 1L)
                library.queries.insertPlaylistTrack("pl-1", OLDER_TRACK, 0L, 1L)
                library.queries.insertPlaylistTrack("pl-1", NEWER_TRACK, 1L, 1L)

                library.syncServer()

                library.queries
                    .selectAllPlaylistTracks()
                    .executeAsList()
                    .map { it.track_id }
                    .shouldContainExactly(OLDER_TRACK)
            }
        }

        test("queue entries move to the surviving track") {
            runTest {
                val library = duplicatesLibrary()
                library.withLegacyDuplicates()
                library.queries.insertQueueItemIfTrackExists(
                    position = 0L,
                    source_id = serverId.value,
                    added_at = 1L,
                    is_current = 1L,
                    track_id = NEWER_TRACK,
                )

                library.syncServer()

                val queue = library.queries.selectQueueItems().executeAsList()
                queue.map { it.track_id }.shouldContainExactly(OLDER_TRACK)
                queue.single().is_current shouldBe 1L
            }
        }

        test("a pinned duplicate becomes a pin on the surviving track") {
            runTest {
                val library = duplicatesLibrary()
                library.withLegacyDuplicates()
                library.queries.insertSavedItem(PINNED_TRACK_KIND, NEWER_TRACK, 1L)

                library.syncServer()

                library.queries
                    .selectSavedItemIds(PINNED_TRACK_KIND)
                    .executeAsList()
                    .shouldContainExactly(OLDER_TRACK)
            }
        }

        test("downloads move to the surviving track") {
            runTest {
                val library = duplicatesLibrary()
                library.withLegacyDuplicates()
                library.queries.upsertDownloadItem(
                    "dl-1",
                    NEWER_TRACK,
                    serverId.value,
                    "LOSSLESS",
                    "COMPLETED",
                    10L,
                    10L,
                    "/tmp/dl-1.flac",
                    null,
                    1L,
                    1L,
                )

                library.syncServer()

                library.queries.selectDownloadById("dl-1").executeAsOne().track_id shouldBe
                    OLDER_TRACK
            }
        }

        test("genres of both copies are kept") {
            runTest {
                val library =
                    twoSourceLibrary(
                        local = listOf(harbourLights("file-1").copy(genres = listOf("Indie"))),
                        server = listOf(harbourLights("srv-1").copy(genres = listOf("Dream Pop"))),
                    )
                library.withLegacyDuplicates()

                library.syncServer()

                library
                    .tracks()
                    .single()
                    .genres
                    .map(GenreTag::primaryGenre)
                    .shouldContainExactlyInAnyOrder("Indie", "Dream Pop")
            }
        }

        test("the duplicate's own artist and album rows are removed") {
            runTest {
                val library = duplicatesLibrary()
                library.withLegacyDuplicates()
                library.repository.observeArtists().first() shouldHaveSize 1

                library.syncServer()

                library.repository.observeArtists().first().single().id.value shouldBe
                    "artist:marlowe-fen"
                library.repository.observeAlbums().first().single().id.value shouldBe
                    "album:marlowe-fen:night-ferry"
            }
        }

        test("search finds the merged track once") {
            runTest {
                val library = duplicatesLibrary()
                library.withLegacyDuplicates()

                library.syncServer()

                library.repository.searchTracks("Harbour").first() shouldHaveSize 1
            }
        }

        test("a source pinned as standalone is never merged") {
            runTest {
                val library = duplicatesLibrary()
                library.nowEpochMs = 1_000L
                library.syncLocal()
                library.queries.upsertTrackLink(serverId.value, "srv-1", null)
                library.nowEpochMs = 2_000L
                library.syncServer()

                library.syncServer()
                library.syncLocal()

                library.tracks() shouldHaveSize 2
            }
        }

        test("tracks that hold files from the same source are never merged") {
            runTest {
                val library =
                    twoSourceLibrary(
                        local = listOf(harbourLights("file-1"), harbourLights("file-2")),
                        server = listOf(harbourLights("srv-1")),
                    )
                library.syncLocal()
                library.syncServer()

                library.syncLocal()
                library.syncServer()

                library.tracks() shouldHaveSize 2
            }
        }

        test("reconciling twice changes nothing more") {
            runTest {
                val library = duplicatesLibrary()
                library.withLegacyDuplicates()
                library.syncServer()
                val merged = library.tracks().single()

                library.syncServer()
                library.syncLocal()

                library.tracks().single() shouldBe merged
            }
        }

        test("the merged track plays from the older source first") {
            runTest {
                val library = duplicatesLibrary()
                library.withLegacyDuplicates()

                library.syncServer()

                library
                    .tracks()
                    .single()
                    .sources
                    .sortedBy { it.priority }
                    .map { it.sourceId }
                    .shouldContainExactly(localId, serverId)
            }
        }
    })
