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

import androidx.appstate.statestore.StateStore
import dev.lscythe.app.timbre.core.common.AppDispatchers
import dev.lscythe.app.timbre.core.common.BuildCapabilities
import dev.lscythe.app.timbre.core.common.CrashReporter
import dev.lscythe.app.timbre.core.common.LocalTimeProvider
import dev.lscythe.app.timbre.core.common.createSystemLocalTimeProvider
import dev.lscythe.app.timbre.core.database.TimbreDatabase
import dev.lscythe.app.timbre.core.database.createTimbreDatabase
import dev.lscythe.app.timbre.core.network.createTimbreHttpClient
import dev.lscythe.app.timbre.core.preferences.SecureCredentialStore
import dev.lscythe.app.timbre.core.preferences.TimbreSettingsRepository
import dev.lscythe.app.timbre.core.preferences.createTimbreSettingsDataStore
import dev.lscythe.app.timbre.core.source.SourceRegistry
import dev.lscythe.app.timbre.core.ui.state.createTimbreStateStore
import dev.lscythe.app.timbre.data.server.GitHubAppReleaseRepository
import dev.lscythe.app.timbre.data.server.ServerSourceCoordinator
import dev.lscythe.app.timbre.domain.server.AppReleaseRepository
import dev.lscythe.app.timbre.extension.api.MusicSource
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import io.ktor.client.HttpClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob

@BindingContainer
object CoreBindings {

    @SingleIn(AppScope::class)
    @Provides
    fun provideBuildCapabilities(platform: PlatformDependencies): BuildCapabilities =
        platform.buildCapabilities

    @SingleIn(AppScope::class)
    @Provides
    fun provideCrashReporter(platform: PlatformDependencies): CrashReporter = platform.crashReporter

    @SingleIn(AppScope::class)
    @Provides
    fun provideDispatchers(platform: PlatformDependencies): AppDispatchers = platform.dispatchers

    @SingleIn(AppScope::class)
    @Provides
    fun provideAppScope(dispatchers: AppDispatchers): CoroutineScope =
        CoroutineScope(SupervisorJob() + dispatchers.default)

    @SingleIn(AppScope::class)
    @Provides
    fun provideCredentialStore(platform: PlatformDependencies): SecureCredentialStore =
        platform.credentialStore

    @SingleIn(AppScope::class)
    @Provides
    fun provideDatabase(platform: PlatformDependencies): TimbreDatabase =
        createTimbreDatabase(platform.databaseDriverFactory)

    @SingleIn(AppScope::class)
    @Provides
    fun provideSettingsRepository(
        platform: PlatformDependencies,
        crashReporter: CrashReporter,
    ): TimbreSettingsRepository =
        TimbreSettingsRepository(
            createTimbreSettingsDataStore(
                fileSystem = platform.fileSystem,
                producePath = platform.settingsPath,
                crashReporter = crashReporter,
            ),
        )

    @SingleIn(AppScope::class)
    @Provides
    fun provideStateStore(
        platform: PlatformDependencies,
        appScope: CoroutineScope,
    ): StateStore =
        createTimbreStateStore(
            fileSystem = platform.fileSystem,
            producePath = platform.stateStorePath,
            scope = appScope,
            mainDispatcher = platform.dispatchers.main,
        )

    @SingleIn(AppScope::class)
    @Provides
    fun provideHttpClient(settingsRepository: TimbreSettingsRepository): HttpClient =
        createTimbreHttpClient(plainHttpPolicy = settingsRepository::currentPlainHttpPolicy)

    @SingleIn(AppScope::class)
    @Provides
    fun provideAppReleaseRepository(httpClient: HttpClient): AppReleaseRepository =
        GitHubAppReleaseRepository(httpClient = httpClient)

    @SingleIn(AppScope::class)
    @Provides
    fun provideLocalTimeProvider(): LocalTimeProvider = createSystemLocalTimeProvider()

    @SingleIn(AppScope::class)
    @Provides
    fun provideSourceRegistry(
        builtInSources: Set<MusicSource>,
        platform: PlatformDependencies,
        appScope: CoroutineScope,
        serverSourceCoordinator: ServerSourceCoordinator,
    ): SourceRegistry =
        SourceRegistry(
            builtInSources = builtInSources,
            externalExtensionLoader = platform.externalExtensionLoader,
            scope = appScope,
            dynamicSources = serverSourceCoordinator.sources,
        )
}
