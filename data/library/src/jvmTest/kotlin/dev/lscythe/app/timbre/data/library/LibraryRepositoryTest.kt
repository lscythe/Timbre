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

import arrow.core.Either
import arrow.core.left
import arrow.core.right
import dev.lscythe.app.timbre.core.common.AppDispatchers
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.database.JvmDatabaseDriverFactory
import dev.lscythe.app.timbre.core.database.createTimbreDatabase
import dev.lscythe.app.timbre.core.model.AlbumId
import dev.lscythe.app.timbre.core.model.ArtistId
import dev.lscythe.app.timbre.core.model.AudioQuality
import dev.lscythe.app.timbre.core.model.GenreTag
import dev.lscythe.app.timbre.core.model.PlayEvent
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.source.NoOpExternalExtensionLoader
import dev.lscythe.app.timbre.core.source.SourceRegistry
import dev.lscythe.app.timbre.domain.library.SyncSummary
import dev.lscythe.app.timbre.extension.api.CatalogMusicSource
import dev.lscythe.app.timbre.extension.api.CatalogScan
import dev.lscythe.app.timbre.extension.api.ExtensionCapability
import dev.lscythe.app.timbre.extension.api.ExtensionError
import dev.lscythe.app.timbre.extension.api.ExtensionManifest
import dev.lscythe.app.timbre.extension.api.MusicSource
import dev.lscythe.app.timbre.extension.api.SourceAudioQuality
import dev.lscythe.app.timbre.extension.api.SourceTrack
import dev.lscythe.app.timbre.extension.api.StreamCandidate
import io.kotest.assertions.arrow.core.shouldBeLeft
import io.kotest.assertions.arrow.core.shouldBeRight
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class LibraryRepositoryTest :
    FunSpec({
        test("syncs catalog into tracks, albums, artists, sources, and genres") {
            runTest {
                val database = createTimbreDatabase(JvmDatabaseDriverFactory.inMemory())
                val localSourceId = SourceId("builtin.local")
                val source =
                    fakeCatalogSource(localSourceId.value) {
                        listOf(
                                SourceTrack(
                                    providerTrackId = "file-2",
                                    title = "Nuvole Bianche",
                                    artistName = "Ludovico Einaudi",
                                    albumTitle = "Una Mattina",
                                    trackNumber = 12,
                                    discNumber = 1,
                                    durationMs = 357_000L,
                                    releaseYear = 2004,
                                    artworkUri = "file:///art/una.jpg",
                                    genres = listOf("Classical", "Solo Piano"),
                                    uri = "file:///music/nuvole.flac",
                                    mimeType = "audio/flac",
                                ),
                                SourceTrack(
                                    providerTrackId = "file-1",
                                    title = "Una Mattina",
                                    artistName = "Ludovico Einaudi",
                                    albumTitle = "Una Mattina",
                                    trackNumber = 1,
                                    discNumber = 1,
                                    durationMs = 203_000L,
                                    releaseYear = 2004,
                                    genres = listOf("Classical"),
                                    uri = "file:///music/una.flac",
                                    mimeType = "audio/flac",
                                ),
                                SourceTrack(
                                    providerTrackId = "file-3",
                                    title = "Thunderstruck",
                                    artistName = "AC/DC",
                                    albumTitle = "The Razors Edge",
                                    trackNumber = 1,
                                    discNumber = 1,
                                    durationMs = 292_000L,
                                    releaseYear = 1990,
                                    genres = listOf("Hard Rock"),
                                    uri = "file:///music/thunder.flac",
                                    mimeType = "audio/flac",
                                ),
                            )
                            .right()
                    }
                val repo =
                    DefaultLibraryRepository(
                        database = database,
                        sourceRegistry = testRegistry(setOf(source)),
                        dispatchers = testDispatchers(),
                        clockEpochMs = { 5_000L },
                    )

                repo.syncSource(localSourceId).shouldBeRight() shouldBe
                    SyncSummary(scannedCount = 3, addedCount = 3, removedCount = 0)

                val tracks = repo.observeTracks().first()
                tracks.shouldHaveSize(3)
                val nuvole = tracks.first { track -> track.title == "Nuvole Bianche" }
                nuvole.id shouldBe TrackId("builtin.local:track:file-2")
                nuvole.albumId shouldBe AlbumId("album:ludovico-einaudi:una-mattina")
                nuvole.albumTitle shouldBe "Una Mattina"
                nuvole.artistIds.shouldContainExactly(
                    ArtistId("artist:ludovico-einaudi"),
                )
                nuvole.genres.shouldContainExactly(
                    GenreTag(primaryGenre = "Classical"),
                    GenreTag(primaryGenre = "Solo Piano"),
                )
                nuvole.sources.single().uri shouldBe "file:///music/nuvole.flac"
                nuvole.addedAtEpochMs shouldBe 5_000L

                repo
                    .observeAlbums()
                    .first()
                    .map { it.title }
                    .shouldContainExactly(
                        "The Razors Edge",
                        "Una Mattina",
                    )
                repo
                    .observeArtists()
                    .first()
                    .map { it.name }
                    .shouldContainExactly(
                        "AC/DC",
                        "Ludovico Einaudi",
                    )
                repo
                    .observeTracksByAlbum(
                        AlbumId("album:ludovico-einaudi:una-mattina"),
                    )
                    .first()
                    .map { it.title }
                    .shouldContainExactly("Una Mattina", "Nuvole Bianche")
                repo
                    .observeTracksByArtist(ArtistId("artist:ludovico-einaudi"))
                    .first()
                    .map { it.title }
                    .shouldContainExactly("Nuvole Bianche", "Una Mattina")
            }
        }

        test("re-syncs idempotently while preserving favorite flag, addedAt, queue, and history") {
            runTest {
                val database = createTimbreDatabase(JvmDatabaseDriverFactory.inMemory())
                val dispatchers = testDispatchers()
                val localSourceId = SourceId("builtin.local")
                var now = 1_000L
                val scan =
                    listOf(
                        SourceTrack(
                            providerTrackId = "p-1",
                            title = "Experience",
                            artistName = "Ludovico Einaudi",
                            albumTitle = "In a Time Lapse",
                            trackNumber = 1,
                            durationMs = 315_000L,
                            uri = "file:///experience.flac",
                        ),
                    )
                val libraryRepo =
                    DefaultLibraryRepository(
                        database = database,
                        sourceRegistry = testRegistry(setOf(fakeCatalogSource { scan.right() })),
                        dispatchers = dispatchers,
                        clockEpochMs = { now },
                    )
                val queries = database.timbreDatabaseQueries
                val historyRepo = DefaultPlayHistoryRepository(database, dispatchers)

                libraryRepo.syncSource(localSourceId).shouldBeRight() shouldBe
                    SyncSummary(scannedCount = 1, addedCount = 1, removedCount = 0)

                val trackId = TrackId("builtin.local:track:p-1")
                libraryRepo.toggleFavorite(trackId).shouldBeRight()
                queries.insertQueueItemIfTrackExists(
                    position = 0L,
                    source_id = localSourceId.value,
                    added_at = 1_500L,
                    is_current = 1L,
                    track_id = trackId.value,
                )
                historyRepo
                    .recordPlayEvent(
                        PlayEvent(
                            trackId = trackId,
                            sourceId = localSourceId,
                            startedAtEpochMs = 1_600L,
                            playedDurationMs = 315_000L,
                            isCompleted = true,
                            isSkipped = false,
                        ),
                    )
                    .shouldBeRight()

                now = 9_000L
                libraryRepo.syncSource(localSourceId).shouldBeRight() shouldBe
                    SyncSummary(scannedCount = 1, addedCount = 0, removedCount = 0)

                val reloaded = libraryRepo.observeTracks().first().single()
                reloaded.isFavorite shouldBe true
                reloaded.addedAtEpochMs shouldBe 1_000L
                queries.selectQueueItems().executeAsList().shouldHaveSize(1)
                historyRepo.observeRecentPlayEvents().first().shouldHaveSize(1)
            }
        }

        test("prunes stale tracks, albums, artists, and FTS5 rows when files disappear") {
            runTest {
                val database = createTimbreDatabase(JvmDatabaseDriverFactory.inMemory())
                val localSourceId = SourceId("builtin.local")
                var currentScan =
                    listOf(
                        SourceTrack(
                            providerTrackId = "keep-1",
                            title = "Keep Me",
                            artistName = "Staying Artist",
                            albumTitle = "Staying Album",
                            durationMs = 180_000L,
                        ),
                        SourceTrack(
                            providerTrackId = "drop-1",
                            title = "Vanishing Song",
                            artistName = "Removed Artist",
                            albumTitle = "Removed Album",
                            durationMs = 210_000L,
                        ),
                    )
                val repo =
                    DefaultLibraryRepository(
                        database = database,
                        sourceRegistry =
                            testRegistry(setOf(fakeCatalogSource { currentScan.right() })),
                        dispatchers = testDispatchers(),
                        clockEpochMs = { 2_000L },
                    )

                repo.syncSource(localSourceId).shouldBeRight() shouldBe
                    SyncSummary(scannedCount = 2, addedCount = 2, removedCount = 0)
                repo.searchTracks("Vanishing").first().shouldHaveSize(1)

                currentScan = listOf(currentScan.first())
                repo.syncSource(localSourceId).shouldBeRight() shouldBe
                    SyncSummary(scannedCount = 1, addedCount = 0, removedCount = 1)

                repo.observeTracks().first().map { it.title }.shouldContainExactly("Keep Me")
                repo.observeAlbums().first().map { it.title }.shouldContainExactly("Staying Album")
                repo.observeArtists().first().map { it.name }.shouldContainExactly("Staying Artist")
                repo.searchTracks("Vanishing").first().shouldBeEmpty()
                database.timbreDatabaseQueries
                    .searchTrackIdsFts("vanishing*")
                    .executeAsList()
                    .shouldBeEmpty()
            }
        }

        test("sanitizes FTS5 punctuation and operators safely and supports prefix search") {
            FtsQuerySanitizer.sanitize("AC/DC (Live) - '88") shouldBe "ac* dc* live* 88*"
            FtsQuerySanitizer.sanitize("*OR NOT*") shouldBe "or* not*"
            FtsQuerySanitizer.sanitize("   --- ***   ") shouldBe ""

            runTest {
                val database = createTimbreDatabase(JvmDatabaseDriverFactory.inMemory())
                val localSourceId = SourceId("builtin.local")
                val scan =
                    listOf(
                        SourceTrack(
                            providerTrackId = "acdc-1",
                            title = "Back in Black (Live) - '88",
                            artistName = "AC/DC",
                            albumTitle = "Live '88",
                            durationMs = 255_000L,
                            genres = listOf("Rock"),
                        ),
                        SourceTrack(
                            providerTrackId = "einaudi-1",
                            title = "Or Not To Be",
                            artistName = "Ludovico Einaudi",
                            albumTitle = "Islands",
                            durationMs = 200_000L,
                            genres = listOf("Classical"),
                        ),
                    )
                val repo =
                    DefaultLibraryRepository(
                        database = database,
                        sourceRegistry = testRegistry(setOf(fakeCatalogSource { scan.right() })),
                        dispatchers = testDispatchers(),
                        clockEpochMs = { 3_000L },
                    )
                repo.syncSource(localSourceId).shouldBeRight()

                repo
                    .searchTracks("AC/DC (Live) - '88")
                    .first()
                    .map { it.title }
                    .shouldContainExactly("Back in Black (Live) - '88")
                repo
                    .searchTracks("*OR NOT*")
                    .first()
                    .map { it.title }
                    .shouldContainExactly("Or Not To Be")
                repo
                    .searchTracks("ein")
                    .first()
                    .map { it.title }
                    .shouldContainExactly("Or Not To Be")
                repo
                    .searchTracks("   ***  ")
                    .first()
                    .map { it.title }
                    .shouldContainExactlyInAnyOrder("Back in Black (Live) - '88", "Or Not To Be")
            }
        }

        test("finds tracks by IDs in requested order, toggles favorites, and decodes qualities") {
            runTest {
                val database = createTimbreDatabase(JvmDatabaseDriverFactory.inMemory())
                val localSourceId = SourceId("builtin.local")
                val scan =
                    listOf(
                        SourceTrack("t1", "First", "Artist", durationMs = 100_000L),
                        SourceTrack("t2", "Second", "Artist", durationMs = 120_000L),
                    )
                val repo =
                    DefaultLibraryRepository(
                        database = database,
                        sourceRegistry = testRegistry(setOf(fakeCatalogSource { scan.right() })),
                        dispatchers = testDispatchers(),
                        clockEpochMs = { 4_000L },
                    )
                repo.syncSource(localSourceId).shouldBeRight()

                database.timbreDatabaseQueries.upsertTrackSource(
                    "builtin.local:t1",
                    "builtin.local:track:t1",
                    localSourceId.value,
                    "t1",
                    "file:///t1.flac",
                    "audio/flac",
                    """["LOSSLESS","UNKNOWN_QUALITY","HI_RES_LOSSLESS"]""",
                    0L,
                )
                database.timbreDatabaseQueries.upsertTrackSource(
                    "builtin.local:t2",
                    "builtin.local:track:t2",
                    localSourceId.value,
                    "t2",
                    "file:///t2.flac",
                    "audio/flac",
                    "{corrupt-json",
                    0L,
                )

                val id1 = TrackId("builtin.local:track:t1")
                val id2 = TrackId("builtin.local:track:t2")
                repo.findTracksByIds(emptyList()).shouldBeRight().shouldBeEmpty()

                val found =
                    repo.findTracksByIds(listOf(id2, id1, TrackId("missing"))).shouldBeRight()
                found.map { it.id }.shouldContainExactly(id2, id1)
                found[0].sources.single().availableQualities.shouldBeEmpty()
                found[1].sources.single().availableQualities shouldBe
                    setOf(AudioQuality.LOSSLESS, AudioQuality.HI_RES_LOSSLESS)

                repo.toggleFavorite(id1).shouldBeRight()
                repo.findTracksByIds(listOf(id1)).shouldBeRight().single().isFavorite shouldBe true
                database.timbreDatabaseQueries
                    .selectTrackById(id1.value)
                    .executeAsOne()
                    .favorited_at shouldBe 4_000L
                repo.toggleFavorite(id1).shouldBeRight()
                repo.findTracksByIds(listOf(id1)).shouldBeRight().single().isFavorite shouldBe false
                database.timbreDatabaseQueries
                    .selectTrackById(id1.value)
                    .executeAsOne()
                    .favorited_at shouldBe null
                repo
                    .toggleFavorite(TrackId("missing"))
                    .shouldBeLeft()
                    .shouldBeInstanceOf<AppError.Storage.DatabaseFailure>()
            }
        }

        test("propagates source errors when sync fails or source is missing or non-catalog") {
            runTest {
                val database = createTimbreDatabase(JvmDatabaseDriverFactory.inMemory())
                val unauthorizedSource =
                    fakeCatalogSource("builtin.remote") {
                        ExtensionError.Unauthorized(message = "Invalid API token").left()
                    }
                val streamOnlySource = fakeStreamOnlySource("builtin.radio")
                val repo =
                    DefaultLibraryRepository(
                        database = database,
                        sourceRegistry = testRegistry(setOf(unauthorizedSource, streamOnlySource)),
                        dispatchers = testDispatchers(),
                        clockEpochMs = { 1_000L },
                    )

                val authError =
                    repo
                        .syncSource(SourceId("builtin.remote"))
                        .shouldBeLeft()
                        .shouldBeInstanceOf<AppError.Source.ProviderFailure>()
                authError.sourceId shouldBe "builtin.remote"
                authError.message shouldBe "Invalid API token"

                repo
                    .syncSource(SourceId("missing.source"))
                    .shouldBeLeft()
                    .shouldBeInstanceOf<AppError.Source.NotFound>()
                repo
                    .syncSource(SourceId("builtin.radio"))
                    .shouldBeLeft()
                    .shouldBeInstanceOf<AppError.Source.NotFound>()
            }
        }
    })

