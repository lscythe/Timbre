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

package dev.lscythe.app.timbre.core.model

import arrow.core.Either
import arrow.core.left
import arrow.core.right

object DecoderSelectionResolver {
    val FFMPEG_SUPPORTED_MIME_TYPES: Set<String> =
        setOf(
            "audio/flac",
            "audio/alac",
            "audio/mp4a-latm",
            "audio/mpeg",
            "audio/opus",
            "audio/vorbis",
            "audio/wav",
            "audio/x-wav",
            "audio/aiff",
            "audio/dsf",
        )

    fun selectDecoder(
        format: StreamFormat,
        capabilities: AudioDeviceCapabilities,
    ): Either<UnsupportedStreamFormat, DecoderKind> {
        val normalizedMime = format.mimeType.lowercase()
        val isNativeSampleRateSupported =
            format.sampleRateHz == null || format.sampleRateHz <= capabilities.maxNativeSampleRateHz
        val isNativeCodecSupported =
            normalizedMime in capabilities.nativeCodecs &&
                isNativeSampleRateSupported &&
                (!format.isDolbyAtmos || capabilities.isDolbyAtmosSupported)

        return when {
            isNativeCodecSupported -> DecoderKind.PLATFORM_NATIVE.right()
            capabilities.isBuiltinFfmpegAvailable &&
                !format.isDolbyAtmos &&
                normalizedMime in FFMPEG_SUPPORTED_MIME_TYPES -> DecoderKind.BUILTIN_FFMPEG.right()
            normalizedMime in capabilities.thirdPartyDecoderCodecs ->
                DecoderKind.THIRD_PARTY_MODULE.right()
            else ->
                UnsupportedStreamFormat(
                        codec = format.codec,
                        mimeType = format.mimeType,
                        sampleRateHz = format.sampleRateHz,
                    )
                    .left()
        }
    }
}
