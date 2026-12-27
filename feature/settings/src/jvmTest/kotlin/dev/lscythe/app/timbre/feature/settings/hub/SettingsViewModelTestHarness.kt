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

package dev.lscythe.app.timbre.feature.settings.hub

import androidx.compose.runtime.snapshots.Snapshot
import androidx.datastore.core.DataStore
import arrow.core.Either
import arrow.core.left
import arrow.core.right
import dev.lscythe.app.timbre.core.common.AppDispatchers
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.common.BuildCapabilities
import dev.lscythe.app.timbre.core.common.DistributionChannel
import dev.lscythe.app.timbre.core.common.LocalTimeProvider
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
import dev.lscythe.app.timbre.core.preferences.TimbreSettings
import dev.lscythe.app.timbre.core.preferences.TimbreSettingsRepository
import dev.lscythe.app.timbre.domain.library.LibraryRepository
import dev.lscythe.app.timbre.domain.library.PossibleDuplicate
import dev.lscythe.app.timbre.domain.library.ScopableSource
import dev.lscythe.app.timbre.domain.library.SourceScope
import dev.lscythe.app.timbre.domain.library.SyncSummary
import dev.lscythe.app.timbre.domain.radio.RadioCity
import dev.lscythe.app.timbre.domain.radio.RadioRepository
import dev.lscythe.app.timbre.domain.radio.RadioStation
import dev.lscythe.app.timbre.domain.server.RemoteSyncPreferences
import dev.lscythe.app.timbre.domain.server.RemoteSyncScheduler
import dev.lscythe.app.timbre.domain.server.RemoveServerAccountUseCase
import dev.lscythe.app.timbre.domain.server.SaveServerAccountUseCase
import dev.lscythe.app.timbre.domain.server.ServerAccount
import dev.lscythe.app.timbre.domain.server.ServerAccountDraft
import dev.lscythe.app.timbre.domain.server.ServerAccountRepository
import dev.lscythe.app.timbre.domain.server.ServerConnectionInfo
import dev.lscythe.app.timbre.domain.server.ServerConnectionPolicy
import dev.lscythe.app.timbre.domain.server.ServerConnectionTester
import dev.lscythe.app.timbre.domain.server.ServerSourceSynchronizer
import dev.lscythe.app.timbre.domain.server.ServerSyncCoordinator
import dev.lscythe.app.timbre.domain.server.SyncServerAccountUseCase
import dev.lscythe.app.timbre.domain.server.ToggleServerAccountUseCase
import dev.lscythe.app.timbre.feature.settings.common.FakeLocalTimeProvider
import dev.lscythe.app.timbre.feature.settings.common.FakeTrackMergeRepository
import dev.lscythe.app.timbre.feature.settings.sources.UpcomingSourceFeatures
import io.kotest.assertions.arrow.core.shouldBeRight
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.job
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.yield

private const val MAX_SETTLE_ITERATIONS = 50

@OptIn(ExperimentalCoroutinesApi::class)
internal data class SettingsTestHarness(
    private val testScope: TestScope,
    val accountRepository: FakeSettingsServerAccountRepository,
    val libraryRepository: FakeSettingsLibraryRepository,
    val syncScheduler: RecordingSettingsSyncScheduler,
    val settingsRepository: TimbreSettingsRepository,
    val trackMergeRepository: FakeTrackMergeRepository,
    val viewModel: SettingsViewModel,
    private val screenScope: CoroutineScope,
    private val serverDependencies: SettingsServerDependencies,
    private val upcomingSources: UpcomingSourceFeatures,
    private val dispatchers: AppDispatchers,
) {
    fun closeScreen() {
        screenScope.cancel()
    }

    fun openNewScreen(): SettingsViewModel =
        SettingsViewModel(
            serverDependencies = serverDependencies,
            upcomingSources = upcomingSources,
            settingsRepository = settingsRepository,
            trackMergeRepository = trackMergeRepository,
            environment =
                SettingsEnvironment(
                    testBuildCapabilities(),
                    FakeLocalTimeProvider(),
                    FakeSettingsRadioRepository(),
                ),
            dispatchers = dispatchers,
            scope =
                CoroutineScope(
                    testScope.backgroundScope.coroutineContext +
                        Job(testScope.backgroundScope.coroutineContext.job),
                ),
        )

    suspend fun seedServer(
        displayName: String = "Navidrome",
        baseUrl: String = "https://music.example.com",
        username: String = "alice",
        password: String = "pw",
        isLegacyAuthEnabled: Boolean = false,
        isEnabled: Boolean = true,
    ): ServerAccount =
        accountRepository
            .saveAccount(
                ServerAccountDraft(
                    displayName = displayName,
                    baseUrl = baseUrl,
                    username = username,
                    password = password,
                    isLegacyAuthEnabled = isLegacyAuthEnabled,
                    isEnabled = isEnabled,
                ),
            )
            .shouldBeRight()

    suspend fun settleUiState(predicate: (SettingsUiState) -> Boolean) {
        settleUntil { predicate(viewModel.uiState.value) }
    }

    suspend fun settleUntil(condition: suspend () -> Boolean) {
        repeat(MAX_SETTLE_ITERATIONS) {
            Snapshot.sendApplyNotifications()
            testScope.advanceUntilIdle()
            if (condition()) {
                return
            }
            yield()
        }
        Snapshot.sendApplyNotifications()
        testScope.advanceUntilIdle()
    }
}

