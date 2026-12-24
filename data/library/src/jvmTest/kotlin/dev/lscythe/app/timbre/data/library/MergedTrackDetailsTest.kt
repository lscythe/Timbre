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

private const val MERGED_TRACK = "builtin.local:track:file-1"
private const val SERVER_ALBUM = "Other Album"

private val detailedLocal =
    harbourLights("file-1", artworkUri = "file://art", isrc = "GBABC2600001")
        .copy(trackNumber = 3, releaseYear = 1999, genres = listOf("Folk"))

private val detailedServer =
    harbourLights("srv-1", title = "Harbour Lights (Live)", albumTitle = SERVER_ALBUM)
        .copy(artistName = "Marlowe Fen Trio", trackNumber = 7, genres = listOf("Jazz"))

private suspend fun tracksWithDifferentDetails(
    scope: TestScope,
    local: SourceTrack = detailedLocal,
    server: SourceTrack = detailedServer,
): MergeFixture {
    val library = scope.twoSourceLibrary(local = listOf(local), server = listOf(server))
    library.nowEpochMs = 1_000L
    library.syncLocal()
    library.nowEpochMs = 2_000L
    library.syncServer()
    library.rank(listOf(serverId, localId))
    return scope.fixtureFor(library)
}

class MergedTrackDetailsTest :
    FunSpec({
        test("the details come from the highest ranked source right away") {
            runTest {
                val fixture = tracksWithDifferentDetails(this)

                fixture.merge().shouldBeRight()

                val library = fixture.library
                val track = library.tracks().single()
                track.id.value shouldBe MERGED_TRACK
                track.title shouldBe "Harbour Lights (Live)"
                track.trackNumber shouldBe 7
                track.artworkUri shouldBe "file://art"
                track.releaseYear shouldBe 1999
                track.genres.map { it.primaryGenre }.shouldContainExactlyInAnyOrder("Jazz", "Folk")
                library.repository
                    .observeAlbums()
                    .first()
                    .map { it.title }
                    .shouldContainExactly(SERVER_ALBUM)
                library.repository
                    .observeArtists()
                    .first()
                    .map { it.name }
                    .shouldContainExactly("Marlowe Fen Trio")
                library.repository
                    .searchTracks("live")
                    .first()
                    .map { it.id.value }
                    .shouldContainExactly(MERGED_TRACK)
                val row = fixture.queries.selectTrackById(MERGED_TRACK).executeAsOne()
                row.isrc shouldBe "GBABC2600001"
                row.added_at shouldBe 1_000L
            }
        }

        test("a merge gives the same details as the next sync") {
            runTest {
                val fixture = tracksWithDifferentDetails(this)
                fixture.merge().shouldBeRight()
                val merged = fixture.library.tracks().single()

                fixture.library.syncServer()
                fixture.library.syncLocal()

                fixture.library.tracks().single() shouldBe merged
            }
        }

        test("a paused source does not take the details in a merge") {
            runTest {
                val fixture = tracksWithDifferentDetails(this)
                fixture.library.pauseServer()

                fixture.merge().shouldBeRight()

                fixture.library.tracks().single().title shouldBe "Harbour Lights"
            }
        }

        test("missing details fall back to the other track") {
            runTest {
                val fixture =
                    tracksWithDifferentDetails(
                        this,
                        server =
                            SourceTrack(
                                providerTrackId = "srv-1",
                                title = "",
                                artistName = "",
                                albumTitle = null,
                                durationMs = 0L,
                            ),
                    )
                val before = fixture.library.tracks().single { it.id.value == MERGED_TRACK }

                fixture.merge().shouldBeRight()

                val track = fixture.library.tracks().single()
                track.copy(sources = before.sources) shouldBe before
                fixture.queries
                    .selectTracksByArtistId("artist:marlowe-fen")
                    .executeAsList() shouldHaveSize 1
            }
        }

        test("a merge does not split a compilation album") {
            runTest {
                val fixture =
                    tracksWithDifferentDetails(
                        this,
                        local = detailedLocal.copy(albumArtistName = "Various Artists"),
                        server = detailedServer.copy(albumTitle = "Night Ferry"),
                    )
                val before = fixture.library.tracks().single { it.id.value == MERGED_TRACK }

                fixture.merge().shouldBeRight()

                fixture.library.tracks().single().albumId shouldBe before.albumId
            }
        }

        test("a merge still works when the order cannot be read") {
            runTest {
                val fixture = tracksWithDifferentDetails(this)
                fixture.library.readProviderOrder = { error("settings unreadable") }

                fixture.merge().shouldBeRight()

                fixture.library.tracks().single().title shouldBe "Harbour Lights"
            }
        }
    })
