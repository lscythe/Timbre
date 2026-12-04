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
import dev.lscythe.app.timbre.core.common.DefaultAppDispatchers
import dev.lscythe.app.timbre.core.database.AndroidDatabaseDriverFactory
import dev.lscythe.app.timbre.core.preferences.AndroidSecureCredentialStore
import dev.lscythe.app.timbre.di.PlatformDependencies
import dev.lscythe.app.timbre.di.TimbreAppGraph
import dev.lscythe.app.timbre.di.createTimbreAppGraph
import java.io.File
import okio.FileSystem
import okio.Path.Companion.toOkioPath

class TimbreApplication : Application() {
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
            ),
        )
    }

    private companion object {
        const val SETTINGS_FILE_NAME = "timbre_settings.json"
    }
}