internal fun TestScope.createSettingsHarness(
    initialSettings: TimbreSettings = TimbreSettings(),
    onTestConnection: suspend (ServerAccountDraft) -> Either<AppError, ServerConnectionInfo> = {
        ServerConnectionInfo(
                serverType = "Navidrome",
                serverVersion = "0.55.0",
                apiVersion = "1.16.1",
                isOpenSubsonic = true,
            )
            .right()
    },
    onSyncSource: suspend (SourceId) -> Either<AppError, SyncSummary> = {
        SyncSummary(scannedCount = 10, addedCount = 10, removedCount = 0).right()
    },
    onRemoveSource: suspend (SourceId) -> Unit = {},
    possibleDuplicates: List<PossibleDuplicate> = emptyList(),
    localTimeProvider: LocalTimeProvider = FakeLocalTimeProvider(),
    radioHomeCity: RadioCity? = null,
    radioCities: List<RadioCity> = emptyList(),
    settingsStore: DataStore<TimbreSettings> = InMemorySettingsDataStore(initialSettings),
): SettingsTestHarness {
    val trackMergeRepository = FakeTrackMergeRepository(possibleDuplicates)
    val dispatchers = createTestDispatchers()
    val settingsRepository = TimbreSettingsRepository(settingsStore)
    val accountRepository = FakeSettingsServerAccountRepository()
    val libraryRepository =
        FakeSettingsLibraryRepository(onSyncSource = onSyncSource, onRemoveSource = onRemoveSource)
    val syncScheduler = RecordingSettingsSyncScheduler()
    val serverFakes =
        SettingsServerFakes(accountRepository, libraryRepository, settingsRepository, syncScheduler)
    val serverDependencies =
        createServerDependencies(serverFakes, onTestConnection, appScope = backgroundScope)
    val upcomingSources = UpcomingSourceFeatures()
    val screenScope =
        CoroutineScope(backgroundScope.coroutineContext + Job(backgroundScope.coroutineContext.job))
    val viewModel =
        SettingsViewModel(
            serverDependencies = serverDependencies,
            upcomingSources = upcomingSources,
            settingsRepository = settingsRepository,
            trackMergeRepository = trackMergeRepository,
            environment =
                SettingsEnvironment(
                    testBuildCapabilities(),
                    localTimeProvider,
                    FakeSettingsRadioRepository(radioHomeCity, radioCities),
                ),
            dispatchers = dispatchers,
            scope = screenScope,
        )
    return SettingsTestHarness(
        testScope = this,
        accountRepository = accountRepository,
        libraryRepository = libraryRepository,
        syncScheduler = syncScheduler,
        settingsRepository = settingsRepository,
        trackMergeRepository = trackMergeRepository,
        viewModel = viewModel,
        screenScope = screenScope,
        serverDependencies = serverDependencies,
        upcomingSources = upcomingSources,
        dispatchers = dispatchers,
    )
}

private fun TestScope.createTestDispatchers(): AppDispatchers {
    val dispatcher = StandardTestDispatcher(testScheduler)
    return object : AppDispatchers {
        override val main: CoroutineDispatcher = dispatcher
        override val io: CoroutineDispatcher = dispatcher
        override val default: CoroutineDispatcher = dispatcher
    }
}

