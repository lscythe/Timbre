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

import dev.lscythe.app.timbre.core.database.TimbreDatabase
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.domain.library.PossibleDuplicate
import dev.lscythe.app.timbre.domain.library.TrackMergeRepository
import dev.lscythe.app.timbre.domain.library.TrackMergeResult
import io.kotest.assertions.arrow.core.shouldBeRight
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

private const val LOCAL_TRACK = "builtin.local:track:file-1"
private const val SERVER_TRACK = "server.alpha:track:srv-1"
private const val OTHER_ALBUM = "Other Album"
private const val LOOSE_DURATION_MS = 218_000L
private const val PINNED_TRACK_KIND = "PINNED_TRACK"

internal class MergeFixture(val library: TwoSourceLibrary, val merges: TrackMergeRepository) {
    val queries = library.queries

    suspend fun possibleDuplicates(): List<PossibleDuplicate> =
        merges.observePossibleDuplicates().first()

    suspend fun merge(first: String = LOCAL_TRACK, second: String = SERVER_TRACK) =
        merges.mergeTracks(TrackId(first), TrackId(second))

    suspend fun unmerge(trackId: String, sourceId: SourceId) =
        merges.unmergeSource(trackId = TrackId(trackId), sourceId = sourceId)
}

internal fun TestScope.fixtureFor(library: TwoSourceLibrary) =
    MergeFixture(
        library,
        DefaultTrackMergeRepository(
            TimbreDatabase(library.driver),
            testDispatchers(),
            providerOrder = { library.readProviderOrder() },
        ),
    )

private suspend fun separateTracks(
    scope: TestScope,
    serverAlbum: String? = OTHER_ALBUM,
    serverDurationMs: Long = HARBOUR_DURATION_MS,
): MergeFixture {
    val library =
        scope.twoSourceLibrary(
            local = listOf(harbourLights("file-1")),
            server =
                listOf(
                    harbourLights(
                        "srv-1",
                        albumTitle = serverAlbum,
                        durationMs = serverDurationMs,
                    ),
                ),
        )
    library.nowEpochMs = 1_000L
    library.syncLocal()
    library.nowEpochMs = 2_000L
    library.syncServer()
    return scope.fixtureFor(library)
}

private suspend fun autoMergedTrack(scope: TestScope): MergeFixture {
    val library =
        scope.twoSourceLibrary(
            local = listOf(harbourLights("file-1")),
            server = listOf(harbourLights("srv-1")),
        )
    library.nowEpochMs = 1_000L
    library.syncLocal()
    library.nowEpochMs = 2_000L
    library.syncServer()
    return scope.fixtureFor(library)
}

