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

package dev.lscythe.app.timbre.domain.lyrics

import arrow.core.Either
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.model.Lyrics
import dev.lscythe.app.timbre.core.model.LyricsSettings
import dev.lscythe.app.timbre.core.model.LyricsSource
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.model.TrackId
import kotlinx.coroutines.flow.Flow

sealed interface LyricsResult {
    data object Loading : LyricsResult

    data class Found(val lyrics: Lyrics) : LyricsResult

    data object Instrumental : LyricsResult

    data object NotFound : LyricsResult

    data class Failed(val error: AppError) : LyricsResult
}

data class TrackLyrics(
    val results: Map<LyricsSource, LyricsResult> = emptyMap(),
    val shownSource: LyricsSource? = null,
    val offsetMs: Long = 0L,
) {
    val shown: Lyrics?
        get() = (shownSource?.let(results::get) as? LyricsResult.Found)?.lyrics

    val isLoading: Boolean
        get() = shown == null && results.values.any { result -> result is LyricsResult.Loading }
}

interface LyricsSettingsRepository {
    val availableSources: Set<LyricsSource>

    fun observeSettings(): Flow<LyricsSettings>

    suspend fun setOnlineLookupEnabled(isEnabled: Boolean): Either<AppError, Unit>

    suspend fun setSourceEnabled(source: LyricsSource, isEnabled: Boolean): Either<AppError, Unit>

    suspend fun setSourceOrder(order: List<LyricsSource>): Either<AppError, Unit>

    fun observeSavedSongCount(): Flow<Int>

    suspend fun clearSavedLyrics(): Either<AppError, Unit>
}

interface LyricsRepository {
    fun observeLyrics(track: Track): Flow<TrackLyrics>

    suspend fun lookUpEverySource(track: Track)

    suspend fun retry(track: Track)

    suspend fun chooseSource(trackId: TrackId, source: LyricsSource): Either<AppError, Unit>

    suspend fun setOffset(trackId: TrackId, offsetMs: Long): Either<AppError, Unit>
}
