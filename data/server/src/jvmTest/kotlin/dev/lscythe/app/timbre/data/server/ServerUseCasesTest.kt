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

import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.database.JvmDatabaseDriverFactory
import dev.lscythe.app.timbre.core.database.createTimbreDatabase
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.network.createTimbreHttpClient
import dev.lscythe.app.timbre.core.source.NoOpExternalExtensionLoader
import dev.lscythe.app.timbre.core.source.SourceRegistry
import dev.lscythe.app.timbre.data.library.DefaultLibraryRepository
import dev.lscythe.app.timbre.domain.library.SyncSummary
import dev.lscythe.app.timbre.domain.server.RemoveServerAccountUseCase
import dev.lscythe.app.timbre.domain.server.SaveServerAccountUseCase
import dev.lscythe.app.timbre.domain.server.ServerAccount
import dev.lscythe.app.timbre.domain.server.ServerAccountDraft
import dev.lscythe.app.timbre.domain.server.ServerSyncCoordinator
import dev.lscythe.app.timbre.domain.server.SyncAllEnabledServersUseCase
import dev.lscythe.app.timbre.domain.server.SyncServerAccountUseCase
import dev.lscythe.app.timbre.domain.server.ToggleServerAccountUseCase
import dev.lscythe.app.timbre.extension.api.SourceTrack
import dev.lscythe.app.timbre.source.opensubsonic.OpenSubsonicEndpoints
import io.kotest.assertions.arrow.core.shouldBeLeft
import io.kotest.assertions.arrow.core.shouldBeRight
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class ServerUseCasesTest :
    FunSpec({
        test("saves, syncs immediately without racing, records failure, and removes safely") {
            runTest {
                var isRemoteFailing = false
                withServerUseCaseHarness(
                    testScope = this,
                    accountId = "nav-1",
                    mockHandler = { request ->
                        if (isRemoteFailing) {
                            respond(
                                content = "Internal Server Error",
                                status = HttpStatusCode.InternalServerError,
                            )
                        } else {
                            standardSubsonicResponse(request)
                        }
                    },
                ) {
                    libraryRepo.syncSource(SourceId("builtin.local")).shouldBeRight()

                    val account = saveDefaultAccount()
                    val summary = syncUseCase(account.id).shouldBeRight()
                    summary shouldBe SyncSummary(scannedCount = 2, addedCount = 2, removedCount = 0)

                    val syncedAccount =
                        serverRepo.getAccount(account.id).shouldBeRight().shouldNotBeNull()
                    syncedAccount.trackCount shouldBe 2
                    syncedAccount.lastSyncedAtEpochMs shouldBe 5_000L
                    syncedAccount.lastSyncError shouldBe null

                    trackTitles()
                        .shouldContainExactlyInAnyOrder(
                            "Local Anthem",
                            "One More Time",
                            "Aerodynamic",
                        )

                    isRemoteFailing = true
                    val failedResults = syncAllUseCase()
                    failedResults
                        .getValue(account.id)
                        .shouldBeLeft()
                        .shouldBeInstanceOf<AppError.Source.ProviderFailure>()

                    val failedAccount =
                        serverRepo.getAccount(account.id).shouldBeRight().shouldNotBeNull()
                    failedAccount.lastSyncError shouldBe
                        "OpenSubsonic server returned HTTP 500: Internal Server Error"
                    failedAccount.trackCount shouldBe 2
                    failedAccount.lastSyncedAtEpochMs shouldBe 5_000L

                    toggleUseCase(account.id, isEnabled = false).shouldBeRight()
                    trackTitles().shouldContainExactly("Local Anthem")

                    isRemoteFailing = false
                    toggleUseCase(account.id, isEnabled = true).shouldBeRight()
                    syncUseCase(account.id).shouldBeRight()
                    trackTitles()
                        .shouldContainExactlyInAnyOrder(
                            "Local Anthem",
                            "One More Time",
                            "Aerodynamic",
                        )

                    removeUseCase(account.id).shouldBeRight()
                    trackTitles().shouldContainExactly("Local Anthem")
                    serverRepo.getAccount(account.id).shouldBeRight() shouldBe null
                    serverRepo.readPassword(account.credentialId).shouldBeRight() shouldBe null
                    scheduler.cancelAllCount shouldBe 1
                }
            }
        }

        test("hides a disabled server's catalog and restores it with likes intact on enable") {
            runTest {
                withServerUseCaseHarness(
                    testScope = this,
                    accountId = "nav-hide",
                    mockHandler = { request -> standardSubsonicResponse(request) },
                ) {
                    libraryRepo.syncSource(SourceId("builtin.local")).shouldBeRight()
                    val account = saveDefaultAccount()
                    syncUseCase(account.id).shouldBeRight()
                    val liked =
                        libraryRepo.observeTracks().first().single { it.title == "Aerodynamic" }
                    libraryRepo.toggleFavorite(liked.id).shouldBeRight()

                    toggleUseCase(account.id, isEnabled = false).shouldBeRight()

                    trackTitles().shouldContainExactly("Local Anthem")
                    albumTitles().shouldContainExactly("Local Album")

                    toggleUseCase(account.id, isEnabled = true).shouldBeRight()

                    libraryRepo
                        .observeTracks()
                        .first()
                        .filter { it.isFavorite }
                        .map { it.title }
                        .shouldContainExactly("Aerodynamic")
                    albumTitles().shouldContainExactlyInAnyOrder("Local Album", "Discovery")
                    scheduler.immediateRequests.shouldContainExactly(account.id, account.id)
                }
            }
        }

        test("schedules one immediate sync when an enabled account is saved") {
            runTest {
                withServerUseCaseHarness(
                    testScope = this,
                    accountId = "nav-schedule",
                    mockHandler = { request -> standardSubsonicResponse(request) },
                ) {
                    val account = saveDefaultAccount()

                    scheduler.immediateRequests.shouldContainExactly(account.id)
                }
            }
        }

        test("does not schedule an immediate sync when a disabled account is saved") {
            runTest {
                withServerUseCaseHarness(
                    testScope = this,
                    accountId = "nav-disabled",
                    mockHandler = { request -> standardSubsonicResponse(request) },
                ) {
                    saveUseCase(
                            ServerAccountDraft(
                                displayName = "Off",
                                baseUrl = "https://music.example.com",
                                username = "alice",
                                password = "sesame",
                                isEnabled = false,
                            ),
                        )
                        .shouldBeRight()

                    scheduler.immediateRequests.shouldBeEmpty()
                }
            }
        }

        test("wipes the previous server's catalog when the address or username changes") {
            runTest {
                withServerUseCaseHarness(
                    testScope = this,
                    accountId = "nav-edit",
                    mockHandler = { request -> standardSubsonicResponse(request) },
                ) {
                    libraryRepo.syncSource(SourceId("builtin.local")).shouldBeRight()
                    val account = saveDefaultAccount()
                    syncUseCase(account.id).shouldBeRight()
                    trackTitles()
                        .shouldContainExactlyInAnyOrder(
                            "Local Anthem",
                            "One More Time",
                            "Aerodynamic",
                        )

                    saveUseCase(
                            ServerAccountDraft(
                                id = account.id,
                                displayName = "Renamed",
                                baseUrl = "https://music.example.com",
                                username = "alice",
                            ),
                        )
                        .shouldBeRight()
                    trackTitles().shouldHaveSize(3)

                    saveUseCase(
                            ServerAccountDraft(
                                id = account.id,
                                displayName = "Renamed",
                                baseUrl = "https://other.example.com",
                                username = "alice",
                            ),
                        )
                        .shouldBeRight()
                    trackTitles().shouldContainExactly("Local Anthem")

                    syncUseCase(account.id).shouldBeRight()
                    saveUseCase(
                            ServerAccountDraft(
                                id = account.id,
                                displayName = "Renamed",
                                baseUrl = "https://other.example.com",
                                username = "bob",
                            ),
                        )
                        .shouldBeRight()
                    trackTitles().shouldContainExactly("Local Anthem")
                }
            }
        }

        test("cancels in-flight sync on remove and leaves zero ghost tracks") {
            runTest {
                val scanStarted = CompletableDeferred<Unit>()
                val releaseScan = CompletableDeferred<Unit>()
                var isScanCancelled = false
                withServerUseCaseHarness(
                    testScope = this,
                    accountId = "nav-remove",
                    mockHandler = { request ->
                        if (
                            request.url.encodedPath == OpenSubsonicEndpoints.GET_ALBUM_LIST_2_PATH
                        ) {
                            scanStarted.complete(Unit)
                            var isScanFinished = false
                            try {
                                releaseScan.await()
                                isScanFinished = true
                            } finally {
                                isScanCancelled = !isScanFinished
                            }
                        }
                        standardSubsonicResponse(request)
                    },
                ) {
                    libraryRepo.syncSource(SourceId("builtin.local")).shouldBeRight()
                    val account = saveDefaultAccount()

                    val syncResult = async { syncUseCase(account.id) }

                    scanStarted.await()
                    val removeResult = async { removeUseCase(account.id) }
                    advanceUntilIdle()
                    releaseScan.complete(Unit)

                    removeResult.await().shouldBeRight()
                    syncResult.await().shouldBeLeft().shouldBeInstanceOf<AppError.Source.NotFound>()
                    isScanCancelled shouldBe true
                    serverRepo.getAccount(account.id).shouldBeRight() shouldBe null
                    trackTitles().shouldContainExactly("Local Anthem")
                }
            }
        }

        test("cancels in-flight sync on disable and hides the catalog") {
            runTest {
                val scanStarted = CompletableDeferred<Unit>()
                val releaseScan = CompletableDeferred<Unit>()
                var isScanCancelled = false
                withServerUseCaseHarness(
                    testScope = this,
                    accountId = "nav-disable",
                    mockHandler = { request ->
                        if (
                            request.url.encodedPath == OpenSubsonicEndpoints.GET_ALBUM_LIST_2_PATH
                        ) {
                            scanStarted.complete(Unit)
                            var isScanFinished = false
                            try {
                                releaseScan.await()
                                isScanFinished = true
                            } finally {
                                isScanCancelled = !isScanFinished
                            }
                        }
                        standardSubsonicResponse(request)
                    },
                ) {
                    libraryRepo.syncSource(SourceId("builtin.local")).shouldBeRight()
                    val account = saveDefaultAccount()

                    val syncResult = async { syncUseCase(account.id) }

                    scanStarted.await()
                    val toggleResult = async { toggleUseCase(account.id, isEnabled = false) }
                    advanceUntilIdle()
                    releaseScan.complete(Unit)

                    toggleResult.await().shouldBeRight()
                    syncResult.await().shouldBeLeft().shouldBeInstanceOf<AppError.Source.NotFound>()
                    isScanCancelled shouldBe true
                    serverRepo.getAccount(account.id).shouldBeRight()?.isEnabled shouldBe false
                    trackTitles().shouldContainExactly("Local Anthem")
                }
            }
        }

        test("serializes concurrent syncServerAccount calls for the same account") {
            runTest {
                var scanCalls = 0
                var inFlightScans = 0
                var maxConcurrentScans = 0
                val firstScanStarted = CompletableDeferred<Unit>()
                val releaseFirstScan = CompletableDeferred<Unit>()
                withServerUseCaseHarness(
                    testScope = this,
                    accountId = "nav-serial",
                    mockHandler = { request ->
                        val isFirstAlbumPage =
                            request.url.encodedPath ==
                                OpenSubsonicEndpoints.GET_ALBUM_LIST_2_PATH &&
                                request.url.parameters["offset"] in listOf(null, "0")
                        if (isFirstAlbumPage) {
                            scanCalls += 1
                            inFlightScans += 1
                            maxConcurrentScans = maxOf(maxConcurrentScans, inFlightScans)
                            try {
                                if (scanCalls == 1) {
                                    firstScanStarted.complete(Unit)
                                    releaseFirstScan.await()
                                }
                                standardSubsonicResponse(request)
                            } finally {
                                inFlightScans -= 1
                            }
                        } else {
                            standardSubsonicResponse(request)
                        }
                    },
                ) {
                    val account = saveDefaultAccount()

                    val firstSync = async { syncUseCase(account.id) }
                    firstScanStarted.await()
                    val secondSync = async { syncUseCase(account.id) }
                    advanceUntilIdle()

                    scanCalls shouldBe 1
                    maxConcurrentScans shouldBe 1

                    releaseFirstScan.complete(Unit)
                    firstSync.await().shouldBeRight()
                    secondSync.await().shouldBeRight()

                    scanCalls shouldBe 2
                    maxConcurrentScans shouldBe 1
                }
            }
        }
    })

