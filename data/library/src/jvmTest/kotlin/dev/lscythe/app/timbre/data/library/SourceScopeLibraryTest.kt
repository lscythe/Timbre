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
import dev.lscythe.app.timbre.domain.library.ScopableSource
import dev.lscythe.app.timbre.domain.library.SourceScope
import dev.lscythe.app.timbre.extension.api.SourceTrack
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.collections.shouldHaveSize
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

private const val SERVER_DISPLAY_NAME = "Home Navidrome"

private fun track(providerTrackId: String, title: String, artist: String, album: String) =
    SourceTrack(
        providerTrackId = providerTrackId,
        title = title,
        artistName = artist,
        albumTitle = album,
        durationMs = 200_000L,
    )

private suspend fun scopedLibrary(testScope: TestScope): TwoSourceLibrary {
    val library =
        testScope.twoSourceLibrary(
            local =
                listOf(
                    harbourLights("file-1"),
                    track("file-2", "Tide Song", "Tide Walkers", "Low Tide"),
                ),
            server =
                listOf(
                    harbourLights("srv-1"),
                    track("srv-2", "Salt Road", "Other Band", "Salt Flats"),
                ),
        )
    library.syncLocal()
    library.syncServer()
    return library
}

private fun TwoSourceLibrary.addAccount(sourceId: SourceId, name: String, enabled: Boolean) {
    queries.upsertServerAccount(
        id = "account-${sourceId.value}",
        source_id = sourceId.value,
        display_name = name,
        base_url = "https://example.test",
        username = "user",
        credential_id = "credential",
        is_enabled = if (enabled) 1L else 0L,
        created_at = 1L,
        server_type = "OPENSUBSONIC",
        use_legacy_auth = 0L,
        last_synced_at = null,
        last_sync_error = null,
        track_count = 0L,
    )
}

private val onlyLocal = SourceScope.Only(localId)
private val onlyServer = SourceScope.Only(serverId)

