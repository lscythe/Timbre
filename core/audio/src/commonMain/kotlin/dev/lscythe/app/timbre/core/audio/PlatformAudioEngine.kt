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

package dev.lscythe.app.timbre.core.audio

import arrow.core.Either
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.model.AudioDeviceCapabilities
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

enum class SkipDirection {
    NEXT,
    PREVIOUS,
}

/** Platform playback backend contract implemented per target platform. */
interface PlatformAudioEngine {
    val capabilities: AudioDeviceCapabilities

    val events: Flow<AudioEngineEvent>

    val skipRequests: Flow<SkipDirection>
        get() = emptyFlow()

    suspend fun loadAndPlay(stream: ResolvedAudioStream): Either<AppError.Playback, Unit>

    fun play()

    fun pause()

    fun seekTo(positionMs: Long)

    fun stop()

    fun clear() = stop()

    fun release()
}