@OptIn(ExperimentalCoroutinesApi::class)
private suspend fun withServerUseCaseHarness(
    testScope: TestScope,
    accountId: String,
    mockHandler: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData,
    block: suspend ServerUseCaseHarness.() -> Unit,
) {
    val database = createTimbreDatabase(JvmDatabaseDriverFactory.inMemory())
    val dispatchers = testScope.testDispatchers()
    val serverRepo =
        DefaultServerAccountRepository(
            database = database,
            credentialStore = InMemorySecureCredentialStore(),
            dispatchers = dispatchers,
            clockEpochMs = { 1_000L },
            idGenerator = { accountId },
        )
    createTimbreHttpClient(MockEngine) { addHandler { request -> mockHandler(request) } }
        .use { client ->
            val coordinator =
                ServerSourceCoordinator(
                    serverAccountRepository = serverRepo,
                    httpClient = client,
                    scope = testScope.backgroundScope,
                    connectionPolicy = testConnectionPolicy(),
                    saltGenerator = { "abc123" },
                )
            val registry =
                SourceRegistry(
                    builtInSources = setOf(localTestSource()),
                    externalExtensionLoader = NoOpExternalExtensionLoader,
                    scope =
                        CoroutineScope(
                            testScope.backgroundScope.coroutineContext +
                                UnconfinedTestDispatcher(testScope.testScheduler),
                        ),
                    dynamicSources = coordinator.sources,
                )
            val libraryRepo =
                DefaultLibraryRepository(
                    database = database,
                    sourceRegistry = registry,
                    dispatchers = dispatchers,
                    clockEpochMs = { 2_000L },
                )
            ServerUseCaseHarness(serverRepo, libraryRepo, coordinator).block()
        }
}

