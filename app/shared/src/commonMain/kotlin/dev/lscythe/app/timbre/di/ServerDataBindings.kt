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

package dev.lscythe.app.timbre.di

import dev.lscythe.app.timbre.core.common.AppDispatchers
import dev.lscythe.app.timbre.core.database.TimbreDatabase
import dev.lscythe.app.timbre.core.preferences.SecureCredentialStore
import dev.lscythe.app.timbre.core.preferences.TimbreSettingsRepository
import dev.lscythe.app.timbre.data.server.CoroutineRemoteSyncScheduler
import dev.lscythe.app.timbre.data.server.DefaultServerAccountRepository
import dev.lscythe.app.timbre.data.server.OpenSubsonicConnectionTester
import dev.lscythe.app.timbre.data.server.ServerSourceCoordinator
import dev.lscythe.app.timbre.data.server.SettingsRemoteSyncPreferences
import dev.lscythe.app.timbre.data.server.SettingsServerConnectionPolicy
import dev.lscythe.app.timbre.domain.library.LibraryRepository
import dev.lscythe.app.timbre.domain.server.RemoteSyncPreferences
import dev.lscythe.app.timbre.domain.server.RemoteSyncScheduler
import dev.lscythe.app.timbre.domain.server.RemoveServerAccountUseCase
import dev.lscythe.app.timbre.domain.server.SaveServerAccountUseCase
import dev.lscythe.app.timbre.domain.server.ServerAccountRepository
import dev.lscythe.app.timbre.domain.server.ServerConnectionPolicy
import dev.lscythe.app.timbre.domain.server.ServerConnectionTester
import dev.lscythe.app.timbre.domain.server.ServerSourceSynchronizer
import dev.lscythe.app.timbre.domain.server.ServerSyncCoordinator
import dev.lscythe.app.timbre.domain.server.SyncAllEnabledServersUseCase
import dev.lscythe.app.timbre.domain.server.SyncServerAccountUseCase
import dev.lscythe.app.timbre.domain.server.ToggleServerAccountUseCase
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import io.ktor.client.HttpClient
import kotlinx.coroutines.CoroutineScope

@Inject
class RemoteSyncControls(
    val preferences: RemoteSyncPreferences,
    val scheduler: RemoteSyncScheduler,
)

@BindingContainer
object ServerConnectionBindings {

    @SingleIn(AppScope::class)
    @Provides
    fun provideServerConnectionPolicy(
        settingsRepository: TimbreSettingsRepository,
    ): ServerConnectionPolicy = SettingsServerConnectionPolicy(settingsRepository)
}

@BindingContainer
object ServerDataBindings {

    @SingleIn(AppScope::class)
    @Provides
    fun provideServerAccountRepository(
        database: TimbreDatabase,
        credentialStore: SecureCredentialStore,
        dispatchers: AppDispatchers,
    ): ServerAccountRepository =
        DefaultServerAccountRepository(
            database = database,
            credentialStore = credentialStore,
            dispatchers = dispatchers,
        )

    @SingleIn(AppScope::class)
    @Provides
    fun provideServerConnectionTester(
        httpClient: HttpClient,
        serverAccountRepository: ServerAccountRepository,
        connectionPolicy: ServerConnectionPolicy,
    ): ServerConnectionTester =
        OpenSubsonicConnectionTester(
            httpClient = httpClient,
            serverAccountRepository = serverAccountRepository,
            connectionPolicy = connectionPolicy,
        )

    @SingleIn(AppScope::class)
    @Provides
    fun provideServerSourceCoordinator(
        serverAccountRepository: ServerAccountRepository,
        httpClient: HttpClient,
        appScope: CoroutineScope,
        connectionPolicy: ServerConnectionPolicy,
    ): ServerSourceCoordinator =
        ServerSourceCoordinator(
            serverAccountRepository = serverAccountRepository,
            httpClient = httpClient,
            scope = appScope,
            connectionPolicy = connectionPolicy,
        )

    @Provides
    fun provideServerSourceSynchronizer(
        coordinator: ServerSourceCoordinator,
    ): ServerSourceSynchronizer = coordinator

