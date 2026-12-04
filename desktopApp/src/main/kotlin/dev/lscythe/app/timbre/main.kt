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
import dev.lscythe.app.timbre.core.common.BuildCapabilities
import dev.lscythe.app.timbre.core.common.DefaultAppDispatchers
import dev.lscythe.app.timbre.core.common.DistributionChannel
import dev.lscythe.app.timbre.core.database.JvmDatabaseDriverFactory
import dev.lscythe.app.timbre.core.preferences.JvmSecureCredentialStore
import dev.lscythe.app.timbre.core.source.ExternalExtensionLoader
import dev.lscythe.app.timbre.di.PlatformDependencies
import dev.lscythe.app.timbre.di.createTimbreAppGraph
import dev.lscythe.app.timbre.extension.api.MusicSource
import dev.lscythe.app.timbre.ui.TimbreApp
import java.awt.Taskbar
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import okio.FileSystem
import okio.Path.Companion.toOkioPath

fun main() {
    val dataDir = resolveDesktopDataDir().apply { mkdirs() }
    val desktopIcon = loadDesktopIcon()
    if (desktopIcon != null) {
        applyTaskbarIcon(desktopIcon)
    }
    val windowIcon = desktopIcon?.let { BitmapPainter(it.toComposeImageBitmap()) }
    val appGraph =
        createTimbreAppGraph(
            PlatformDependencies(
                buildCapabilities =
                    BuildCapabilities(
                        distribution = DistributionChannel.DESKTOP,
                        isFoss = true,
                        isExternalExtensionsSupported = true,
                        isGoogleCastSupported = false,
                        isDlnaCastSupported = true,
                        isCrashReportingSupported = false,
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
            ),
        )

    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = "Timbre",
            icon = windowIcon,
        ) {
            TimbreApp(appGraph = appGraph)
        }
    }
}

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
