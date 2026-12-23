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

package dev.lscythe.app.timbre.domain.server

import arrow.core.Either
import arrow.core.right
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.model.Album
import dev.lscythe.app.timbre.core.model.AlbumId
import dev.lscythe.app.timbre.core.model.Artist
import dev.lscythe.app.timbre.core.model.ArtistId
import dev.lscythe.app.timbre.core.model.CredentialId
import dev.lscythe.app.timbre.core.model.Playlist
import dev.lscythe.app.timbre.core.model.PlaylistId
import dev.lscythe.app.timbre.core.model.ServerAccountId
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.domain.library.LibraryRepository
import dev.lscythe.app.timbre.domain.library.ScopableSource
import dev.lscythe.app.timbre.domain.library.SourceScope
import dev.lscythe.app.timbre.domain.library.SyncSummary
import io.kotest.assertions.arrow.core.shouldBeRight
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class ServerSyncCoordinatorTest :
    FunSpec({
        test("serializes same-account syncs without corrupting concurrent slots") {
            runTest {
                val coordinator = ServerSyncCoordinator()
                val accountId = ServerAccountId("srv-1")
                val firstEntered = CompletableDeferred<Unit>()
                val releaseFirst = CompletableDeferred<Unit>()
                var active = 0
                var maxActive = 0
                val log = mutableListOf<String>()

                val job1 = async {
                    coordinator.withSync(accountId, onPreempted = { -1 }) {
                        active += 1
                        maxActive = maxOf(maxActive, active)
                        log += "start-1"
                        firstEntered.complete(Unit)
                        releaseFirst.await()
                        log += "end-1"
                        active -= 1
                        1
                    }
                }
                firstEntered.await()
                val job2 = async {
                    coordinator.withSync(accountId, onPreempted = { -1 }) {
                        active += 1
                        maxActive = maxOf(maxActive, active)
                        log += "start-2"
                        log += "end-2"
                        active -= 1
                        2
                    }
                }
                val job3 = async {
                    coordinator.withSync(accountId, onPreempted = { -1 }) {
                        active += 1
                        maxActive = maxOf(maxActive, active)
                        log += "start-3"
                        log += "end-3"
                        active -= 1
                        3
                    }
                }
                advanceUntilIdle()
                maxActive shouldBe 1
                log.shouldContainExactly("start-1")

                releaseFirst.complete(Unit)
                job1.await() shouldBe 1
                job2.await() shouldBe 2
                job3.await() shouldBe 3
                maxActive shouldBe 1
                log.shouldContainExactly("start-1", "end-1", "start-2", "end-2", "start-3", "end-3")
            }
        }

        test("exposes the accounts whose sync is running or waiting until they finish") {
            runTest {
                val coordinator = ServerSyncCoordinator()
                val accountId = ServerAccountId("srv-1")
                val otherId = ServerAccountId("srv-2")
                val firstEntered = CompletableDeferred<Unit>()
                val releaseFirst = CompletableDeferred<Unit>()

                coordinator.syncingAccountIds.value shouldBe emptySet()

                val first = async {
                    coordinator.withSync(accountId, onPreempted = { -1 }) {
                        firstEntered.complete(Unit)
                        releaseFirst.await()
                        1
                    }
                }
                firstEntered.await()
                coordinator.syncingAccountIds.value shouldBe setOf(accountId)

                val queued = async { coordinator.withSync(accountId, onPreempted = { -1 }) { 2 } }
                advanceUntilIdle()
                coordinator.withSync(otherId, onPreempted = { -1 }) { 3 } shouldBe 3
                coordinator.syncingAccountIds.value shouldBe setOf(accountId)

                releaseFirst.complete(Unit)
                first.await() shouldBe 1
                queued.await() shouldBe 2
                coordinator.syncingAccountIds.value shouldBe emptySet()
            }
        }

        test("clears the syncing account when its sync is preempted by a removal") {
            runTest {
                val coordinator = ServerSyncCoordinator()
                val accountId = ServerAccountId("srv-1")
                val entered = CompletableDeferred<Unit>()

                val sync = async {
                    coordinator.withSync(accountId, onPreempted = { -1 }) {
                        entered.complete(Unit)
                        CompletableDeferred<Unit>().await()
                        1
                    }
                }
                entered.await()
                coordinator.syncingAccountIds.value shouldBe setOf(accountId)

                coordinator.cancelSyncAndRun(accountId) {}

                sync.await() shouldBe -1
                coordinator.syncingAccountIds.value shouldBe emptySet()
            }
        }

        test("RemoveServerAccountUseCase cancels in-flight sync and wipes catalog afterward") {
            runTest {
                val repo = InMemoryDomainAccountRepo()
                val account =
                    repo
                        .saveAccount(
                            ServerAccountDraft(
                                displayName = "Remote",
                                baseUrl = "https://music.example.com",
                                username = "alice",
                                password = "secret",
                            ),
                        )
                        .shouldBeRight()
                val syncCoordinator = ServerSyncCoordinator()
                val events = mutableListOf<String>()
                val scanStarted = CompletableDeferred<Unit>()
                val releaseScan = CompletableDeferred<Unit>()
                val library =
                    StubLibraryRepository(
                        onSync = { sourceId ->
                            events += "sync-start:${sourceId.value}"
                            scanStarted.complete(Unit)
                            var isFinished = false
                            try {
                                releaseScan.await()
                                events += "sync-finish:${sourceId.value}"
                                isFinished = true
                                SyncSummary(10, 10, 0).right()
                            } finally {
                                if (!isFinished) {
                                    events += "sync-cancelled:${sourceId.value}"
                                }
                            }
                        },
                        onRemoveCatalog = { sourceId ->
                            events += "remove-catalog:${sourceId.value}"
                            0.right()
                        },
                    )
                val synchronizer =
                    object : ServerSourceSynchronizer {
                        override suspend fun refreshSources() = Unit
                    }
                val scheduler =
                    object : RemoteSyncScheduler {
                        override fun configurePeriodicSync(isEnabled: Boolean) = Unit

                        override fun scheduleImmediateSync(accountId: ServerAccountId?) = Unit

                        override fun cancelAll() = Unit
                    }
                val syncUseCase =
                    SyncServerAccountUseCase(
                        serverAccountRepository = repo,
                        connectionPolicy = FakeServerConnectionPolicy(),
                        libraryRepository = library,
                        serverSourceSynchronizer = synchronizer,
                        syncCoordinator = syncCoordinator,
                    )
                val removeUseCase =
                    RemoveServerAccountUseCase(
                        serverAccountRepository = repo,
                        libraryRepository = library,
                        serverSourceSynchronizer = synchronizer,
                        remoteSyncScheduler = scheduler,
                        syncCoordinator = syncCoordinator,
                    )

                val syncJob = async { syncUseCase(account.id) }
                scanStarted.await()

                val removeJob = async { removeUseCase(account.id) }
                advanceUntilIdle()
                releaseScan.complete(Unit)

                removeJob.await().shouldBeRight()
                val syncResult = syncJob.await()
                syncResult.isLeft() shouldBe true
                repo.getAccount(account.id).shouldBeRight() shouldBe null
                events.shouldContainExactly(
                    "sync-start:${account.sourceId.value}",
                    "sync-cancelled:${account.sourceId.value}",
                    "remove-catalog:${account.sourceId.value}",
                )
            }
        }

        test("SyncServerAccountUseCase skips recording stats if account is disabled during sync") {
            runTest {
                val repo = InMemoryDomainAccountRepo()
                val account =
                    repo
                        .saveAccount(
                            ServerAccountDraft(
                                displayName = "Remote",
                                baseUrl = "https://music.example.com",
                                username = "alice",
                                password = "secret",
                            ),
                        )
                        .shouldBeRight()
                val library =
                    StubLibraryRepository(
                        onSync = {
                            repo.setEnabled(account.id, isEnabled = false)
                            SyncSummary(scannedCount = 7, addedCount = 7, removedCount = 0).right()
                        },
                    )
                val syncUseCase =
                    SyncServerAccountUseCase(
                        serverAccountRepository = repo,
                        connectionPolicy = FakeServerConnectionPolicy(),
                        libraryRepository = library,
                        serverSourceSynchronizer =
                            object : ServerSourceSynchronizer {
                                override suspend fun refreshSources() = Unit
                            },
                        clockEpochMs = { 9_000L },
                    )

                syncUseCase(account.id).shouldBeRight()
                val latest = repo.getAccount(account.id).shouldBeRight().shouldNotBeNull()
                latest.isEnabled shouldBe false
                latest.trackCount shouldBe 0
                latest.lastSyncedAtEpochMs shouldBe null
            }
        }

        test(
            "SyncAllEnabledServersUseCase continues to next server when first is removed mid-sync",
        ) {
            runTest {
                val repo = InMemoryDomainAccountRepo()
                val server1 =
                    repo
                        .saveAccount(
                            ServerAccountDraft(
                                displayName = "Server 1",
                                baseUrl = "https://one.example.com",
                                username = "alice",
                                password = "secret",
                            ),
                        )
                        .shouldBeRight()
                val server2 =
                    repo
                        .saveAccount(
                            ServerAccountDraft(
                                displayName = "Server 2",
                                baseUrl = "https://two.example.com",
                                username = "bob",
                                password = "secret",
                            ),
                        )
                        .shouldBeRight()
                val syncCoordinator = ServerSyncCoordinator()
                val server1Started = CompletableDeferred<Unit>()
                val server1Release = CompletableDeferred<Unit>()
                val library =
                    StubLibraryRepository(
                        onSync = { sourceId ->
                            if (sourceId == server1.sourceId) {
                                server1Started.complete(Unit)
                                server1Release.await()
                                SyncSummary(5, 5, 0).right()
                            } else {
                                SyncSummary(12, 12, 0).right()
                            }
                        },
                    )
                val synchronizer =
                    object : ServerSourceSynchronizer {
                        override suspend fun refreshSources() = Unit
                    }
                val scheduler =
                    object : RemoteSyncScheduler {
                        override fun configurePeriodicSync(isEnabled: Boolean) = Unit

                        override fun scheduleImmediateSync(accountId: ServerAccountId?) = Unit

                        override fun cancelAll() = Unit
                    }
                val syncUseCase =
                    SyncServerAccountUseCase(
                        serverAccountRepository = repo,
                        connectionPolicy = FakeServerConnectionPolicy(),
                        libraryRepository = library,
                        serverSourceSynchronizer = synchronizer,
                        syncCoordinator = syncCoordinator,
                    )
                val syncAllUseCase =
                    SyncAllEnabledServersUseCase(
                        serverAccountRepository = repo,
                        syncServerAccount = syncUseCase,
                    )
                val removeUseCase =
                    RemoveServerAccountUseCase(
                        serverAccountRepository = repo,
                        libraryRepository = library,
                        serverSourceSynchronizer = synchronizer,
                        remoteSyncScheduler = scheduler,
                        syncCoordinator = syncCoordinator,
                    )

                val batchJob = async { syncAllUseCase() }
                server1Started.await()

                val removeJob = async { removeUseCase(server1.id) }
                advanceUntilIdle()
                server1Release.complete(Unit)

                removeJob.await().shouldBeRight()
                val results = batchJob.await()
                results[server1.id]?.isLeft() shouldBe true
                results[server2.id]?.shouldBeRight()?.scannedCount shouldBe 12
            }
        }

        test("SaveServerAccountUseCase cancels in-flight sync when editing an existing server") {
            runTest {
                val repo = InMemoryDomainAccountRepo()
                val account =
                    repo
                        .saveAccount(
                            ServerAccountDraft(
                                displayName = "Old Name",
                                baseUrl = "https://old.example.com",
                                username = "alice",
                                password = "secret",
                            ),
                        )
                        .shouldBeRight()
                val syncCoordinator = ServerSyncCoordinator()
                val scanStarted = CompletableDeferred<Unit>()
                val releaseScan = CompletableDeferred<Unit>()
                var isScanCancelled = false
                val library =
                    StubLibraryRepository(
                        onSync = {
                            scanStarted.complete(Unit)
                            var isScanFinished = false
                            try {
                                releaseScan.await()
                                isScanFinished = true
                                SyncSummary(3, 3, 0).right()
                            } finally {
                                isScanCancelled = !isScanFinished
                            }
                        },
                    )
                val synchronizer =
                    object : ServerSourceSynchronizer {
                        override suspend fun refreshSources() = Unit
                    }
                val scheduler =
                    object : RemoteSyncScheduler {
                        override fun configurePeriodicSync(isEnabled: Boolean) = Unit

                        override fun scheduleImmediateSync(accountId: ServerAccountId?) = Unit

                        override fun cancelAll() = Unit
                    }
                val preferences =
                    object : RemoteSyncPreferences {
                        override suspend fun isAutoSyncEnabled(): Boolean = true
                    }
                val syncUseCase =
                    SyncServerAccountUseCase(
                        serverAccountRepository = repo,
                        connectionPolicy = FakeServerConnectionPolicy(),
                        libraryRepository = library,
                        serverSourceSynchronizer = synchronizer,
                        syncCoordinator = syncCoordinator,
                    )
                val saveUseCase =
                    SaveServerAccountUseCase(
                        serverAccountRepository = repo,
                        libraryRepository = library,
                        serverSourceSynchronizer = synchronizer,
                        remoteSyncPreferences = preferences,
                        remoteSyncScheduler = scheduler,
                        syncCoordinator = syncCoordinator,
                    )

                val syncJob = async { syncUseCase(account.id) }
                scanStarted.await()

                val editJob = async {
                    saveUseCase(
                        ServerAccountDraft(
                            id = account.id,
                            displayName = "New Name",
                            baseUrl = "https://new.example.com",
                            username = "alice",
                            password = null,
                        ),
                    )
                }
                advanceUntilIdle()
                releaseScan.complete(Unit)

                editJob.await().shouldBeRight().displayName shouldBe "New Name"
                syncJob.await().isLeft() shouldBe true
                isScanCancelled shouldBe true
            }
        }

        test("withSync still propagates external caller CancellationException") {
            runTest {
                val coordinator = ServerSyncCoordinator()
                val accountId = ServerAccountId("srv-ext")
                val entered = CompletableDeferred<Unit>()
                val neverComplete = CompletableDeferred<Unit>()
                var isCompletedNormally = false

                val job = launch {
                    coordinator.withSync(accountId, onPreempted = { "preempted" }) {
                        entered.complete(Unit)
                        neverComplete.await()
                        "done"
                    }
                    isCompletedNormally = true
                }
                entered.await()
                job.cancel()
                job.join()

                isCompletedNormally shouldBe false
                job.isCancelled shouldBe true
            }
        }
    })