    @SingleIn(AppScope::class)
    @Provides
    fun provideRemoteSyncPreferences(
        settingsRepository: TimbreSettingsRepository,
    ): RemoteSyncPreferences = SettingsRemoteSyncPreferences(settingsRepository)

    @SingleIn(AppScope::class)
    @Provides
    fun provideServerSyncCoordinator(): ServerSyncCoordinator = ServerSyncCoordinator()

    @Provides
    fun provideSyncServerAccountUseCase(
        serverAccountRepository: ServerAccountRepository,
        libraryRepository: LibraryRepository,
        serverSourceSynchronizer: ServerSourceSynchronizer,
        serverSyncCoordinator: ServerSyncCoordinator,
        connectionPolicy: ServerConnectionPolicy,
    ): SyncServerAccountUseCase =
        SyncServerAccountUseCase(
            serverAccountRepository = serverAccountRepository,
            libraryRepository = libraryRepository,
            serverSourceSynchronizer = serverSourceSynchronizer,
            connectionPolicy = connectionPolicy,
            syncCoordinator = serverSyncCoordinator,
        )

    @Provides
    fun provideSyncAllEnabledServersUseCase(
        serverAccountRepository: ServerAccountRepository,
        syncServerAccountUseCase: SyncServerAccountUseCase,
    ): SyncAllEnabledServersUseCase =
        SyncAllEnabledServersUseCase(
            serverAccountRepository = serverAccountRepository,
            syncServerAccount = syncServerAccountUseCase,
        )

    @SingleIn(AppScope::class)
    @Provides
    fun provideRemoteSyncScheduler(
        platform: PlatformDependencies,
        syncServerAccountUseCase: SyncServerAccountUseCase,
        syncAllEnabledServersUseCase: SyncAllEnabledServersUseCase,
        appScope: CoroutineScope,
    ): RemoteSyncScheduler =
        platform.remoteSyncScheduler
            ?: CoroutineRemoteSyncScheduler(
                syncServerAccount = syncServerAccountUseCase,
                syncAllEnabledServers = syncAllEnabledServersUseCase,
                scope = appScope,
            )

    @Provides
    fun provideSaveServerAccountUseCase(
        serverAccountRepository: ServerAccountRepository,
        libraryRepository: LibraryRepository,
        serverSourceSynchronizer: ServerSourceSynchronizer,
        remoteSyncControls: RemoteSyncControls,
        serverSyncCoordinator: ServerSyncCoordinator,
    ): SaveServerAccountUseCase =
        SaveServerAccountUseCase(
            serverAccountRepository = serverAccountRepository,
            libraryRepository = libraryRepository,
            serverSourceSynchronizer = serverSourceSynchronizer,
            remoteSyncPreferences = remoteSyncControls.preferences,
            remoteSyncScheduler = remoteSyncControls.scheduler,
            syncCoordinator = serverSyncCoordinator,
        )

    @Provides
    fun provideRemoveServerAccountUseCase(
        serverAccountRepository: ServerAccountRepository,
        libraryRepository: LibraryRepository,
        serverSourceSynchronizer: ServerSourceSynchronizer,
        remoteSyncScheduler: RemoteSyncScheduler,
        serverSyncCoordinator: ServerSyncCoordinator,
    ): RemoveServerAccountUseCase =
        RemoveServerAccountUseCase(
            serverAccountRepository = serverAccountRepository,
            libraryRepository = libraryRepository,
            serverSourceSynchronizer = serverSourceSynchronizer,
            remoteSyncScheduler = remoteSyncScheduler,
            syncCoordinator = serverSyncCoordinator,
        )

    @Provides
    fun provideToggleServerAccountUseCase(
        serverAccountRepository: ServerAccountRepository,
        serverSourceSynchronizer: ServerSourceSynchronizer,
        remoteSyncPreferences: RemoteSyncPreferences,
        remoteSyncScheduler: RemoteSyncScheduler,
        serverSyncCoordinator: ServerSyncCoordinator,
    ): ToggleServerAccountUseCase =
        ToggleServerAccountUseCase(
            serverAccountRepository = serverAccountRepository,
            serverSourceSynchronizer = serverSourceSynchronizer,
            remoteSyncPreferences = remoteSyncPreferences,
            remoteSyncScheduler = remoteSyncScheduler,
            syncCoordinator = serverSyncCoordinator,
        )
}
