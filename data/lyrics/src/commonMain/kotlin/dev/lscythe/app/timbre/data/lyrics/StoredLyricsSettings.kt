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

package dev.lscythe.app.timbre.data.lyrics

import arrow.core.Either
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.model.LyricsSettings
import dev.lscythe.app.timbre.core.model.LyricsSource
import dev.lscythe.app.timbre.domain.lyrics.LyricsSettingsRepository
import kotlinx.coroutines.flow.Flow

internal class StoredLyricsSettings(
    private val storage: LyricsStorage,
    override val availableSources: Set<LyricsSource>,
) : LyricsSettingsRepository {
    override fun observeSettings(): Flow<LyricsSettings> = storage.observeSettings()

    override suspend fun setOnlineLookupEnabled(isEnabled: Boolean): Either<AppError, Unit> =
        update { settings ->
            settings.copy(isOnlineLookupEnabled = isEnabled)
        }

    override suspend fun setSourceEnabled(
        source: LyricsSource,
        isEnabled: Boolean,
    ): Either<AppError, Unit> = update { settings ->
        val disabled = settings.disabledSources
        settings.copy(disabledSources = if (isEnabled) disabled - source else disabled + source)
    }

    override suspend fun setSourceOrder(order: List<LyricsSource>): Either<AppError, Unit> =
        update { settings ->
            settings.copy(sourceOrder = order)
        }

    override fun observeSavedSongCount(): Flow<Int> = storage.store.savedSongCount()

    override suspend fun clearSavedLyrics(): Either<AppError, Unit> = stored {
        storage.cache.clear()
    }

    private suspend fun update(
        change: (LyricsSettings) -> LyricsSettings,
    ): Either<AppError, Unit> =
        storage.settingsRepository
            .update { settings -> settings.copy(lyrics = change(settings.lyrics)) }
            .map {}
}

internal suspend fun stored(write: suspend () -> Unit): Either<AppError, Unit> =
    Either.catch { write() }
        .mapLeft { error ->
            AppError.Storage.DatabaseFailure("Failed to store lyrics data", error)
        }