class SourceScopeLibraryTest :
    FunSpec({
        context("tracks") {
            test("All lists every track once") {
                runTest {
                    val library = scopedLibrary(this)

                    library.repository
                        .observeTracks(SourceScope.All)
                        .first()
                        .map { it.title }
                        .shouldContainExactlyInAnyOrder("Harbour Lights", "Tide Song", "Salt Road")
                }
            }

            test("Only local lists local tracks including the merged one") {
                runTest {
                    val library = scopedLibrary(this)

                    library.repository
                        .observeTracks(onlyLocal)
                        .first()
                        .map { it.title }
                        .shouldContainExactlyInAnyOrder("Harbour Lights", "Tide Song")
                }
            }

            test("Only server lists server tracks including the merged one") {
                runTest {
                    val library = scopedLibrary(this)

                    library.repository
                        .observeTracks(onlyServer)
                        .first()
                        .map { it.title }
                        .shouldContainExactlyInAnyOrder("Harbour Lights", "Salt Road")
                }
            }

            test("a scoped merged track keeps every source for playback failover") {
                runTest {
                    val library = scopedLibrary(this)

                    val merged =
                        library.repository.observeTracks(onlyServer).first().first {
                            it.title == "Harbour Lights"
                        }

                    merged.sources.map { it.sourceId }.shouldContainExactly(localId, serverId)
                }
            }

            test("an empty Subset lists nothing") {
                runTest {
                    val library = scopedLibrary(this)

                    library.repository
                        .observeTracks(SourceScope.Subset(emptySet()))
                        .first() shouldHaveSize 0
                }
            }

            test("a Subset of both sources lists everything once") {
                runTest {
                    val library = scopedLibrary(this)

                    library.repository
                        .observeTracks(SourceScope.Subset(setOf(localId, serverId)))
                        .first() shouldHaveSize 3
                }
            }
        }

        context("albums and artists") {
            test("albums follow the scope") {
                runTest {
                    val library = scopedLibrary(this)

                    library.repository
                        .observeAlbums(onlyLocal)
                        .first()
                        .map { it.title }
                        .shouldContainExactlyInAnyOrder("Night Ferry", "Low Tide")
                    library.repository
                        .observeAlbums(onlyServer)
                        .first()
                        .map { it.title }
                        .shouldContainExactlyInAnyOrder("Night Ferry", "Salt Flats")
                    library.repository.observeAlbums(SourceScope.All).first() shouldHaveSize 3
                }
            }

            test("artists follow the scope") {
                runTest {
                    val library = scopedLibrary(this)

                    library.repository
                        .observeArtists(onlyLocal)
                        .first()
                        .map { it.name }
                        .shouldContainExactlyInAnyOrder("Marlowe Fen", "Tide Walkers")
                    library.repository
                        .observeArtists(onlyServer)
                        .first()
                        .map { it.name }
                        .shouldContainExactlyInAnyOrder("Marlowe Fen", "Other Band")
                    library.repository.observeArtists(SourceScope.All).first() shouldHaveSize 3
                }
            }
        }

        context("search and detail listings") {
            test("search is limited to the scope") {
                runTest {
                    val library = scopedLibrary(this)

                    library.repository
                        .searchTracks("Salt", onlyLocal)
                        .first()
                        .shouldContainExactly(emptyList())
                    library.repository
                        .searchTracks("Salt", onlyServer)
                        .first()
                        .map { it.title }
                        .shouldContainExactly("Salt Road")
                }
            }

            test("a blank search follows the scope") {
                runTest {
                    val library = scopedLibrary(this)

                    library.repository.searchTracks("", onlyLocal).first() shouldHaveSize 2
                }
            }

            test("tracks by album are limited to the scope") {
                runTest {
                    val library = scopedLibrary(this)
                    val lowTide =
                        library.repository.observeAlbums(SourceScope.All).first().first {
                            it.title == "Low Tide"
                        }

                    library.repository
                        .observeTracksByAlbum(lowTide.id, onlyLocal)
                        .first()
                        .map { it.title }
                        .shouldContainExactly("Tide Song")
                    library.repository
                        .observeTracksByAlbum(lowTide.id, onlyServer)
                        .first() shouldHaveSize 0
                }
            }

            test("tracks by artist are limited to the scope") {
                runTest {
                    val library = scopedLibrary(this)
                    val marlowe =
                        library.repository.observeArtists(SourceScope.All).first().first {
                            it.name == "Marlowe Fen"
                        }

                    library.repository
                        .observeTracksByArtist(marlowe.id, onlyServer)
                        .first()
                        .map { it.title }
                        .shouldContainExactly("Harbour Lights")
                }
            }
        }

        context("scopable sources") {
            test("lists local first then the server with its account name") {
                runTest {
                    val library = scopedLibrary(this)
                    library.addAccount(serverId, SERVER_DISPLAY_NAME, enabled = true)

                    library.repository
                        .observeScopableSources()
                        .first()
                        .shouldContainExactly(
                            ScopableSource(localId, null),
                            ScopableSource(serverId, SERVER_DISPLAY_NAME),
                        )
                }
            }

            test("a disabled account is excluded") {
                runTest {
                    val library = scopedLibrary(this)
                    library.addAccount(serverId, SERVER_DISPLAY_NAME, enabled = false)

                    library.repository
                        .observeScopableSources()
                        .first()
                        .shouldContainExactly(ScopableSource(localId, null))
                }
            }

            test("a source without tracks is excluded") {
                runTest {
                    val library = twoSourceLibrary(local = listOf(harbourLights("file-1")))
                    library.syncLocal()
                    library.addAccount(serverId, SERVER_DISPLAY_NAME, enabled = true)

                    library.repository
                        .observeScopableSources()
                        .first()
                        .shouldContainExactly(ScopableSource(localId, null))
                }
            }
        }
    })
