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
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.database.JvmDatabaseDriverFactory
import dev.lscythe.app.timbre.core.database.createTimbreDatabase
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.source.NoOpExternalExtensionLoader
import dev.lscythe.app.timbre.core.source.SourceRegistry
import dev.lscythe.app.timbre.domain.library.LibraryRepository
import dev.lscythe.app.timbre.extension.api.CatalogScan
import dev.lscythe.app.timbre.extension.api.MusicSource
import dev.lscythe.app.timbre.extension.api.ScanCoverage
import dev.lscythe.app.timbre.extension.api.SourcePlaylist
import dev.lscythe.app.timbre.extension.api.SourceTrack
import io.kotest.assertions.arrow.core.shouldBeLeft
import io.kotest.assertions.arrow.core.shouldBeRight
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class LibraryRepositoryCatalogTest :
    FunSpec({
        test("matches accented names regardless of case and diacritics") {
            runTest {
                val repo =
                    repositoryScanning(
                        SourceTrack(
                            providerTrackId = "olafur-1",
                            title = "Saman",
                            artistName = "Ólafur Arnalds",
                            durationMs = 200_000L,
                        ),
                    )
                repo.syncLocal()

                repo.searchTracks("Ólafur").first().map { it.title }.shouldContainExactly("Saman")
                repo.searchTracks("olafur").first().map { it.title }.shouldContainExactly("Saman")
            }
        }

        test("groups tracks from different artists into one album by album artist") {
            runTest {
                val repo =
                    repositoryScanning(
                        *listOf("Artist A", "Artist B")
                            .mapIndexed { index, artist ->
                                SourceTrack(
                                    providerTrackId = "comp-$index",
                                    title = "Song $index",
                                    artistName = artist,
                                    albumArtistName = "Various Artists",
                                    albumTitle = "Now That's Music",
                                    durationMs = 200_000L,
                                )
                            }
                            .toTypedArray(),
                    )
                repo.syncLocal()

                val album = repo.observeAlbums().first().single()
                album.artistName shouldBe "Various Artists"
                repo.observeTracksByAlbum(album.id).first().shouldHaveSize(2)
                repo
                    .observeArtists()
                    .first()
                    .map { it.name }
                    .shouldContainExactlyInAnyOrder("Artist A", "Artist B", "Various Artists")
            }
        }

        test("keeps album artwork and year when a later track of the album has none") {
            runTest {
                val repo =
                    repositoryScanning(
                        SourceTrack(
                            providerTrackId = "01",
                            title = "Opening",
                            artistName = "Artist",
                            albumTitle = "Album",
                            releaseYear = 2019,
                            artworkUri = "file:/art/album.jpg",
                            durationMs = 200_000L,
                        ),
                        SourceTrack(
                            providerTrackId = "02",
                            title = "Closing",
                            artistName = "Artist",
                            albumTitle = "Album",
                            durationMs = 200_000L,
                        ),
                    )
                repo.syncLocal()

                val album = repo.observeAlbums().first().single()
                album.artworkUri shouldBe "file:/art/album.jpg"
                album.releaseYear shouldBe 2019
            }
        }

        test("keeps tracks outside the scan's coverage instead of pruning them") {
            runTest {
                val internalTrack = trackAt("content://media/external_primary/audio/media/1")
                val sdCardTrack = trackAt("content://media/1234-5678/audio/media/2")
                var scan = CatalogScan(listOf(internalTrack, sdCardTrack))
                val repo =
                    DefaultLibraryRepository(
                        database = createTimbreDatabase(JvmDatabaseDriverFactory.inMemory()),
                        sourceRegistry = testRegistry(setOf(fakeScanningSource { scan.right() })),
                        dispatchers = testDispatchers(),
                    )
                repo.syncLocal()

                scan =
                    CatalogScan(
                        tracks = emptyList(),
                        coverage = ScanCoverage.Only(setOf("content://media/external_primary/")),
                    )
                repo.syncSource(SourceId("builtin.local")).shouldBeRight().removedCount shouldBe 1

                repo
                    .observeTracks()
                    .first()
                    .map { it.title }
                    .shouldContainExactly(sdCardTrack.title)
            }
        }

        test("prunes tracks from reachable folders while a missing folder is protected") {
            runTest {
                val presentTrack = trackAt("file:/Users/me/Music/present.flac")
                val unpluggedTrack = trackAt("file:/Volumes/FLAC/unplugged.flac")
                var scan = CatalogScan(listOf(presentTrack, unpluggedTrack))
                val repo =
                    DefaultLibraryRepository(
                        database = createTimbreDatabase(JvmDatabaseDriverFactory.inMemory()),
                        sourceRegistry = testRegistry(setOf(fakeScanningSource { scan.right() })),
                        dispatchers = testDispatchers(),
                    )
                repo.syncLocal()

                scan =
                    CatalogScan(
                        tracks = emptyList(),
                        coverage = ScanCoverage.AllExcept(setOf("file:/Volumes/FLAC/")),
                    )
                repo.syncLocal()

                repo
                    .observeTracks()
                    .first()
                    .map { it.title }
                    .shouldContainExactly(unpluggedTrack.title)
            }
        }

        test("finds tracks by more IDs than SQLite binds in one statement") {
            runTest {
                val repo =
                    repositoryScanning(SourceTrack("t1", "First", "Artist", durationMs = 100_000L))
                repo.syncLocal()

                val missingIds = List(40_000) { index -> TrackId("missing-$index") }
                repo
                    .findTracksByIds(missingIds + TrackId("builtin.local:track:t1"))
                    .shouldBeRight()
                    .map { it.title }
                    .shouldContainExactly("First")
            }
        }

        test("removes only targeted remote catalog and FTS entries while keeping local tracks") {
            runTest {
                val remoteSourceId = SourceId("opensubsonic:srv-1")
                val localSource =
                    fakeCatalogSource(id = "builtin.local") {
                        listOf(
                                SourceTrack(
                                    providerTrackId = "local-1",
                                    title = "Local Nocturne",
                                    artistName = "Local Artist",
                                    albumTitle = "Local Album",
                                    durationMs = 210_000L,
                                ),
                            )
                            .right()
                    }
                val remoteSource =
                    fakeCatalogSource(id = remoteSourceId.value) {
                        listOf(
                                SourceTrack(
                                    providerTrackId = "remote-1",
                                    title = "Remote Echo",
                                    artistName = "Remote Artist",
                                    albumTitle = "Remote Album",
                                    durationMs = 195_000L,
                                ),
                                SourceTrack(
                                    providerTrackId = "remote-2",
                                    title = "Remote Horizon",
                                    artistName = "Remote Artist",
                                    albumTitle = "Remote Album",
                                    durationMs = 240_000L,
                                ),
                            )
                            .right()
                    }
                val repo =
                    DefaultLibraryRepository(
                        database = createTimbreDatabase(JvmDatabaseDriverFactory.inMemory()),
                        sourceRegistry = testRegistry(setOf(localSource, remoteSource)),
                        dispatchers = testDispatchers(),
                    )
                repo.syncLocal()
                repo.syncSource(remoteSourceId).shouldBeRight()

                repo.observeTracks().first().shouldHaveSize(3)
                repo.searchTracks("Remote").first().shouldHaveSize(2)

                repo.removeSourceCatalog(remoteSourceId).shouldBeRight() shouldBe 2

                repo.observeTracks().first().map { it.title }.shouldContainExactly("Local Nocturne")
                repo.observeAlbums().first().map { it.title }.shouldContainExactly("Local Album")
                repo.observeArtists().first().map { it.name }.shouldContainExactly("Local Artist")
                repo.searchTracks("Remote").first().shouldBeEmpty()
                repo
                    .searchTracks("Local")
                    .first()
                    .map { it.title }
                    .shouldContainExactly("Local Nocturne")
            }
        }

        test(
            "an empty scan of a source that has tracks fails and keeps tracks, playlists and likes",
        ) {
            runTest {
                val remoteSourceId = SourceId("opensubsonic:srv-1")
                var scanned =
                    listOf(
                        SourceTrack(
                            providerTrackId = "remote-1",
                            title = "Remote Echo",
                            artistName = "Remote Artist",
                            albumTitle = "Remote Album",
                            durationMs = 195_000L,
                        ),
                    )
                val database = createTimbreDatabase(JvmDatabaseDriverFactory.inMemory())
                val repo =
                    DefaultLibraryRepository(
                        database = database,
                        sourceRegistry =
                            testRegistry(
                                setOf(
                                    fakeCatalogSource(id = remoteSourceId.value) {
                                        scanned.right()
                                    },
                                ),
                            ),
                        dispatchers = testDispatchers(),
                    )
                val playlists = DefaultPlaylistRepository(database, testDispatchers())
                repo.syncSource(remoteSourceId).shouldBeRight()
                val trackId = repo.observeTracks().first().single().id
                repo.toggleFavorite(trackId).shouldBeRight()
                val playlistId =
                    playlists.createPlaylistWithTracks("Mix", listOf(trackId)).shouldBeRight()

                scanned = emptyList()
                repo.syncSource(remoteSourceId).shouldBeLeft()

                repo.observeTracks().first().single().isFavorite shouldBe true
                repo
                    .observeTracksByPlaylist(playlistId)
                    .first()
                    .map { it.id }
                    .shouldContainExactly(trackId)
            }
        }

        test("an empty scan of a source with no tracks still succeeds") {
            runTest {
                val repo = repositoryScanning()
                repo.syncLocal()
                repo.observeTracks().first().shouldBeEmpty()
            }
        }

        test("explicit source removal still deletes tracks, playlist entries and likes") {
            runTest {
                val remoteSourceId = SourceId("opensubsonic:srv-1")
                val database = createTimbreDatabase(JvmDatabaseDriverFactory.inMemory())
                val repo =
                    DefaultLibraryRepository(
                        database = database,
                        sourceRegistry =
                            testRegistry(
                                setOf(
                                    fakeCatalogSource(id = remoteSourceId.value) {
                                        listOf(
                                                SourceTrack(
                                                    providerTrackId = "remote-1",
                                                    title = "Remote Echo",
                                                    artistName = "Remote Artist",
                                                    durationMs = 195_000L,
                                                ),
                                            )
                                            .right()
                                    },
                                ),
                            ),
                        dispatchers = testDispatchers(),
                    )
                val playlists = DefaultPlaylistRepository(database, testDispatchers())
                repo.syncSource(remoteSourceId).shouldBeRight()
                val trackId = repo.observeTracks().first().single().id
                repo.toggleFavorite(trackId).shouldBeRight()
                val playlistId =
                    playlists.createPlaylistWithTracks("Mix", listOf(trackId)).shouldBeRight()

                repo.removeSourceCatalog(remoteSourceId).shouldBeRight() shouldBe 1

                repo.observeTracks().first().shouldBeEmpty()
                repo.observeTracksByPlaylist(playlistId).first().shouldBeEmpty()
            }
        }

        test(
            "returns Source.NotFound and persists zero tracks when source is removed during scan",
        ) {
            runTest {
                val dynamicSourceId = SourceId("builtin.opensubsonic.srv-1")
                val scanStarted = CompletableDeferred<Unit>()
                val releaseScan = CompletableDeferred<Unit>()
                val remoteSource =
                    fakeCatalogSource(id = dynamicSourceId.value) {
                        scanStarted.complete(Unit)
                        releaseScan.await()
                        listOf(
                                SourceTrack(
                                    providerTrackId = "ghost-1",
                                    title = "Ghost Track",
                                    artistName = "Ghost Artist",
                                    albumTitle = "Ghost Album",
                                    durationMs = 180_000L,
                                ),
                            )
                            .right()
                    }
                val dynamicSources = MutableStateFlow<List<MusicSource>>(listOf(remoteSource))
                val registry =
                    SourceRegistry(
                        builtInSources = emptySet(),
                        externalExtensionLoader = NoOpExternalExtensionLoader,
                        scope = backgroundScope,
                        dynamicSources = dynamicSources,
                    )
                val repo =
                    DefaultLibraryRepository(
                        database = createTimbreDatabase(JvmDatabaseDriverFactory.inMemory()),
                        sourceRegistry = registry,
                        dispatchers = testDispatchers(),
                    )

                val syncJob = async { repo.syncSource(dynamicSourceId) }
                scanStarted.await()
                dynamicSources.value = emptyList()
                releaseScan.complete(Unit)

                syncJob.await().shouldBeLeft().shouldBeInstanceOf<AppError.Source.NotFound>()
                repo.observeTracks().first().shouldBeEmpty()
                repo.observeAlbums().first().shouldBeEmpty()
                repo.observeArtists().first().shouldBeEmpty()
            }
        }

        test("imports CatalogScan playlists idempotently and resolves tracks via track_source") {
            runTest {
                val trackA =
                    SourceTrack(
                        providerTrackId = "t-a",
                        title = "Alpha",
                        artistName = "Artist",
                        durationMs = 100_000L,
                    )
                val trackB =
                    SourceTrack(
                        providerTrackId = "t-b",
                        title = "Beta",
                        artistName = "Artist",
                        durationMs = 120_000L,
                    )
                var scan =
                    CatalogScan(
                        tracks = listOf(trackA, trackB),
                        playlists =
                            listOf(
                                SourcePlaylist(
                                    providerPlaylistId = "file:/music/favs.m3u8",
                                    name = "Roadtrip",
                                    trackProviderIds = listOf("t-b", "t-a", "missing"),
                                ),
                            ),
                    )
                val repo =
                    DefaultLibraryRepository(
                        database = createTimbreDatabase(JvmDatabaseDriverFactory.inMemory()),
                        sourceRegistry = testRegistry(setOf(fakeScanningSource { scan.right() })),
                        dispatchers = testDispatchers(),
                    )

                repo.syncLocal()
                val firstPlaylists = repo.observePlaylists().first()
                firstPlaylists.shouldHaveSize(1)
                val imported = firstPlaylists.single()
                imported.name shouldBe "Roadtrip"
                repo
                    .observeTracksByPlaylist(imported.id)
                    .first()
                    .map { it.title }
                    .shouldContainExactly("Beta", "Alpha")

                scan =
                    scan.copy(
                        playlists =
                            listOf(
                                SourcePlaylist(
                                    providerPlaylistId = "file:/music/favs.m3u8",
                                    name = "Roadtrip Updated",
                                    trackProviderIds = listOf("t-a"),
                                ),
                            ),
                    )
                repo.syncLocal()
                val secondPlaylists = repo.observePlaylists().first()
                secondPlaylists.shouldHaveSize(1)
                secondPlaylists.single().id shouldBe imported.id
                secondPlaylists.single().name shouldBe "Roadtrip Updated"
                repo
                    .observeTracksByPlaylist(imported.id)
                    .first()
                    .map { it.title }
                    .shouldContainExactly("Alpha")
            }
        }
    })

private fun TestScope.repositoryScanning(vararg scan: SourceTrack): LibraryRepository =
    DefaultLibraryRepository(
        database = createTimbreDatabase(JvmDatabaseDriverFactory.inMemory()),
        sourceRegistry = testRegistry(setOf(fakeCatalogSource { scan.toList().right() })),
        dispatchers = testDispatchers(),
    )

private suspend fun LibraryRepository.syncLocal() {
    syncSource(SourceId("builtin.local")).shouldBeRight()
}

private fun trackAt(uri: String): SourceTrack =
    SourceTrack(
        providerTrackId = uri.substringAfterLast('/'),
        title = uri.substringAfterLast('/'),
        artistName = "Artist",
        durationMs = 100_000L,
        uri = uri,
    )