internal fun TestScope.testDispatchers(): AppDispatchers {
    val dispatcher = StandardTestDispatcher(testScheduler)
    return object : AppDispatchers {
        override val main: CoroutineDispatcher = dispatcher
        override val io: CoroutineDispatcher = dispatcher
        override val default: CoroutineDispatcher = dispatcher
    }
}

internal fun TestScope.testRegistry(sources: Set<MusicSource>): SourceRegistry =
    SourceRegistry(
        builtInSources = sources,
        externalExtensionLoader = NoOpExternalExtensionLoader,
        scope = backgroundScope,
    )

internal fun fakeCatalogSource(
    id: String = "builtin.local",
    scanBlock: suspend () -> Either<ExtensionError, List<SourceTrack>>,
): CatalogMusicSource = fakeScanningSource(id) { scanBlock().map { tracks -> CatalogScan(tracks) } }

internal fun fakeScanningSource(
    id: String = "builtin.local",
    scanBlock: suspend () -> Either<ExtensionError, CatalogScan>,
): CatalogMusicSource =
    object : CatalogMusicSource {
        override val manifest =
            ExtensionManifest(
                id = id,
                name = id,
                version = "1.0.0",
                author = "Test",
                capabilities =
                    setOf(ExtensionCapability.STREAM_AUDIO, ExtensionCapability.BROWSE_LIBRARY),
                isBuiltIn = true,
            )

        override suspend fun search(
            query: String,
            limit: Int,
        ): Either<ExtensionError, List<SourceTrack>> = emptyList<SourceTrack>().right()

        override suspend fun resolveStreams(
            providerTrackId: String,
            requestedQuality: SourceAudioQuality,
        ): Either<ExtensionError, List<StreamCandidate>> = emptyList<StreamCandidate>().right()

        override suspend fun scanCatalog(): Either<ExtensionError, CatalogScan> = scanBlock()
    }

private fun fakeStreamOnlySource(id: String): MusicSource =
    object : MusicSource {
        override val manifest =
            ExtensionManifest(
                id = id,
                name = id,
                version = "1.0.0",
                author = "Test",
                capabilities = setOf(ExtensionCapability.STREAM_AUDIO),
                isBuiltIn = true,
            )

        override suspend fun search(
            query: String,
            limit: Int,
        ): Either<ExtensionError, List<SourceTrack>> = emptyList<SourceTrack>().right()

        override suspend fun resolveStreams(
            providerTrackId: String,
            requestedQuality: SourceAudioQuality,
        ): Either<ExtensionError, List<StreamCandidate>> = emptyList<StreamCandidate>().right()
    }
