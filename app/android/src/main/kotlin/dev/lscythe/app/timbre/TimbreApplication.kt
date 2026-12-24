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

package dev.lscythe.app.timbre

import android.app.Application
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.request.allowRgb565
import dev.lscythe.app.timbre.core.audio.Media3AudioEngine
import dev.lscythe.app.timbre.core.audio.PlainHttpPolicyProvider
import dev.lscythe.app.timbre.core.audio.PlaybackArtworkResolver
import dev.lscythe.app.timbre.core.common.DefaultAppDispatchers
import dev.lscythe.app.timbre.core.database.AndroidDatabaseDriverFactory
import dev.lscythe.app.timbre.core.model.PlainHttpPolicy
import dev.lscythe.app.timbre.core.preferences.AndroidSecureCredentialStore
import dev.lscythe.app.timbre.di.PlatformDependencies
import dev.lscythe.app.timbre.di.TimbreAppGraph
import dev.lscythe.app.timbre.di.configureStartupRemoteSync
import dev.lscythe.app.timbre.di.createTimbreAppGraph
import dev.lscythe.app.timbre.di.startLocalLibraryAutoScan
import dev.lscythe.app.timbre.diagnostics.PlatformDiagnostics
import dev.lscythe.app.timbre.media.createTimbreImageLoader
import dev.lscythe.app.timbre.media.resolvePlaybackArtworkUrl
import dev.lscythe.app.timbre.source.local.AndroidLocalAudioChangeSource
import dev.lscythe.app.timbre.source.local.AndroidLocalAudioScanner
import dev.lscythe.app.timbre.sync.WorkManagerRemoteSyncScheduler
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import okio.FileSystem
import okio.Path.Companion.toOkioPath

class TimbreApplication :
    Application(),
    SingletonImageLoader.Factory,
    PlaybackArtworkResolver.Provider,
    PlainHttpPolicyProvider {
    private val engineScope: CoroutineScope =
        CoroutineScope(SupervisorJob() + DefaultAppDispatchers.default)

    val appGraph: TimbreAppGraph by lazy {
        createTimbreAppGraph(
            PlatformDependencies(
                buildCapabilities = PlatformCapabilities.buildCapabilities,
                externalExtensionLoader = PlatformCapabilities.createExternalExtensionLoader(),
                databaseDriverFactory = AndroidDatabaseDriverFactory(applicationContext),
                credentialStore =
                    AndroidSecureCredentialStore(
                        context = applicationContext,
                        ioDispatcher = DefaultAppDispatchers.io,
                    ),
                fileSystem = FileSystem.SYSTEM,
                settingsPath = { File(filesDir, SETTINGS_FILE_NAME).toOkioPath() },
                stateStorePath = { File(filesDir, STATE_STORE_FILE_NAME).toOkioPath() },
                localAudioScanner =
                    AndroidLocalAudioScanner(
                        context = applicationContext,
                        ioDispatcher = DefaultAppDispatchers.io,
                    ),
                localAudioChangeSourceFactory = {
                    AndroidLocalAudioChangeSource(applicationContext)
                },
                audioEngine =
                    Media3AudioEngine(
                        context = applicationContext,
                        dispatchers = DefaultAppDispatchers,
                        scope = engineScope,
                    ),
                remoteSyncScheduler = WorkManagerRemoteSyncScheduler(applicationContext),
            ),
        )
    }

    override val playbackArtworkResolver = PlaybackArtworkResolver { artworkUri ->
        appGraph.serverSourceCoordinator.resolvePlaybackArtworkUrl(artworkUri)
    }

    override suspend fun currentPlainHttpPolicy(): PlainHttpPolicy =
        appGraph.settingsRepository.currentPlainHttpPolicy()

    override fun onCreate() {
        super.onCreate()
        PlatformDiagnostics.onApplicationCreate(
            context = this,
            crashReporter = appGraph.crashReporter,
        )
        engineScope.launch { configureStartupRemoteSync(appGraph) }
        startLocalLibraryAutoScan(appGraph, engineScope)
    }

    override fun newImageLoader(context: PlatformContext): ImageLoader =
        createTimbreImageLoader(
            context = context,
            httpClient = appGraph.httpClient,
            serverSourceCoordinator = appGraph.serverSourceCoordinator,
        ) {
            allowRgb565(true)
        }

    private companion object {
        const val SETTINGS_FILE_NAME = "timbre_settings.json"
        const val STATE_STORE_FILE_NAME = "timbre_state_store.preferences_pb"
    }
}