private class FakeSettingsRadioRepository(
    private val home: RadioCity? = null,
    private val cities: List<RadioCity> = emptyList(),
) : RadioRepository {
    override suspend fun cities(): List<RadioCity> = cities

    override suspend fun stationsForCity(city: RadioCity): Either<AppError, List<RadioStation>> =
        emptyList<RadioStation>().right()

    override suspend fun forYouStations(): Either<AppError, List<RadioStation>> =
        emptyList<RadioStation>().right()

    override fun observeHomeCity(): Flow<RadioCity?> = flowOf(home)

    override suspend fun setHomeCityId(cityId: String?): Either<AppError.Storage, Unit> =
        Unit.right()

    override fun observeFavoriteStationIds(): Flow<Set<String>> = flowOf(emptySet())

    override suspend fun toggleFavoriteStation(stationId: String): Either<AppError.Storage, Unit> =
        Unit.right()
}

internal class InMemorySettingsDataStore(
    initial: TimbreSettings = TimbreSettings(),
) : DataStore<TimbreSettings> {
    private val state = MutableStateFlow(initial)

    override val data: Flow<TimbreSettings> = state

    override suspend fun updateData(
        transform: suspend (t: TimbreSettings) -> TimbreSettings,
    ): TimbreSettings = transform(state.value).also { updated -> state.value = updated }
}

internal class WriteFailingSettingsDataStore(
    initial: TimbreSettings = TimbreSettings(),
) : DataStore<TimbreSettings> {
    override val data: Flow<TimbreSettings> = MutableStateFlow(initial)

    override suspend fun updateData(
        transform: suspend (t: TimbreSettings) -> TimbreSettings,
    ): TimbreSettings = error("disk full")
}

internal class FailOnDemandSettingsDataStore(
    private val delegate: DataStore<TimbreSettings> = InMemorySettingsDataStore(),
) : DataStore<TimbreSettings> by delegate {
    var isFailing = false

    override suspend fun updateData(
        transform: suspend (t: TimbreSettings) -> TimbreSettings,
    ): TimbreSettings = if (isFailing) error("disk full") else delegate.updateData(transform)
}

private object AllowAllConnectionPolicy : ServerConnectionPolicy {
    override val changes: Flow<Unit> = emptyFlow()

    override suspend fun check(
        serverId: ServerAccountId?,
        baseUrl: String,
        isPlainHttpConfirmed: Boolean,
    ): Either<AppError.Source.ConnectionBlocked, Unit> = Unit.right()
}

private data class SettingsServerFakes(
    val accountRepository: ServerAccountRepository,
    val libraryRepository: LibraryRepository,
    val settingsRepository: TimbreSettingsRepository,
    val syncScheduler: RemoteSyncScheduler,
)

private data class ServerUseCaseCollaborators(
    val fakes: SettingsServerFakes,
    val synchronizer: ServerSourceSynchronizer,
    val syncPreferences: RemoteSyncPreferences,
    val syncCoordinator: ServerSyncCoordinator,
)

private fun createServerDependencies(
    fakes: SettingsServerFakes,
    onTestConnection: suspend (ServerAccountDraft) -> Either<AppError, ServerConnectionInfo>,
    appScope: CoroutineScope,
): SettingsServerDependencies {
    val synchronizer =
        object : ServerSourceSynchronizer {
            override suspend fun refreshSources() = Unit
        }
    val syncPreferences =
        object : RemoteSyncPreferences {
            override suspend fun isAutoSyncEnabled(): Boolean =
                fakes.settingsRepository.settings.first().isRemoteAutoSyncEnabled
        }
    val connectionTester =
        object : ServerConnectionTester {
            override suspend fun testConnection(
                draft: ServerAccountDraft,
            ): Either<AppError, ServerConnectionInfo> = onTestConnection(draft)
        }
    val syncCoordinator = ServerSyncCoordinator()
    return SettingsServerDependencies(
        accountRepository = fakes.accountRepository,
        connectionTester = connectionTester,
        remoteSyncScheduler = fakes.syncScheduler,
        appScope = appScope,
        syncCoordinator = syncCoordinator,
        useCases =
            createServerUseCases(
                ServerUseCaseCollaborators(
                    fakes = fakes,
                    synchronizer = synchronizer,
                    syncPreferences = syncPreferences,
                    syncCoordinator = syncCoordinator,
                ),
            ),
    )
}

