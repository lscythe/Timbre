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

package dev.lscythe.app.timbre.data.server

import arrow.core.Either
import arrow.core.right
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.database.JvmDatabaseDriverFactory
import dev.lscythe.app.timbre.core.database.createTimbreDatabase
import dev.lscythe.app.timbre.core.model.Album
import dev.lscythe.app.timbre.core.model.AlbumId
import dev.lscythe.app.timbre.core.model.Artist
import dev.lscythe.app.timbre.core.model.ArtistId
import dev.lscythe.app.timbre.core.model.Playlist
import dev.lscythe.app.timbre.core.model.PlaylistId
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.domain.library.LibraryRepository
import dev.lscythe.app.timbre.domain.library.ScopableSource
import dev.lscythe.app.timbre.domain.library.SourceScope
import dev.lscythe.app.timbre.domain.library.SyncSummary
import dev.lscythe.app.timbre.domain.server.ServerAccountDraft
import dev.lscythe.app.timbre.domain.server.ServerSourceSynchronizer
import dev.lscythe.app.timbre.domain.server.SyncAllEnabledServersUseCase
import dev.lscythe.app.timbre.domain.server.SyncServerAccountUseCase
import io.kotest.assertions.arrow.core.shouldBeRight
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class CoroutineRemoteSyncSchedulerTest :
    FunSpec({
        test("rejects non-positive sync intervals") {
            runTest {
                val database = createTimbreDatabase(JvmDatabaseDriverFactory.inMemory())
                val repo =
                    DefaultServerAccountRepository(
                        database = database,
                        credentialStore = InMemorySecureCredentialStore(),
                        dispatchers = testDispatchers(),
                    )
                val syncOne =
                    SyncServerAccountUseCase(
                        serverAccountRepository = repo,
                        connectionPolicy = testConnectionPolicy(),
                        libraryRepository = stubLibraryRepository { SyncSummary(0, 0, 0).right() },
                        serverSourceSynchronizer =
                            object : ServerSourceSynchronizer {
                                override suspend fun refreshSources() = Unit
                            },
                    )
                val syncAll = SyncAllEnabledServersUseCase(repo, syncOne)

                shouldThrow<IllegalArgumentException> {
                    CoroutineRemoteSyncScheduler(
                        syncServerAccount = syncOne,
                        syncAllEnabledServers = syncAll,
                        scope = backgroundScope,
                        interval = Duration.ZERO,
                    )
                }
            }
        }

        test("runs periodic sync, disables on false, supports immediate all-sync, and serializes") {
            runTest {
                val database = createTimbreDatabase(JvmDatabaseDriverFactory.inMemory())
                var nextId = 1
                val repo =
                    DefaultServerAccountRepository(
                        database = database,
                        credentialStore = InMemorySecureCredentialStore(),
                        dispatchers = testDispatchers(),
                        idGenerator = { "acct-${nextId++}" },
                    )
                val first =
                    repo
                        .saveAccount(
                            ServerAccountDraft(
                                displayName = "Navidrome 1",
                                baseUrl = "https://one.example.com",
                                username = "alice",
                                password = "secret",
                            ),
                        )
                        .shouldBeRight()
                val second =
                    repo
                        .saveAccount(
                            ServerAccountDraft(
                                displayName = "Navidrome 2",
                                baseUrl = "https://two.example.com",
                                username = "bob",
                                password = "secret",
                            ),
                        )
                        .shouldBeRight()

                val syncedSources = mutableListOf<SourceId>()
                var inFlight = 0
                var maxConcurrent = 0
                var isThrowPending = false
                val fakeLibrary = stubLibraryRepository { sourceId ->
                    inFlight += 1
                    if (inFlight > maxConcurrent) {
                        maxConcurrent = inFlight
                    }
                    try {
                        delay(1.minutes)
                        if (isThrowPending) {
                            isThrowPending = false
                            error("Transient sync crash")
                        }
                        syncedSources += sourceId
                        SyncSummary(1, 1, 0).right()
                    } finally {
                        inFlight -= 1
                    }
                }
                val syncOne =
                    SyncServerAccountUseCase(
                        serverAccountRepository = repo,
                        connectionPolicy = testConnectionPolicy(),
                        libraryRepository = fakeLibrary,
                        serverSourceSynchronizer =
                            object : ServerSourceSynchronizer {
                                override suspend fun refreshSources() = Unit
                            },
                    )
                val syncAll = SyncAllEnabledServersUseCase(repo, syncOne)
                val scheduler =
                    CoroutineRemoteSyncScheduler(
                        syncServerAccount = syncOne,
                        syncAllEnabledServers = syncAll,
                        scope = backgroundScope,
                        interval = 10.minutes,
                    )

                // Single-account immediate sync.
                scheduler.scheduleImmediateSync(first.id)
                advanceTimeBy(1.minutes)
                runCurrent()
                syncedSources.shouldContainExactly(first.sourceId)

                // All-enabled immediate sync (accountId = null).
                scheduler.scheduleImmediateSync(accountId = null)
                advanceTimeBy(2.minutes)
                runCurrent()
                syncedSources.shouldContainExactly(first.sourceId, first.sourceId, second.sourceId)

                // Periodic sync survives a transient exception and runs on next interval.
                scheduler.configurePeriodicSync(isEnabled = true)
                scheduler.configurePeriodicSync(isEnabled = true)
                isThrowPending = true
                advanceTimeBy(12.minutes)
                runCurrent()
                // First tick threw on first account, loop stays alive for next tick.
                advanceTimeBy(12.minutes)
                runCurrent()
                val countAfterTwoTicks = syncedSources.size
                countAfterTwoTicks shouldBe 5

                // Disabling periodic sync stops subsequent ticks.
                scheduler.configurePeriodicSync(isEnabled = false)
                advanceTimeBy(30.minutes)
                runCurrent()
                syncedSources.size shouldBe countAfterTwoTicks

                // Re-enable and cancelAll stops everything.
                scheduler.configurePeriodicSync(isEnabled = true)
                scheduler.scheduleImmediateSync(first.id)
                scheduler.cancelAll()
                advanceTimeBy(30.minutes)
                runCurrent()
                syncedSources.size shouldBe countAfterTwoTicks
                maxConcurrent shouldBe 1
            }
        }
    })