private fun localTestSource() =
    fakeLocalCatalogSource(
        tracks =
            listOf(
                SourceTrack(
                    providerTrackId = "local-1",
                    title = "Local Anthem",
                    artistName = "Local Artist",
                    albumTitle = "Local Album",
                    durationMs = 180_000L,
                    uri = "file:///local/anthem.flac",
                ),
            ),
    )

private class ServerUseCaseHarness(
    val serverRepo: DefaultServerAccountRepository,
    val libraryRepo: DefaultLibraryRepository,
    coordinator: ServerSourceCoordinator,
) {
    val scheduler = RecordingRemoteSyncScheduler()
    private val prefs = MutableRemoteSyncPreferences(isAutoSyncOn = true)
    private val syncCoordinator = ServerSyncCoordinator()
    val syncUseCase =
        SyncServerAccountUseCase(
            serverAccountRepository = serverRepo,
            libraryRepository = libraryRepo,
            serverSourceSynchronizer = coordinator,
            connectionPolicy = testConnectionPolicy(),
            syncCoordinator = syncCoordinator,
            clockEpochMs = { 5_000L },
        )
    val saveUseCase =
        SaveServerAccountUseCase(
            serverAccountRepository = serverRepo,
            libraryRepository = libraryRepo,
            serverSourceSynchronizer = coordinator,
            remoteSyncPreferences = prefs,
            remoteSyncScheduler = scheduler,
        )
    val syncAllUseCase = SyncAllEnabledServersUseCase(serverRepo, syncUseCase)
    val toggleUseCase =
        ToggleServerAccountUseCase(
            serverAccountRepository = serverRepo,
            serverSourceSynchronizer = coordinator,
            remoteSyncPreferences = prefs,
            remoteSyncScheduler = scheduler,
            syncCoordinator = syncCoordinator,
        )
    val removeUseCase =
        RemoveServerAccountUseCase(
            serverAccountRepository = serverRepo,
            libraryRepository = libraryRepo,
            serverSourceSynchronizer = coordinator,
            remoteSyncScheduler = scheduler,
            syncCoordinator = syncCoordinator,
        )

    suspend fun saveDefaultAccount(): ServerAccount =
        saveUseCase(
                ServerAccountDraft(
                    displayName = "Home Navidrome",
                    baseUrl = "https://music.example.com",
                    username = "alice",
                    password = "sesame",
                ),
            )
            .shouldBeRight()

    suspend fun trackTitles(): List<String> = libraryRepo.observeTracks().first().map { it.title }

    suspend fun albumTitles(): List<String> = libraryRepo.observeAlbums().first().map { it.title }
}

