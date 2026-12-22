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

import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import coil3.SingletonImageLoader
import dev.lscythe.app.timbre.core.audio.JvmAudioEngine
import dev.lscythe.app.timbre.core.audio.PlatformAudioEngine
import dev.lscythe.app.timbre.core.common.BuildCapabilities
import dev.lscythe.app.timbre.core.common.DefaultAppDispatchers
import dev.lscythe.app.timbre.core.common.DistributionChannel
import dev.lscythe.app.timbre.core.database.JvmDatabaseDriverFactory
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.app_name
import dev.lscythe.app.timbre.core.preferences.JvmSecureCredentialStore
import dev.lscythe.app.timbre.core.source.ExternalExtensionLoader
import dev.lscythe.app.timbre.di.PlatformDependencies
import dev.lscythe.app.timbre.di.configureStartupRemoteSync
import dev.lscythe.app.timbre.di.createTimbreAppGraph
import dev.lscythe.app.timbre.di.startLocalLibraryAutoScan
import dev.lscythe.app.timbre.extension.api.MusicSource
import dev.lscythe.app.timbre.media.createTimbreImageLoader
import dev.lscythe.app.timbre.source.local.JvmLocalAudioChangeSource
import dev.lscythe.app.timbre.source.local.JvmLocalAudioScanner
import dev.lscythe.app.timbre.ui.TimbreApp
import java.awt.Taskbar
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import okio.FileSystem
import okio.Path.Companion.toOkioPath
import org.jetbrains.compose.resources.stringResource

private const val STATE_STORE_FILE_NAME = "timbre_state_store.preferences_pb"
private const val VERSION_PROPERTY = "timbre.version"
private const val BUILD_PROPERTY = "timbre.build"
private const val UNKNOWN_VERSION = "dev"

fun main() {
    val dataDir = resolveDesktopDataDir().apply { mkdirs() }
    val desktopIcon = loadDesktopIcon()
    if (desktopIcon != null) {
        applyTaskbarIcon(desktopIcon)
    }
    val windowIcon = desktopIcon?.let { BitmapPainter(it.toComposeImageBitmap()) }
    val engineScope = CoroutineScope(SupervisorJob() + DefaultAppDispatchers.default)
    val audioEngine = JvmAudioEngine(dispatchers = DefaultAppDispatchers, scope = engineScope)
    val appGraph =
        createTimbreAppGraph(
            createDesktopPlatformDependencies(dataDir = dataDir, audioEngine = audioEngine),
        )
    SingletonImageLoader.setSafe { context ->
        createTimbreImageLoader(
            context = context,
            httpClient = appGraph.httpClient,
            serverSourceCoordinator = appGraph.serverSourceCoordinator,
        )
    }
    engineScope.launch { configureStartupRemoteSync(appGraph) }
    startLocalLibraryAutoScan(appGraph, engineScope)

    application {
        Window(
            onCloseRequest = {
                appGraph.remoteSyncScheduler.cancelAll()
                appGraph.httpClient.close()
                audioEngine.release()
                engineScope.cancel()
                exitApplication()
            },
            title = stringResource(I18nRes.string.app_name),
            icon = windowIcon,
        ) {
            TimbreApp(appGraph = appGraph)
        }
    }
}

private fun createDesktopPlatformDependencies(
    dataDir: File,
    audioEngine: PlatformAudioEngine,
): PlatformDependencies =
    PlatformDependencies(
        buildCapabilities =
            BuildCapabilities(
                distribution = DistributionChannel.DESKTOP,
                isFoss = true,
                isExternalExtensionsSupported = true,
                isGoogleCastSupported = false,
                isDlnaCastSupported = true,
                isCrashReportingSupported = false,
                appVersion = System.getProperty(VERSION_PROPERTY) ?: UNKNOWN_VERSION,
                appBuild = System.getProperty(BUILD_PROPERTY) ?: UNKNOWN_VERSION,
            ),
        externalExtensionLoader = DesktopExternalExtensionLoader(),
        databaseDriverFactory = JvmDatabaseDriverFactory(File(dataDir, "timbre.db")),
        credentialStore =
            JvmSecureCredentialStore(
                storeDir = File(dataDir, "credentials"),
                ioDispatcher = DefaultAppDispatchers.io,
            ),
        fileSystem = FileSystem.SYSTEM,
        settingsPath = { File(dataDir, "timbre_settings.json").toOkioPath() },
        stateStorePath = { File(dataDir, STATE_STORE_FILE_NAME).toOkioPath() },
        localAudioScanner =
            JvmLocalAudioScanner(
                artworkCacheDir = File(dataDir, "artwork"),
                ioDispatcher = DefaultAppDispatchers.io,
            ),
        localAudioChangeSourceFactory = { folders ->
            JvmLocalAudioChangeSource(folders = folders, ioDispatcher = DefaultAppDispatchers.io)
        },
        audioEngine = audioEngine,
    )

private class DesktopExternalExtensionLoader : ExternalExtensionLoader {
    override val isSupported: Boolean = true
    override val externalSources: StateFlow<List<MusicSource>> = MutableStateFlow(emptyList())
}

private fun loadDesktopIcon(): BufferedImage? =
    Thread.currentThread().contextClassLoader?.getResourceAsStream("icon.png")?.use { stream ->
        ImageIO.read(stream)
    }

private fun applyTaskbarIcon(icon: BufferedImage) {
    if (Taskbar.isTaskbarSupported()) {
        val taskbar = Taskbar.getTaskbar()
        if (taskbar.isSupported(Taskbar.Feature.ICON_IMAGE)) {
            taskbar.iconImage = icon
        }
    }
}

private fun resolveDesktopDataDir(): File {
    val osName = System.getProperty("os.name").orEmpty().lowercase()
    val userHome = System.getProperty("user.home").orEmpty()
    return when {
        osName.contains("mac") -> {
            File(userHome, "Library/Application Support/Timbre")
        }
        osName.contains("win") -> {
            val localAppData = System.getenv("LOCALAPPDATA")
            if (localAppData.isNullOrBlank()) {
                File(userHome, "AppData/Local/Timbre")
            } else {
                File(localAppData, "Timbre")
            }
        }
        else -> {
            val xdgDataHome = System.getenv("XDG_DATA_HOME")
            if (xdgDataHome.isNullOrBlank()) {
                File(userHome, ".local/share/timbre")
            } else {
                File(xdgDataHome, "timbre")
            }
        }
    }
}