private fun stubLibraryRepository(
    onSync: suspend (SourceId) -> Either<AppError, SyncSummary>,
): LibraryRepository =
    object : LibraryRepository {
        override fun observeTracks(scope: SourceScope): Flow<List<Track>> = emptyFlow()

        override fun observeAlbums(scope: SourceScope): Flow<List<Album>> = emptyFlow()

        override fun observeArtists(scope: SourceScope): Flow<List<Artist>> = emptyFlow()

        override fun observeScopableSources(): Flow<List<ScopableSource>> = emptyFlow()

        override fun observePlaylists(): Flow<List<Playlist>> = emptyFlow()

        override fun observeTracksByPlaylist(playlistId: PlaylistId): Flow<List<Track>> =
            emptyFlow()

        override fun observeTracksByAlbum(albumId: AlbumId, scope: SourceScope): Flow<List<Track>> =
            emptyFlow()

        override fun observeTracksByArtist(
            artistId: ArtistId,
            scope: SourceScope,
        ): Flow<List<Track>> = emptyFlow()

        override fun searchTracks(query: String, scope: SourceScope): Flow<List<Track>> =
            emptyFlow()

        override suspend fun createPlaylist(
            name: String,
            primaryGenre: String?,
            subgenre: String?,
            description: String?,
            artworkUri: String?,
        ): Either<AppError.Storage, PlaylistId> = PlaylistId("pl").right()

        override suspend fun syncSource(sourceId: SourceId): Either<AppError, SyncSummary> =
            onSync(sourceId)

        override suspend fun removeSourceCatalog(
            sourceId: SourceId,
        ): Either<AppError.Storage, Int> = 0.right()

        override suspend fun toggleFavorite(trackId: TrackId): Either<AppError.Storage, Unit> =
            Unit.right()

        override suspend fun findTracksByIds(
            ids: List<TrackId>,
        ): Either<AppError.Storage, List<Track>> = emptyList<Track>().right()
    }