private fun MockRequestHandleScope.standardSubsonicResponse(
    request: HttpRequestData,
): HttpResponseData =
    when (request.url.encodedPath) {
        OpenSubsonicEndpoints.GET_ALBUM_LIST_2_PATH -> jsonResponse(albumListPayload())
        OpenSubsonicEndpoints.GET_ALBUM_PATH -> jsonResponse(albumDetailPayload())
        else -> respond(content = "", status = HttpStatusCode.NotFound)
    }

private fun albumListPayload(): String =
    """
    {
      "subsonic-response": {
        "status": "ok",
        "version": "1.16.1",
        "albumList2": {
          "album": [
            {"id": "al-1", "name": "Discovery", "artist": "Daft Punk"}
          ]
        }
      }
    }
    """
        .trimIndent()

private fun albumDetailPayload(): String =
    """
    {
      "subsonic-response": {
        "status": "ok",
        "version": "1.16.1",
        "album": {
          "id": "al-1",
          "name": "Discovery",
          "artist": "Daft Punk",
          "year": 2001,
          "song": [
            {
              "id": "sg-1",
              "title": "One More Time",
              "artist": "Daft Punk",
              "album": "Discovery",
              "track": 1,
              "duration": 320,
              "suffix": "flac",
              "contentType": "audio/flac"
            },
            {
              "id": "sg-2",
              "title": "Aerodynamic",
              "artist": "Daft Punk",
              "album": "Discovery",
              "track": 2,
              "duration": 212,
              "suffix": "flac",
              "contentType": "audio/flac"
            }
          ]
        }
      }
    }
    """
        .trimIndent()
