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
import arrow.core.left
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
import io.kotest.assertions.arrow.core.shouldBeLeft
import io.kotest.assertions.arrow.core.shouldBeRight
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.maps.shouldContainKey
import io.kotest.matchers.maps.shouldNotContainKey
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.runTest

class ServerUseCasesDomainTest :
    FunSpec({
        test("ServerAccountDraft.toString redacts non-empty password and marks empty passwords") {
            val withPassword =
                ServerAccountDraft(
                    displayName = "Home",
                    baseUrl = "https://music.example.com",
                    username = "alice",
                    password = "super-secret-value",
                )
            withPassword.toString() shouldNotContain "super-secret-value"
            withPassword.toString() shouldContain "password=<redacted>"

            val withoutPassword =
                ServerAccountDraft(
                    displayName = "Home",
                    baseUrl = "https://music.example.com",
                    username = "alice",
                    password = null,
                )
            withoutPassword.toString() shouldContain "password=<empty>"
        }

        test("SaveServerAccountUseCase refreshes sources and updates periodic sync schedule") {
            runTest {
                val repo = FakeServerAccountRepository()
                val synchronizer = RecordingSynchronizer()
                val scheduler = RecordingScheduler()
                var isAutoSyncEnabledFlag = true
                val saveUseCase =
                    SaveServerAccountUseCase(
                        serverAccountRepository = repo,
                        libraryRepository = FakeLibraryRepository(onSync = { error("unused") }),
                        serverSourceSynchronizer = synchronizer,
                        remoteSyncPreferences =
                            object : RemoteSyncPreferences {
                                override suspend fun isAutoSyncEnabled(): Boolean =
                                    isAutoSyncEnabledFlag
                            },
                        remoteSyncScheduler = scheduler,
                    )

                val saved =
                    saveUseCase(
                            ServerAccountDraft(
                                displayName = "Home Navidrome",
                                baseUrl = "https://music.example.com",
                                username = "alice",
                                password = "secret",
                            ),
                        )
                        .shouldBeRight()

                saved.displayName shouldBe "Home Navidrome"
                synchronizer.refreshCount shouldBe 1
                scheduler.periodicConfigs.shouldContainExactly(true)

                isAutoSyncEnabledFlag = false
                saveUseCase(
                        ServerAccountDraft(
                            id = saved.id,
                            displayName = "Home Navidrome",
                            baseUrl = "https://music.example.com",
                            username = "alice",
                            password = null,
                        ),
                    )
                    .shouldBeRight()
                synchronizer.refreshCount shouldBe 2
                scheduler.periodicConfigs.shouldContainExactly(true, false)
            }
        }

        test("SyncServerAccountUseCase refreshes sources before sync and records status") {
            runTest {
                val repo = FakeServerAccountRepository()
                val account =
                    repo
                        .saveAccount(
                            ServerAccountDraft(
                                displayName = "Navidrome",
                                baseUrl = "https://music.example.com",
                                username = "alice",
                                password = "secret",
                            ),
                        )
                        .shouldBeRight()
                val events = mutableListOf<String>()
                val synchronizer =
                    object : ServerSourceSynchronizer {
                        override suspend fun refreshSources() {
                            events += "refresh"
                        }
                    }
                val library =
                    FakeLibraryRepository(
                        onSync = { sourceId ->
                            events += "sync:${sourceId.value}"
                            SyncSummary(scannedCount = 12, addedCount = 12, removedCount = 0)
                                .right()
                        },
                    )
                val syncUseCase =
                    SyncServerAccountUseCase(
                        serverAccountRepository = repo,
                        connectionPolicy = FakeServerConnectionPolicy(),
                        libraryRepository = library,
                        serverSourceSynchronizer = synchronizer,
                        clockEpochMs = { 9_000L },
                    )

                syncUseCase(account.id).shouldBeRight() shouldBe
                    SyncSummary(scannedCount = 12, addedCount = 12, removedCount = 0)
                events.shouldContainExactly("refresh", "sync:${account.sourceId.value}")

                val updated = repo.getAccount(account.id).shouldBeRight().shouldNotBeNull()
                updated.trackCount shouldBe 12
                updated.lastSyncedAtEpochMs shouldBe 9_000L
                updated.lastSyncError shouldBe null
            }
        }

        test("SyncServerAccountUseCase rejects disabled account and records failure on error") {
            runTest {
                val repo = FakeServerAccountRepository()
                val enabled =
                    repo
                        .saveAccount(
                            ServerAccountDraft(
                                displayName = "Enabled",
                                baseUrl = "https://a.example.com",
                                username = "alice",
                                password = "secret",
                                isEnabled = true,
                            ),
                        )
                        .shouldBeRight()
                val disabled =
                    repo
                        .saveAccount(
                            ServerAccountDraft(
                                displayName = "Disabled",
                                baseUrl = "https://b.example.com",
                                username = "bob",
                                password = "secret",
                                isEnabled = false,
                            ),
                        )
                        .shouldBeRight()
                val library =
                    FakeLibraryRepository(
                        onSync = { sourceId ->
                            AppError.Source.ProviderFailure(
                                    sourceId = sourceId.value,
                                    message = "Connection timed out",
                                )
                                .left()
                        },
                    )
                val syncUseCase =
                    SyncServerAccountUseCase(
                        serverAccountRepository = repo,
                        connectionPolicy = FakeServerConnectionPolicy(),
                        libraryRepository = library,
                        serverSourceSynchronizer = RecordingSynchronizer(),
                        clockEpochMs = { 10_000L },
                    )

                syncUseCase(disabled.id)
                    .shouldBeLeft()
                    .shouldBeInstanceOf<AppError.Source.NotFound>()

                syncUseCase(enabled.id)
                    .shouldBeLeft()
                    .shouldBeInstanceOf<AppError.Source.ProviderFailure>()
                repo.getAccount(enabled.id).shouldBeRight()?.lastSyncError shouldBe
                    "Connection timed out"
            }
        }

        test("SyncServerAccountUseCase records a blocked connection without syncing") {
            runTest {
                val repo = FakeServerAccountRepository()
                val account =
                    repo
                        .saveAccount(
                            ServerAccountDraft(
                                displayName = "Plain",
                                baseUrl = "http://music.example.com",
                                username = "alice",
                                password = "secret",
                            ),
                        )
                        .shouldBeRight()
                val synchronizer = RecordingSynchronizer()
                val syncedSources = mutableListOf<SourceId>()
                val blocked =
                    AppError.Source.ConnectionBlocked(
                        sourceId = account.id.value,
                        message = "Plain HTTP is not allowed",
                    )
                val syncUseCase =
                    SyncServerAccountUseCase(
                        serverAccountRepository = repo,
                        libraryRepository =
                            FakeLibraryRepository(
                                onSync = { sourceId ->
                                    syncedSources += sourceId
                                    SyncSummary(0, 0, 0).right()
                                },
                            ),
                        serverSourceSynchronizer = synchronizer,
                        connectionPolicy = FakeServerConnectionPolicy(blocked.left()),
                    )

                syncUseCase(account.id).shouldBeLeft() shouldBe blocked

                syncedSources.shouldBeEmpty()
                synchronizer.refreshCount shouldBe 0
                repo.getAccount(account.id).shouldBeRight()?.lastSyncError shouldBe blocked.message
            }
        }

        test("SyncAllEnabledServersUseCase syncs only enabled accounts sequentially") {
            runTest {
                val repo = FakeServerAccountRepository()
                val first =
                    repo
                        .saveAccount(
                            ServerAccountDraft(
                                displayName = "One",
                                baseUrl = "https://one.example.com",
                                username = "u1",
                                password = "p1",
                                isEnabled = true,
                            ),
                        )
                        .shouldBeRight()
                val disabled =
                    repo
                        .saveAccount(
                            ServerAccountDraft(
                                displayName = "Two",
                                baseUrl = "https://two.example.com",
                                username = "u2",
                                password = "p2",
                                isEnabled = false,
                            ),
                        )
                        .shouldBeRight()
                val third =
                    repo
                        .saveAccount(
                            ServerAccountDraft(
                                displayName = "Three",
                                baseUrl = "https://three.example.com",
                                username = "u3",
                                password = "p3",
                                isEnabled = true,
                            ),
                        )
                        .shouldBeRight()
                val syncOrder = mutableListOf<SourceId>()
                val library =
                    FakeLibraryRepository(
                        onSync = { sourceId ->
                            syncOrder += sourceId
                            SyncSummary(scannedCount = 3, addedCount = 3, removedCount = 0).right()
                        },
                    )
                val syncOne =
                    SyncServerAccountUseCase(
                        serverAccountRepository = repo,
                        connectionPolicy = FakeServerConnectionPolicy(),
                        libraryRepository = library,
                        serverSourceSynchronizer = RecordingSynchronizer(),
                        clockEpochMs = { 5_000L },
                    )
                val syncAll = SyncAllEnabledServersUseCase(repo, syncOne)

                val results = syncAll()
                results.shouldContainKey(first.id)
                results.shouldNotContainKey(disabled.id)
                results.shouldContainKey(third.id)
                syncOrder.shouldContainExactly(first.sourceId, third.sourceId)
            }
        }

        test("RemoveServerAccountUseCase prunes catalog and cancels sync only when none remain") {
            runTest {
                val repo = FakeServerAccountRepository()
                val first =
                    repo
                        .saveAccount(
                            ServerAccountDraft(
                                displayName = "One",
                                baseUrl = "https://one.example.com",
                                username = "u1",
                                password = "p1",
                            ),
                        )
                        .shouldBeRight()
                val second =
                    repo
                        .saveAccount(
                            ServerAccountDraft(
                                displayName = "Two",
                                baseUrl = "https://two.example.com",
                                username = "u2",
                                password = "p2",
                            ),
                        )
                        .shouldBeRight()
                val removedSources = mutableListOf<SourceId>()
                val library =
                    FakeLibraryRepository(
                        onRemoveCatalog = { sourceId ->
                            removedSources += sourceId
                            4.right()
                        },
                    )
                val synchronizer = RecordingSynchronizer()
                val scheduler = RecordingScheduler()
                val removeUseCase =
                    RemoveServerAccountUseCase(
                        serverAccountRepository = repo,
                        libraryRepository = library,
                        serverSourceSynchronizer = synchronizer,
                        remoteSyncScheduler = scheduler,
                    )

                removeUseCase(first.id).shouldBeRight()
                removedSources.shouldContainExactly(first.sourceId)
                scheduler.cancelAllCount shouldBe 0

                removeUseCase(second.id).shouldBeRight()
                removedSources.shouldContainExactly(first.sourceId, second.sourceId)
                scheduler.cancelAllCount shouldBe 1
                synchronizer.refreshCount shouldBe 2
            }
        }

        test("ToggleServerAccountUseCase keeps the catalog and resyncs when switched back on") {
            runTest {
                val repo = FakeServerAccountRepository()
                val account =
                    repo
                        .saveAccount(
                            ServerAccountDraft(
                                displayName = "One",
                                baseUrl = "https://one.example.com",
                                username = "u1",
                                password = "p1",
                            ),
                        )
                        .shouldBeRight()
                val synchronizer = RecordingSynchronizer()
                val scheduler = RecordingScheduler()
                val toggleUseCase =
                    ToggleServerAccountUseCase(
                        serverAccountRepository = repo,
                        serverSourceSynchronizer = synchronizer,
                        remoteSyncPreferences =
                            object : RemoteSyncPreferences {
                                override suspend fun isAutoSyncEnabled(): Boolean = true
                            },
                        remoteSyncScheduler = scheduler,
                    )

                toggleUseCase(account.id, isEnabled = false).shouldBeRight()
                scheduler.periodicConfigs.shouldContainExactly(false)
                scheduler.immediateRequests.shouldBeEmpty()
                repo.getAccount(account.id).shouldBeRight()?.isEnabled shouldBe false

                toggleUseCase(account.id, isEnabled = true).shouldBeRight()
                scheduler.periodicConfigs.shouldContainExactly(false, true)
                scheduler.immediateRequests.shouldContainExactly(account.id)
                repo.getAccount(account.id).shouldBeRight()?.isEnabled shouldBe true
                synchronizer.refreshCount shouldBe 2
            }
        }
    })