class DefaultTrackMergeRepositoryTest :
    FunSpec({
        context("merging") {
            test("two tracks become one with both sources, playing from the older first") {
                runTest {
                    val fixture = separateTracks(this)

                    fixture.merge().shouldBeRight() shouldBe
                        TrackMergeResult.Merged(TrackId(LOCAL_TRACK))

                    val track = fixture.library.tracks().single()
                    track.id.value shouldBe LOCAL_TRACK
                    track.sources.map { it.sourceId }.shouldContainExactly(localId, serverId)
                }
            }

            test("the order of the arguments does not change the survivor") {
                runTest {
                    val fixture = separateTracks(this)

                    fixture.merge(SERVER_TRACK, LOCAL_TRACK).shouldBeRight() shouldBe
                        TrackMergeResult.Merged(TrackId(LOCAL_TRACK))
                }
            }

            test("the merge survives a re-sync of both sources") {
                runTest {
                    val fixture = separateTracks(this)
                    fixture.merge().shouldBeRight()

                    fixture.library.syncLocal()
                    fixture.library.syncServer()

                    fixture.library.tracks().single().sources shouldHaveSize 2
                }
            }

            test("the merge survives a re-sync when the other copy's text changed") {
                runTest {
                    val fixture = separateTracks(this)
                    fixture.merge().shouldBeRight()
                    fixture.library.server =
                        listOf(
                            harbourLights(
                                "srv-1",
                                title = "Harbour Lights (Live)",
                                albumTitle = OTHER_ALBUM,
                            ),
                        )

                    fixture.library.syncServer()

                    fixture.library.tracks().single().sources shouldHaveSize 2
                }
            }

            test("tracks that share a source are left alone") {
                runTest {
                    val library =
                        twoSourceLibrary(
                            local = listOf(harbourLights("file-1"), harbourLights("file-2")),
                        )
                    library.syncLocal()
                    val fixture = fixtureFor(library)

                    fixture
                        .merge(LOCAL_TRACK, "builtin.local:track:file-2")
                        .shouldBeRight() shouldBe TrackMergeResult.SharesSource

                    library.tracks() shouldHaveSize 2
                }
            }

            test("merging again is a no-op") {
                runTest {
                    val fixture = separateTracks(this)
                    fixture.merge().shouldBeRight()
                    val before = fixture.library.tracks()

                    fixture.merge().shouldBeRight() shouldBe TrackMergeResult.Unchanged
                    fixture.merge(SERVER_TRACK, LOCAL_TRACK).shouldBeRight() shouldBe
                        TrackMergeResult.Unchanged

                    fixture.library.tracks() shouldBe before
                }
            }

            test("a track merged into itself or a missing track is unchanged") {
                runTest {
                    val fixture = separateTracks(this)

                    fixture.merge(LOCAL_TRACK, LOCAL_TRACK).shouldBeRight() shouldBe
                        TrackMergeResult.Unchanged
                    fixture.merge(LOCAL_TRACK, "missing").shouldBeRight() shouldBe
                        TrackMergeResult.Unchanged
                    fixture.library.tracks() shouldHaveSize 2
                }
            }

            test("play history, favorites, playlist entries and pins move to the survivor") {
                runTest {
                    val fixture = separateTracks(this)
                    val queries = fixture.queries
                    queries.insertPlayEvent(SERVER_TRACK, serverId.value, 5_000L, 1L, 1L, 0L)
                    queries.updateTrackFavorite(
                        is_favorite = 1L,
                        favorited_at = 3_000L,
                        id = SERVER_TRACK,
                    )
                    queries.upsertPlaylist("pl-1", "Mix", null, null, null, null, 0L, 1L, 1L)
                    queries.insertPlaylistTrack("pl-1", SERVER_TRACK, 0L, 1L)
                    queries.insertSavedItem(PINNED_TRACK_KIND, SERVER_TRACK, 1L)

                    fixture.merge().shouldBeRight()

                    queries.selectTrackById(LOCAL_TRACK).executeAsOne().favorited_at shouldBe 3_000L

                    queries
                        .selectRecentPlayEvents(10L)
                        .executeAsList()
                        .map { it.track_id }
                        .shouldContainExactly(LOCAL_TRACK)
                    fixture.library.tracks().single().isFavorite shouldBe true
                    queries
                        .selectAllPlaylistTracks()
                        .executeAsList()
                        .map { it.track_id }
                        .shouldContainExactly(LOCAL_TRACK)
                    queries
                        .selectSavedItemIds(PINNED_TRACK_KIND)
                        .executeAsList()
                        .shouldContainExactly(LOCAL_TRACK)
                }
            }

            test("removing a source keeps the track playable and re-adding rejoins it") {
                runTest {
                    val fixture = separateTracks(this)
                    fixture.merge().shouldBeRight()

                    fixture.library.repository.removeSourceCatalog(localId).shouldBeRight()

                    fixture.library
                        .tracks()
                        .single()
                        .sources
                        .map { it.sourceId }
                        .shouldContainExactly(serverId)

                    fixture.library.syncLocal()

                    fixture.library
                        .tracks()
                        .single()
                        .sources
                        .map { it.sourceId }
                        .shouldContainExactlyInAnyOrder(localId, serverId)
                }
            }
        }

        context("unmerging") {
            test("the unmerged source becomes its own track and stays apart after a re-sync") {
                runTest {
                    val fixture = autoMergedTrack(this)

                    fixture.unmerge(LOCAL_TRACK, serverId).shouldBeRight() shouldBe
                        TrackId(SERVER_TRACK)
                    fixture.library.syncLocal()
                    fixture.library.syncServer()

                    fixture.library
                        .tracks()
                        .associate { it.id.value to it.sources.map { source -> source.sourceId } }
                        .shouldBe(
                            mapOf(
                                LOCAL_TRACK to listOf(localId),
                                SERVER_TRACK to listOf(serverId),
                            ),
                        )
                }
            }

            test("play history splits by the source that played it") {
                runTest {
                    val fixture = autoMergedTrack(this)
                    fixture.queries.insertPlayEvent(LOCAL_TRACK, localId.value, 5_000L, 1L, 1L, 0L)
                    fixture.queries.insertPlayEvent(LOCAL_TRACK, serverId.value, 6_000L, 1L, 1L, 0L)

                    fixture.unmerge(LOCAL_TRACK, serverId).shouldBeRight()

                    fixture.queries
                        .selectRecentPlayEvents(10L)
                        .executeAsList()
                        .associate { it.source_id to it.track_id }
                        .shouldBe(
                            mapOf(localId.value to LOCAL_TRACK, serverId.value to SERVER_TRACK),
                        )
                }
            }

            test("the favorite flag is copied while playlists and pins stay on the original") {
                runTest {
                    val fixture = autoMergedTrack(this)
                    val queries = fixture.queries
                    queries.updateTrackFavorite(
                        is_favorite = 1L,
                        favorited_at = 3_000L,
                        id = LOCAL_TRACK,
                    )
                    queries.upsertPlaylist("pl-1", "Mix", null, null, null, null, 0L, 1L, 1L)
                    queries.insertPlaylistTrack("pl-1", LOCAL_TRACK, 0L, 1L)
                    queries.insertSavedItem(PINNED_TRACK_KIND, LOCAL_TRACK, 1L)

                    fixture.unmerge(LOCAL_TRACK, serverId).shouldBeRight()

                    queries.selectTrackById(SERVER_TRACK).executeAsOne().favorited_at shouldBe
                        3_000L

                    fixture.library.tracks().map { it.isFavorite }.shouldContainExactly(true, true)
                    queries
                        .selectAllPlaylistTracks()
                        .executeAsList()
                        .map { it.track_id }
                        .shouldContainExactly(LOCAL_TRACK)
                    queries
                        .selectSavedItemIds(PINNED_TRACK_KIND)
                        .executeAsList()
                        .shouldContainExactly(LOCAL_TRACK)
                }
            }

            test("queue items and downloads of the source move with it") {
                runTest {
                    val fixture = autoMergedTrack(this)
                    val queries = fixture.queries
                    queries.insertQueueItemIfTrackExists(0L, serverId.value, 1L, 1L, LOCAL_TRACK)
                    queries.insertQueueItemIfTrackExists(1L, localId.value, 1L, 0L, LOCAL_TRACK)
                    queries.upsertDownloadItem(
                        "dl-1",
                        LOCAL_TRACK,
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

                    fixture.unmerge(LOCAL_TRACK, serverId).shouldBeRight()

                    queries
                        .selectQueueItems()
                        .executeAsList()
                        .map { it.track_id }
                        .shouldContainExactly(SERVER_TRACK, LOCAL_TRACK)
                    queries.selectDownloadById("dl-1").executeAsOne().track_id shouldBe SERVER_TRACK
                }
            }

            test("the unmerged source search results stay intact") {
                runTest {
                    val fixture = autoMergedTrack(this)

                    fixture.unmerge(LOCAL_TRACK, serverId).shouldBeRight()

                    fixture.library.repository.searchTracks("Harbour").first() shouldHaveSize 2
                }
            }

            test("unmerging the owner source makes a standalone track that survives re-adding") {
                runTest {
                    val fixture = autoMergedTrack(this)
                    val standaloneId = "$LOCAL_TRACK:standalone"

                    fixture.unmerge(LOCAL_TRACK, localId).shouldBeRight() shouldBe
                        TrackId(standaloneId)
                    fixture.library
                        .tracks()
                        .map { it.id.value }
                        .shouldContainExactlyInAnyOrder(
                            LOCAL_TRACK,
                            standaloneId,
                        )

                    fixture.library.repository.removeSourceCatalog(localId).shouldBeRight()
                    fixture.library.syncLocal()

                    fixture.library
                        .tracks()
                        .associate { it.id.value to it.sources.map { source -> source.sourceId } }
                        .shouldBe(
                            mapOf(
                                LOCAL_TRACK to listOf(serverId),
                                standaloneId to listOf(localId),
                            ),
                        )
                }
            }

            test("unmerging again does nothing") {
                runTest {
                    val fixture = autoMergedTrack(this)
                    fixture.unmerge(LOCAL_TRACK, serverId).shouldBeRight()
                    val before = fixture.library.tracks()

                    fixture.unmerge(LOCAL_TRACK, serverId).shouldBeRight() shouldBe null

                    fixture.library.tracks() shouldBe before
                }
            }

            test("the only source of a track cannot be unmerged") {
                runTest {
                    val fixture = separateTracks(this)

                    fixture.unmerge(LOCAL_TRACK, localId).shouldBeRight() shouldBe null
                    fixture.unmerge("missing", localId).shouldBeRight() shouldBe null

                    fixture.library.tracks() shouldHaveSize 2
                }
            }
        }

        context("possible duplicates") {
            test("a likely pair from different sources is listed") {
                runTest {
                    val fixture = separateTracks(this)

                    val pair = fixture.possibleDuplicates().single()

                    setOf(pair.first.id.value, pair.second.id.value)
                        .shouldBe(setOf(LOCAL_TRACK, SERVER_TRACK))
                }
            }

            test("a pair with a missing album and a loose duration gap is listed") {
                runTest {
                    val fixture =
                        separateTracks(
                            this,
                            serverAlbum = null,
                            serverDurationMs = LOOSE_DURATION_MS,
                        )

                    fixture.possibleDuplicates() shouldHaveSize 1
                }
            }

            test("a pair with a different album and a loose duration gap is not listed") {
                runTest {
                    val fixture = separateTracks(this, serverDurationMs = LOOSE_DURATION_MS)

                    fixture.possibleDuplicates().shouldBeEmpty()
                }
            }

            test("an automatically merged pair is not listed") {
                runTest { autoMergedTrack(this).possibleDuplicates().shouldBeEmpty() }
            }

            test("a dismissed pair is not listed") {
                runTest {
                    val fixture = separateTracks(this)

                    fixture.merges
                        .dismissPossibleDuplicate(TrackId(SERVER_TRACK), TrackId(LOCAL_TRACK))
                        .shouldBeRight()
                    fixture.merges
                        .dismissPossibleDuplicate(TrackId(LOCAL_TRACK), TrackId(SERVER_TRACK))
                        .shouldBeRight()

                    fixture.possibleDuplicates().shouldBeEmpty()
                    fixture.library.tracks() shouldHaveSize 2
                }
            }

            test("an unmerged pair is not listed") {
                runTest {
                    val fixture = autoMergedTrack(this)

                    fixture.unmerge(LOCAL_TRACK, serverId).shouldBeRight()

                    fixture.possibleDuplicates().shouldBeEmpty()
                }
            }

            test("a pair sharing a source is not listed") {
                runTest {
                    val library =
                        twoSourceLibrary(
                            local =
                                listOf(
                                    harbourLights("file-1"),
                                    harbourLights("file-2", albumTitle = OTHER_ALBUM),
                                ),
                        )
                    library.syncLocal()

                    fixtureFor(library).possibleDuplicates().shouldBeEmpty()
                }
            }

            test("merging a listed pair removes it from the list") {
                runTest {
                    val fixture = separateTracks(this)

                    fixture.merge().shouldBeRight()

                    fixture.possibleDuplicates().shouldBeEmpty()
                }
            }
        }
    })
