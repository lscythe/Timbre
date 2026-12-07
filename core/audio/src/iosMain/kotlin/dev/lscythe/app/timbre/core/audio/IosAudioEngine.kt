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
import arrow.core.left
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.model.AudioDeviceCapabilities
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

/** Placeholder iOS [PlatformAudioEngine] awaiting native AVAudioEngine integration. */
class IosAudioEngine : PlatformAudioEngine {
    override val capabilities: AudioDeviceCapabilities =
        AudioDeviceCapabilities(
            nativeCodecs = NATIVE_CODECS,
            maxNativeSampleRateHz = MAX_NATIVE_SAMPLE_RATE_HZ,
            isDolbyAtmosSupported = false,
            isBuiltinFfmpegAvailable = false,
        )

    override val events: Flow<AudioEngineEvent> = emptyFlow()

    override suspend fun loadAndPlay(stream: ResolvedAudioStream): Either<AppError.Playback, Unit> =
        AppError.Playback.UnsupportedCodec(
                codec = stream.streamInfo.codec,
                sampleRateHz = stream.streamInfo.sampleRateHz,
                message = UNSUPPORTED_MESSAGE,
            )
            .left()

    override fun play() = Unit

    override fun pause() = Unit

    override fun seekTo(positionMs: Long) = Unit

    override fun stop() = Unit

    override fun release() = Unit

    companion object {
        private val NATIVE_CODECS: Set<String> =
            setOf(
                "audio/mp4",
                "audio/aac",
                "audio/mpeg",
                "audio/flac",
                "audio/wav",
                "audio/alac",
            )
        private const val MAX_NATIVE_SAMPLE_RATE_HZ: Int = 192_000
        private const val UNSUPPORTED_MESSAGE: String =
            "iOS audio playback backend is not yet implemented"
    }
}