private class RecordingSynchronizer : ServerSourceSynchronizer {
    var refreshCount: Int = 0
        private set

    override suspend fun refreshSources() {
        refreshCount += 1
    }
}

private class RecordingScheduler : RemoteSyncScheduler {
    val periodicConfigs = mutableListOf<Boolean>()
    val immediateRequests = mutableListOf<ServerAccountId?>()
    var cancelAllCount: Int = 0
        private set

    override fun configurePeriodicSync(isEnabled: Boolean) {
        periodicConfigs += isEnabled
    }

    override fun scheduleImmediateSync(accountId: ServerAccountId?) {
        immediateRequests += accountId
    }

    override fun cancelAll() {
        cancelAllCount += 1
    }
}

private class FakeServerAccountRepository : ServerAccountRepository {
    private val accountsFlow = MutableStateFlow<List<ServerAccount>>(emptyList())
    private val passwords = LinkedHashMap<CredentialId, String>()
    private var nextId = 1

    override fun observeAccounts(): Flow<List<ServerAccount>> = accountsFlow

    override suspend fun listAccounts(): Either<AppError.Storage, List<ServerAccount>> =
        accountsFlow.value.right()

    override suspend fun getAccount(id: ServerAccountId): Either<AppError.Storage, ServerAccount?> =
        accountsFlow.value.firstOrNull { account -> account.id == id }.right()

