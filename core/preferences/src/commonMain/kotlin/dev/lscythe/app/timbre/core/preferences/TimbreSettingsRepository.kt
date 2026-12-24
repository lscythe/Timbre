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

package dev.lscythe.app.timbre.core.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.core.okio.OkioStorage
import arrow.core.Either
import arrow.core.getOrElse
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.common.CrashReporter
import dev.lscythe.app.timbre.core.model.PlainHttpPolicy
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import okio.FileSystem
import okio.Path

class TimbreSettingsRepository(
    private val dataStore: DataStore<TimbreSettings>,
) {
    val settings: Flow<TimbreSettings> = dataStore.data

    suspend fun currentPlainHttpPolicy(): PlainHttpPolicy =
        Either.catch { settings.first().plainHttpPolicy }.getOrElse { PlainHttpPolicy.NEVER }

    suspend fun update(
        transform: (TimbreSettings) -> TimbreSettings,
    ): Either<AppError.Storage, TimbreSettings> =
        Either.catch { dataStore.updateData(transform) }
            .mapLeft { throwable ->
                AppError.Storage.PreferencesCorrupted(
                    message = "Failed to persist TimbreSettings",
                    cause = throwable,
                )
            }
}

fun createTimbreSettingsDataStore(
    fileSystem: FileSystem,
    producePath: () -> Path,
    crashReporter: CrashReporter,
): DataStore<TimbreSettings> =
    DataStoreFactory.create(
        storage =
            OkioStorage(
                fileSystem = fileSystem,
                serializer = TimbreSettingsSerializer,
                producePath = producePath,
            ),
        corruptionHandler =
            ReplaceFileCorruptionHandler { corruptionException ->
                crashReporter.recordNonFatal(
                    AppError.Storage.PreferencesCorrupted(
                        message = "TimbreSettings file corrupted; resetting to defaults",
                        cause = corruptionException,
                    ),
                )
                TimbreSettings()
            },
    )