private class InMemoryDomainAccountRepo : ServerAccountRepository {
    private val accountsFlow = MutableStateFlow<List<ServerAccount>>(emptyList())
    private var nextId = 1

    override fun observeAccounts(): Flow<List<ServerAccount>> = accountsFlow

    override suspend fun listAccounts(): Either<AppError.Storage, List<ServerAccount>> =
        accountsFlow.value.right()

    override suspend fun getAccount(id: ServerAccountId): Either<AppError.Storage, ServerAccount?> =
        accountsFlow.value.firstOrNull { account -> account.id == id }.right()

    override suspend fun saveAccount(draft: ServerAccountDraft): Either<AppError, ServerAccount> {
        val existingId = draft.id
        if (existingId != null) {
            val updated =
                accountsFlow.value
                    .first { it.id == existingId }
                    .copy(
                        displayName = draft.displayName,
                        baseUrl = draft.baseUrl,
                        username = draft.username,
                        isEnabled = draft.isEnabled,
                        isLegacyAuthEnabled = draft.isLegacyAuthEnabled,
                    )
            accountsFlow.value =
                accountsFlow.value.map { account ->
                    if (account.id == existingId) updated else account
                }
            return updated.right()
        }
        val id = ServerAccountId("srv-${nextId++}")
        val saved =
            ServerAccount(
                id = id,
                sourceId = SourceId("builtin.opensubsonic.${id.value}"),
                serverType = draft.serverType,
                displayName = draft.displayName,
                baseUrl = draft.baseUrl,
                username = draft.username,
                credentialId = CredentialId("server:${id.value}"),
                isEnabled = draft.isEnabled,
                isLegacyAuthEnabled = draft.isLegacyAuthEnabled,
                createdAtEpochMs = 1_000L,
                lastSyncedAtEpochMs = null,
                lastSyncError = null,
                trackCount = 0,
            )
        accountsFlow.value = accountsFlow.value + saved
        return saved.right()
    }