    override suspend fun saveAccount(draft: ServerAccountDraft): Either<AppError, ServerAccount> {
        val existing = draft.id?.let { id -> accountsFlow.value.firstOrNull { it.id == id } }
        val saved =
            if (existing != null) {
                existing.copy(
                    displayName = draft.displayName,
                    baseUrl = draft.baseUrl,
                    username = draft.username,
                    isEnabled = draft.isEnabled,
                    isLegacyAuthEnabled = draft.isLegacyAuthEnabled,
                )
            } else {
                val id = ServerAccountId("srv-${nextId++}")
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
            }
        if (!draft.password.isNullOrBlank()) {
            passwords[saved.credentialId] = draft.password
        }
        accountsFlow.value = accountsFlow.value.filterNot { it.id == saved.id } + saved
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
                    account.copy(
                        trackCount = trackCount,
                        lastSyncedAtEpochMs = syncedAtEpochMs,
                        lastSyncError = null,
                    )
                } else {
                    account
                }
            }
        return Unit.right()
    }

    override suspend fun recordSyncFailure(
        id: ServerAccountId,
        errorMessage: String,
    ): Either<AppError.Storage, Unit> {
        accountsFlow.value =
            accountsFlow.value.map { account ->
                if (account.id == id) account.copy(lastSyncError = errorMessage) else account
            }
        return Unit.right()
    }

    override suspend fun deleteAccount(id: ServerAccountId): Either<AppError.Storage, Unit> {
        val removed = accountsFlow.value.firstOrNull { it.id == id }
        if (removed != null) {
            passwords.remove(removed.credentialId)
        }
        accountsFlow.value = accountsFlow.value.filterNot { it.id == id }
        return Unit.right()
    }

    override suspend fun readPassword(
        credentialId: CredentialId,
    ): Either<AppError.Storage, String?> = passwords[credentialId].right()
}

private class FakeLibraryRepository(
    private val onSync: suspend (SourceId) -> Either<AppError, SyncSummary> = {
        SyncSummary(0, 0, 0).right()
    },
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
