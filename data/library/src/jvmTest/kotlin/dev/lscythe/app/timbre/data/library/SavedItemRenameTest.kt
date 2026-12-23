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
import dev.lscythe.app.timbre.core.model.TrackId
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

private val TwoSourceLibrary.saved: DefaultSavedItemsRepository
    get() = DefaultSavedItemsRepository(TimbreDatabase(driver), dispatchers)

private suspend fun TwoSourceLibrary.albumId(title: String) =
    repository.observeAlbums().first().single { it.title == title }.id

private suspend fun TwoSourceLibrary.saveOnlyAlbum() =
    saved.toggleSavedAlbum(repository.observeAlbums().first().single().id)

private suspend fun TwoSourceLibrary.followOnlyArtist() =
    saved.toggleFollowedArtist(repository.observeArtists().first().single().id)

private suspend fun TwoSourceLibrary.savedAlbums() = saved.observeSavedAlbumIds().first()

private suspend fun TwoSourceLibrary.followedArtists() = saved.observeFollowedArtistIds().first()

class SavedItemRenameTest :
    FunSpec({
        test("a saved album follows a retag that renames it") {
            runTest {
                val library = twoSourceLibrary(local = listOf(harbourLights("file-1")))
                library.syncLocal()
                library.saveOnlyAlbum()

                library.local = listOf(harbourLights("file-1", albumTitle = "Day Ferry"))
                library.syncLocal()

                library.savedAlbums().shouldContainExactly(library.albumId("Day Ferry"))
            }
        }

        test("a saved album follows a takeover that renames it") {
            runTest {
                val library =
                    twoSourceLibrary(
                        local = listOf(harbourLights("file-1", recordingMbid = "mbid-1")),
                        server =
                            listOf(
                                harbourLights(
                                    "srv-1",
                                    albumTitle = "Night Ferry Deluxe",
                                    recordingMbid = "mbid-1",
                                ),
                            ),
                    )
                library.syncLocal()
                library.saveOnlyAlbum()
                library.rank(listOf(serverId, localId))

                library.syncServer()

                library.savedAlbums().shouldContainExactly(library.albumId("Night Ferry Deluxe"))
            }
        }

        test("a saved album goes to the album most of its tracks moved to") {
            runTest {
                val tracks = listOf("one", "two", "three").map { harbourLights(it, title = it) }
                val library = twoSourceLibrary(local = tracks)
                library.syncLocal()
                library.saveOnlyAlbum()

                library.local =
                    listOf(
                        tracks[0].copy(albumTitle = "Single"),
                        tracks[1].copy(albumTitle = "Day Ferry"),
                        tracks[2].copy(albumTitle = "Day Ferry"),
                    )
                library.syncLocal()

                library.savedAlbums().shouldContainExactly(library.albumId("Day Ferry"))
            }
        }

        test("a rename onto an already saved album leaves one entry") {
            runTest {
                val first = harbourLights("one", title = "one")
                val second = harbourLights("two", title = "two", albumTitle = "Day Ferry")
                val library = twoSourceLibrary(local = listOf(first, second))
                library.syncLocal()
                library.saved.toggleSavedAlbum(library.albumId("Night Ferry"))
                library.saved.toggleSavedAlbum(library.albumId("Day Ferry"))

                library.local = listOf(first.copy(albumTitle = "Day Ferry"), second)
                library.syncLocal()

                library.savedAlbums().shouldContainExactly(library.albumId("Day Ferry"))
            }
        }

        test("a saved album that keeps a track stays saved") {
            runTest {
                val first = harbourLights("one", title = "one")
                val second = harbourLights("two", title = "two")
                val library = twoSourceLibrary(local = listOf(first, second))
                library.syncLocal()
                library.saveOnlyAlbum()
                val albumId = library.albumId("Night Ferry")

                library.local = listOf(first.copy(albumTitle = "Day Ferry"), second)
                library.syncLocal()

                library.savedAlbums().shouldContainExactly(albumId)
            }
        }

        test("a followed artist follows a retag that renames them") {
            runTest {
                val library = twoSourceLibrary(local = listOf(harbourLights("file-1")))
                library.syncLocal()
                library.followOnlyArtist()

                library.local = listOf(harbourLights("file-1").copy(artistName = "Marlow Fenn"))
                library.syncLocal()

                library
                    .followedArtists()
                    .shouldContainExactly(library.repository.observeArtists().first().single().id)
            }
        }

        test("a followed album artist follows a retag that renames them") {
            runTest {
                val track = harbourLights("file-1").copy(albumArtistName = "Harbour Choir")
                val library = twoSourceLibrary(local = listOf(track))
                library.syncLocal()
                val choir =
                    library.repository.observeArtists().first().single {
                        it.name == "Harbour Choir"
                    }
                library.saved.toggleFollowedArtist(choir.id)

                library.local = listOf(track.copy(albumArtistName = "Harbour Chorus"))
                library.syncLocal()

                val chorus =
                    library.repository.observeArtists().first().single {
                        it.name == "Harbour Chorus"
                    }
                library.followedArtists().shouldContainExactly(chorus.id)
            }
        }

        test("removing a source on purpose keeps its saved album for when it returns") {
            runTest {
                val library = twoSourceLibrary(server = listOf(harbourLights("srv-1")))
                library.syncServer()
                library.saveOnlyAlbum()
                val albumId = library.albumId("Night Ferry")

                library.repository.removeSourceCatalog(serverId)
                library.savedAlbums().shouldContainExactly(albumId)
                library.syncServer()

                library.albumId("Night Ferry") shouldBe albumId
                library.savedAlbums().shouldContainExactly(albumId)
            }
        }

        test("a saved album follows its tracks through a manual merge") {
            runTest {
                val library =
                    twoSourceLibrary(
                        local = listOf(harbourLights("file-1")),
                        server = listOf(harbourLights("srv-1", albumTitle = "Day Ferry")),
                    )
                library.syncLocal()
                library.nowEpochMs = 2_000L
                library.syncServer()
                library.saved.toggleSavedAlbum(library.albumId("Day Ferry"))
                val (older, newer) = library.tracks().sortedBy { it.addedAtEpochMs }.map { it.id }

                DefaultTrackMergeRepository(TimbreDatabase(library.driver), library.dispatchers)
                    .mergeTracks(TrackId(older.value), TrackId(newer.value))

                library.savedAlbums().shouldContainExactly(library.albumId("Night Ferry"))
            }
        }
    })