private fun createServerUseCases(
    collaborators: ServerUseCaseCollaborators,
): SettingsServerUseCases {
    val accountRepository = collaborators.fakes.accountRepository
    val libraryRepository = collaborators.fakes.libraryRepository
    val syncScheduler = collaborators.fakes.syncScheduler
    val synchronizer = collaborators.synchronizer
    val syncPreferences = collaborators.syncPreferences
    val syncCoordinator = collaborators.syncCoordinator
    return SettingsServerUseCases(
        saveServerAccount =
            SaveServerAccountUseCase(
                serverAccountRepository = accountRepository,
                libraryRepository = libraryRepository,
                serverSourceSynchronizer = synchronizer,
                remoteSyncPreferences = syncPreferences,
                remoteSyncScheduler = syncScheduler,
                syncCoordinator = syncCoordinator,
            ),
        syncServerAccount =
            SyncServerAccountUseCase(
                serverAccountRepository = accountRepository,
                libraryRepository = libraryRepository,
                serverSourceSynchronizer = synchronizer,
                connectionPolicy = AllowAllConnectionPolicy,
                syncCoordinator = syncCoordinator,
                clockEpochMs = { 5_000L },
            ),
        removeServerAccount =
            RemoveServerAccountUseCase(
                serverAccountRepository = accountRepository,
                libraryRepository = libraryRepository,
                serverSourceSynchronizer = synchronizer,
                remoteSyncScheduler = syncScheduler,
                syncCoordinator = syncCoordinator,
            ),
        toggleServerAccount =
            ToggleServerAccountUseCase(
                serverAccountRepository = accountRepository,
                serverSourceSynchronizer = synchronizer,
                remoteSyncPreferences = syncPreferences,
                remoteSyncScheduler = syncScheduler,
                syncCoordinator = syncCoordinator,
            ),
    )
}

private fun testBuildCapabilities(): BuildCapabilities =
    BuildCapabilities(
        distribution = DistributionChannel.FOSS,
        isFoss = true,
        isExternalExtensionsSupported = true,
        isGoogleCastSupported = false,
        isDlnaCastSupported = true,
        isCrashReportingSupported = false,
        appVersion = "1.0.0",
        appBuild = "1",
    )

internal class RecordingSettingsSyncScheduler : RemoteSyncScheduler {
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

internal class FakeSettingsServerAccountRepository : ServerAccountRepository {
    private val accountsFlow = MutableStateFlow<List<ServerAccount>>(emptyList())
    private val passwords = LinkedHashMap<CredentialId, String>()
    private var nextId = 1
    var nextSaveError: AppError? = null
    val savedDrafts = mutableListOf<ServerAccountDraft>()
    var onSaveAccount: suspend () -> Unit = {}

    override fun observeAccounts(): Flow<List<ServerAccount>> = accountsFlow

    override suspend fun listAccounts(): Either<AppError.Storage, List<ServerAccount>> =
        accountsFlow.value.right()

    override suspend fun getAccount(id: ServerAccountId): Either<AppError.Storage, ServerAccount?> =
        accountsFlow.value.firstOrNull { account -> account.id == id }.right()

    override suspend fun saveAccount(draft: ServerAccountDraft): Either<AppError, ServerAccount> {
        savedDrafts += draft
        onSaveAccount()
        nextSaveError?.let { error ->
            nextSaveError = null
            return error.left()
        }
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
        val providedPassword = draft.password
        if (!providedPassword.isNullOrBlank()) {
            passwords[saved.credentialId] = providedPassword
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

internal class FakeSettingsLibraryRepository(
    private val onSyncSource: suspend (SourceId) -> Either<AppError, SyncSummary>,
    private val onRemoveSource: suspend (SourceId) -> Unit = {},
) : LibraryRepository {
    val removedSources = mutableListOf<SourceId>()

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
        onSyncSource(sourceId)

    override suspend fun removeSourceCatalog(sourceId: SourceId): Either<AppError.Storage, Int> {
        onRemoveSource(sourceId)
        removedSources += sourceId
        return 0.right()
    }

    override suspend fun toggleFavorite(trackId: TrackId): Either<AppError.Storage, Unit> =
        Unit.right()

    override suspend fun findTracksByIds(
        ids: List<TrackId>,
    ): Either<AppError.Storage, List<Track>> = emptyList<Track>().right()
}
