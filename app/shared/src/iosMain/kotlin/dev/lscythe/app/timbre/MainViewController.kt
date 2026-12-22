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

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.window.ComposeUIViewController
import coil3.SingletonImageLoader
import dev.lscythe.app.timbre.core.audio.IosAudioEngine
import dev.lscythe.app.timbre.core.common.BuildCapabilities
import dev.lscythe.app.timbre.core.common.DistributionChannel
import dev.lscythe.app.timbre.core.database.IosDatabaseDriverFactory
import dev.lscythe.app.timbre.core.preferences.IosSecureCredentialStore
import dev.lscythe.app.timbre.core.source.NoOpExternalExtensionLoader
import dev.lscythe.app.timbre.di.PlatformDependencies
import dev.lscythe.app.timbre.di.configureStartupRemoteSync
import dev.lscythe.app.timbre.di.createTimbreAppGraph
import dev.lscythe.app.timbre.di.startLocalLibraryAutoScan
import dev.lscythe.app.timbre.media.createTimbreImageLoader
import dev.lscythe.app.timbre.source.local.IosLocalAudioChangeSource
import dev.lscythe.app.timbre.source.local.IosLocalAudioScanner
import dev.lscythe.app.timbre.ui.TimbreApp
import kotlinx.cinterop.ExperimentalForeignApi
import okio.FileSystem
import okio.Path.Companion.toPath
import platform.Foundation.NSBundle
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

private const val SETTINGS_FILE_NAME = "timbre_settings.json"
private const val STATE_STORE_FILE_NAME = "timbre_state_store.preferences_pb"

fun mainViewController() =
    createTimbreAppGraph(
            PlatformDependencies(
                buildCapabilities =
                    BuildCapabilities(
                        distribution = DistributionChannel.IOS_APPSTORE,
                        isFoss = false,
                        isExternalExtensionsSupported = false,
                        isGoogleCastSupported = false,
                        isDlnaCastSupported = true,
                        isCrashReportingSupported = true,
                        appVersion = readBundleInfo("CFBundleShortVersionString"),
                        appBuild = readBundleInfo("CFBundleVersion"),
                    ),
                externalExtensionLoader = NoOpExternalExtensionLoader,
                databaseDriverFactory = IosDatabaseDriverFactory(),
                credentialStore = IosSecureCredentialStore(),
                fileSystem = FileSystem.SYSTEM,
                settingsPath = { "${resolveDocumentsDir()}/$SETTINGS_FILE_NAME".toPath() },
                stateStorePath = { "${resolveDocumentsDir()}/$STATE_STORE_FILE_NAME".toPath() },
                localAudioScanner = IosLocalAudioScanner(),
                localAudioChangeSourceFactory = { IosLocalAudioChangeSource() },
                audioEngine = IosAudioEngine(),
            ),
        )
        .let { appGraph ->
            SingletonImageLoader.setSafe { context ->
                createTimbreImageLoader(
                    context = context,
                    httpClient = appGraph.httpClient,
                    serverSourceCoordinator = appGraph.serverSourceCoordinator,
                )
            }
            ComposeUIViewController {
                LaunchedEffect(appGraph) {
                    startLocalLibraryAutoScan(appGraph, this)
                    configureStartupRemoteSync(appGraph)
                }
                TimbreApp(appGraph = appGraph)
            }
        }

private fun readBundleInfo(key: String): String =
    NSBundle.mainBundle.objectForInfoDictionaryKey(key) as? String ?: "dev"

@OptIn(ExperimentalForeignApi::class)
private fun resolveDocumentsDir(): String =
    NSFileManager.defaultManager
        .URLForDirectory(
            directory = NSDocumentDirectory,
            inDomain = NSUserDomainMask,
            appropriateForURL = null,
            create = true,
            error = null,
        )
        ?.path
        .orEmpty()