    override suspend fun setEnabled(
        id: ServerAccountId,
        isEnabled: Boolean,
    ): Either<AppError.Storage, Unit> {
        accountsFlow.value =
            accountsFlow.value.map { account ->
                if (account.id == id) account.copy(isEnabled = isEnabled) else account
            }
        return Unit.right()
    }

    override suspend fun recordSyncSuccess(
        id: ServerAccountId,
        trackCount: Int,
        syncedAtEpochMs: Long,
    ): Either<AppError.Storage, Unit> {
        accountsFlow.value =
            accountsFlow.value.map { account ->
                if (account.id == id) {
                    account.copy(trackCount = trackCount, lastSyncedAtEpochMs = syncedAtEpochMs)
                } else {
                    account
                }
            }
        return Unit.right()
    }

    override suspend fun recordSyncFailure(
        id: ServerAccountId,
        errorMessage: String,
    ): Either<AppError.Storage, Unit> = Unit.right()

    override suspend fun deleteAccount(id: ServerAccountId): Either<AppError.Storage, Unit> {
        accountsFlow.value = accountsFlow.value.filterNot { it.id == id }
        return Unit.right()
    }

    override suspend fun readPassword(
        credentialId: CredentialId,
    ): Either<AppError.Storage, String?> = "secret".right()
}

