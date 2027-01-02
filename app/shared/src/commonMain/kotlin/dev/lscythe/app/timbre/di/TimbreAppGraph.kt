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
import dev.lscythe.app.timbre.core.audio.PlatformAudioEngine
import dev.lscythe.app.timbre.core.common.AppDispatchers
import dev.lscythe.app.timbre.core.common.BuildCapabilities
import dev.lscythe.app.timbre.core.common.CrashReporter
import dev.lscythe.app.timbre.core.common.DefaultAppDispatchers
import dev.lscythe.app.timbre.core.common.NoOpCrashReporter
import dev.lscythe.app.timbre.core.database.DatabaseDriverFactory
import dev.lscythe.app.timbre.core.database.TimbreDatabase
import dev.lscythe.app.timbre.core.navigation.EntryProviderInstaller
import dev.lscythe.app.timbre.core.preferences.SecureCredentialStore
import dev.lscythe.app.timbre.core.preferences.TimbreSettingsRepository
import dev.lscythe.app.timbre.core.source.ExternalExtensionLoader
import dev.lscythe.app.timbre.core.source.SourceRegistry
import dev.lscythe.app.timbre.data.server.ServerSourceCoordinator
import dev.lscythe.app.timbre.domain.library.LibraryRepository
import dev.lscythe.app.timbre.domain.library.LocalScanController
import dev.lscythe.app.timbre.domain.playback.PlaybackController
import dev.lscythe.app.timbre.domain.server.RemoteSyncScheduler
import dev.lscythe.app.timbre.domain.server.ServerAccountRepository
import dev.lscythe.app.timbre.domain.server.SyncAllEnabledServersUseCase
import dev.lscythe.app.timbre.domain.server.SyncServerAccountUseCase
import dev.lscythe.app.timbre.extension.api.MusicSource
import dev.lscythe.app.timbre.source.local.LocalAudioChangeSource
import dev.lscythe.app.timbre.source.local.LocalAudioScanner
import dev.lscythe.app.timbre.source.local.NoLocalAudioChanges
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Multibinds
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.createGraphFactory
import dev.zacsweers.metrox.viewmodel.ViewModelGraph
import io.ktor.client.HttpClient
import kotlinx.coroutines.flow.Flow
import okio.FileSystem
import okio.Path

data class PlatformDependencies(
    val buildCapabilities: BuildCapabilities,
    val externalExtensionLoader: ExternalExtensionLoader,
    val databaseDriverFactory: DatabaseDriverFactory,
    val credentialStore: SecureCredentialStore,
    val fileSystem: FileSystem,
    val settingsPath: () -> Path,
    val stateStorePath: () -> Path,
    val localAudioScanner: LocalAudioScanner,
    val localAudioChangeSourceFactory: (folders: Flow<List<String>>) -> LocalAudioChangeSource = {
        NoLocalAudioChanges
    },
    val audioEngine: PlatformAudioEngine,
    val remoteSyncScheduler: RemoteSyncScheduler? = null,
    val crashReporter: CrashReporter = NoOpCrashReporter,
    val dispatchers: AppDispatchers = DefaultAppDispatchers,
)

@Suppress("ComplexInterface")
@SingleIn(AppScope::class)
@DependencyGraph(
    scope = AppScope::class,
    bindingContainers =
        [
            CoreBindings::class,
            DataBindings::class,
            LocalScanBindings::class,
            LyricsDataBindings::class,
            RadioDataBindings::class,
            ServerConnectionBindings::class,
            ServerDataBindings::class,
            FeatureBindings::class,
        ],
)
interface TimbreAppGraph : ViewModelGraph {
    @Multibinds(allowEmpty = true) val builtInSources: Set<MusicSource>
    val buildCapabilities: BuildCapabilities
    val crashReporter: CrashReporter
    val credentialStore: SecureCredentialStore
    val database: TimbreDatabase
    val dispatchers: AppDispatchers
    val entryProviderInstallers: Set<EntryProviderInstaller>
    val httpClient: HttpClient
    val libraryRepository: LibraryRepository
    val localAudioChangeSource: LocalAudioChangeSource
    val localScanController: LocalScanController
    val playbackController: PlaybackController
    val remoteSyncScheduler: RemoteSyncScheduler
    val serverAccountRepository: ServerAccountRepository
    val serverSourceCoordinator: ServerSourceCoordinator
    val settingsRepository: TimbreSettingsRepository
    val sourceRegistry: SourceRegistry
    val stateStore: StateStore
    val syncAllEnabledServersUseCase: SyncAllEnabledServersUseCase
    val syncServerAccountUseCase: SyncServerAccountUseCase

    @DependencyGraph.Factory
    interface Factory {
        fun create(@Provides platform: PlatformDependencies): TimbreAppGraph
    }
}

fun createTimbreAppGraph(platform: PlatformDependencies): TimbreAppGraph =
    createGraphFactory<TimbreAppGraph.Factory>().create(platform)
