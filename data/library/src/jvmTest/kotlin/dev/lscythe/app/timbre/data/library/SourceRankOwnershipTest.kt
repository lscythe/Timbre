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

import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.extension.api.SourceTrack
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

private const val MBID = "mbid-1"
private const val LOCAL_ART = "file://art"

private val localCopy =
    harbourLights("file-1", recordingMbid = MBID, artworkUri = LOCAL_ART, isrc = "GBABC2600001")
        .copy(trackNumber = 3, discNumber = 1, releaseYear = 1999, genres = listOf("Folk"))

private val serverCopy =
    harbourLights(
        "srv-1",
        title = "Harbour Lights (Remaster)",
        albumTitle = "Night Ferry Deluxe",
        recordingMbid = MBID,
    )

private val bareServerCopy =
    SourceTrack(
        providerTrackId = "srv-1",
        title = "Harbour Lights (Remaster)",
        artistName = "",
        albumTitle = null,
        durationMs = 0L,
        recordingMbid = MBID,
    )

private fun TestScope.rankedLibrary(
    local: SourceTrack = localCopy,
    server: SourceTrack = serverCopy,
): TwoSourceLibrary = twoSourceLibrary(local = listOf(local), server = listOf(server))

private fun TwoSourceLibrary.rank(first: SourceId, second: SourceId) = rank(listOf(first, second))

private suspend fun TwoSourceLibrary.title(): String = tracks().single().title

private suspend fun TwoSourceLibrary.albums() = repository.observeAlbums().first()

class SourceRankOwnershipTest :
    FunSpec({
        test("an empty order leaves the first added source in charge") {
            runTest {
                val library = rankedLibrary()

                library.syncLocal()
                library.syncServer()
                library.syncServer()

                library.title() shouldBe "Harbour Lights"
            }
        }

        test("a higher ranked source takes over the details when it joins") {
            runTest {
                val library = rankedLibrary()
                library.rank(serverId, localId)

                library.syncLocal()
                library.syncServer()

                val track = library.tracks().single()
                track.title shouldBe "Harbour Lights (Remaster)"
                track.sources
                    .sortedBy { it.priority }
                    .map { it.sourceId }
                    .shouldContainExactly(localId, serverId)
            }
        }

        test("a listed source outranks an unlisted one") {
            runTest {
                val library = rankedLibrary()
                library.rank(listOf(serverId))

                library.syncLocal()
                library.syncServer()

                library.title() shouldBe "Harbour Lights (Remaster)"
            }
        }

        test("a joined source takes over on its next sync after the order changes") {
            runTest {
                val library = rankedLibrary()
                library.syncLocal()
                library.syncServer()

                library.rank(serverId, localId)
                library.syncServer()

                library.title() shouldBe "Harbour Lights (Remaster)"
                library.albums().map { it.title }.shouldContainExactly("Night Ferry Deluxe")
            }
        }

        test("repeated syncs in alternating order keep one track owned by the highest rank") {
            runTest {
                val library = rankedLibrary()
                library.rank(serverId, localId)
                library.syncLocal()
                library.syncServer()
                val owned = library.tracks().single()

                library.syncLocal()
                library.syncServer()
                library.syncLocal()

                library.tracks().single() shouldBe owned
                library.albums().map { it.title }.shouldContainExactly("Night Ferry Deluxe")
            }
        }

        test("an owner with missing details keeps what the other source provided") {
            runTest {
                val library = rankedLibrary(server = bareServerCopy)
                library.syncLocal()
                val before = library.tracks().single()
                library.rank(serverId, localId)

                library.syncServer()
                library.syncServer()

                val track = library.tracks().single()
                track.copy(sources = before.sources) shouldBe
                    before.copy(title = "Harbour Lights (Remaster)")
                val row = library.queries.selectTrackById(before.id.value).executeAsOne()
                row.isrc shouldBe "GBABC2600001"
            }
        }

        test("a renamed album keeps the artwork and year the owner lacks") {
            runTest {
                val library = rankedLibrary()
                library.rank(serverId, localId)

                library.syncLocal()
                library.syncServer()

                library.tracks().single().artworkUri shouldBe LOCAL_ART
                val album = library.albums().single()
                album.title shouldBe "Night Ferry Deluxe"
                album.artworkUri shouldBe LOCAL_ART
                album.releaseYear shouldBe 1999
            }
        }

        test("an owner without an album artist stays on the same compilation album") {
            runTest {
                val library =
                    rankedLibrary(
                        local = localCopy.copy(albumArtistName = "Various Artists"),
                        server = serverCopy.copy(albumTitle = "Night Ferry"),
                    )
                library.syncLocal()
                val albumId = library.albums().single().id
                library.rank(serverId, localId)

                library.syncServer()

                library.title() shouldBe "Harbour Lights (Remaster)"
                library.albums().single().id shouldBe albumId
            }
        }

        test("the only source still clears a removed detail") {
            runTest {
                val library = twoSourceLibrary(local = listOf(localCopy))
                library.rank(serverId, localId)
                library.syncLocal()

                library.local = listOf(localCopy.copy(artworkUri = null, genres = emptyList()))
                library.syncLocal()

                val track = library.tracks().single()
                track.artworkUri shouldBe null
                track.genres shouldBe emptyList()
            }
        }

        test("favorite and added date survive a takeover") {
            runTest {
                val library = rankedLibrary()
                library.syncLocal()
                val before = library.tracks().single()
                library.repository.toggleFavorite(before.id)
                library.rank(serverId, localId)
                library.nowEpochMs = 9_000L

                library.syncServer()

                val row = library.queries.selectTrackById(before.id.value).executeAsOne()
                row.title shouldBe "Harbour Lights (Remaster)"
                row.is_favorite shouldBe 1L
                row.added_at shouldBe 1_000L
            }
        }

        test("a paused source at the top of the order gives up the details") {
            runTest {
                val library = rankedLibrary()
                library.rank(serverId, localId)
                library.syncLocal()
                library.syncServer()

                library.pauseServer()
                library.syncLocal()

                library.title() shouldBe "Harbour Lights"
            }
        }

        test("a paused source gives up the details when no order is set") {
            runTest {
                val library = rankedLibrary()
                library.syncServer()
                library.syncLocal()
                library.title() shouldBe "Harbour Lights (Remaster)"

                library.pauseServer()
                library.syncLocal()

                library.title() shouldBe "Harbour Lights"
            }
        }

        test("a source joining a paused one takes the details even when it is not in the order") {
            runTest {
                val library = rankedLibrary()
                library.rank(listOf(serverId))
                library.syncServer()

                library.pauseServer()
                library.syncLocal()

                library.title() shouldBe "Harbour Lights"
            }
        }

        test("a sync still works when the order cannot be read") {
            runTest {
                val library = rankedLibrary()
                library.readProviderOrder = { error("settings unreadable") }

                library.syncLocal()
                library.syncServer()

                library.title() shouldBe "Harbour Lights"
            }
        }

        test("cancellation while reading the order is not swallowed") {
            runTest {
                val library = rankedLibrary()
                library.readProviderOrder = { throw CancellationException("stop") }

                shouldThrow<CancellationException> {
                    library.repository.syncSource(SourceId("builtin.local"))
                }
            }
        }
    })