private class StubLibraryRepository(
    private val onSync: suspend (SourceId) -> Either<AppError, SyncSummary>,
    private val onRemoveCatalog: suspend (SourceId) -> Either<AppError.Storage, Int> = {
        0.right()
    },
) : LibraryRepository {
    override fun observeTracks(scope: SourceScope): Flow<List<Track>> = emptyFlow()

    override fun observeAlbums(scope: SourceScope): Flow<List<Album>> = emptyFlow()

    override fun observeArtists(scope: SourceScope): Flow<List<Artist>> = emptyFlow()

    override fun observeScopableSources(): Flow<List<ScopableSource>> = emptyFlow()

    override fun observePlaylists(): Flow<List<Playlist>> = emptyFlow()

    override fun observeTracksByPlaylist(playlistId: PlaylistId): Flow<List<Track>> = emptyFlow()

    override fun observeTracksByAlbum(albumId: AlbumId, scope: SourceScope): Flow<List<Track>> =
        emptyFlow()

    override fun observeTracksByArtist(artistId: ArtistId, scope: SourceScope): Flow<List<Track>> =
        emptyFlow()

    override fun searchTracks(query: String, scope: SourceScope): Flow<List<Track>> = emptyFlow()

    override suspend fun createPlaylist(
        name: String,
        primaryGenre: String?,
        subgenre: String?,
        description: String?,
        artworkUri: String?,
    ): Either<AppError.Storage, PlaylistId> = PlaylistId("pl-1").right()

    override suspend fun syncSource(sourceId: SourceId): Either<AppError, SyncSummary> =
        onSync(sourceId)

    override suspend fun removeSourceCatalog(sourceId: SourceId): Either<AppError.Storage, Int> =
        onRemoveCatalog(sourceId)

    override suspend fun toggleFavorite(trackId: TrackId): Either<AppError.Storage, Unit> =
        Unit.right()

    override suspend fun findTracksByIds(
        ids: List<TrackId>,
    ): Either<AppError.Storage, List<Track>> = emptyList<Track>().right()
}
