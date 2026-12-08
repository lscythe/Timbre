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
            "audio/aiff",
            "audio/dsf",
        )

    private val ALIASES_BY_CANONICAL_MIME_TYPE: Map<String, Set<String>> =
        mapOf(
            "audio/flac" to setOf("audio/x-flac"),
            "audio/mpeg" to setOf("audio/mp3", "audio/x-mp3", "audio/mpeg3", "audio/x-mpeg"),
            "audio/opus" to setOf("audio/x-opus"),
            "audio/ogg" to setOf("application/ogg", "audio/x-ogg"),
            "audio/wav" to setOf("audio/x-wav", "audio/wave", "audio/vnd.wave"),
            "audio/aac" to setOf("audio/aacp", "audio/x-aac"),
            "audio/mp4" to setOf("audio/x-m4a", "audio/m4a"),
            "audio/aiff" to setOf("audio/x-aiff"),
        )

    private val CANONICAL_MIME_TYPE_BY_ALIAS: Map<String, String> =
        ALIASES_BY_CANONICAL_MIME_TYPE.flatMap { [canonical, aliases] ->
                aliases.map { alias -> alias to canonical }
            }
            .toMap()

    fun selectDecoder(
        format: StreamFormat,
        capabilities: AudioDeviceCapabilities,
    ): Either<UnsupportedStreamFormat, DecoderKind> {
        val mime = canonicalMimeType(format.mimeType)
        val isNativeSampleRateSupported =
            format.sampleRateHz == null || format.sampleRateHz <= capabilities.maxNativeSampleRateHz
        val isNativeCodecSupported =
            capabilities.nativeCodecs.matches(mime) &&
                isNativeSampleRateSupported &&
                (!format.isDolbyAtmos || capabilities.isDolbyAtmosSupported)

        return when {
            isNativeCodecSupported -> DecoderKind.PLATFORM_NATIVE.right()
            capabilities.isBuiltinFfmpegAvailable &&
                !format.isDolbyAtmos &&
                FFMPEG_SUPPORTED_MIME_TYPES.matches(mime) -> DecoderKind.BUILTIN_FFMPEG.right()
            capabilities.thirdPartyDecoderCodecs.matches(mime) ->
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

    private fun canonicalMimeType(mimeType: String): String =
        mimeType.trim().lowercase().let { normalized ->
            CANONICAL_MIME_TYPE_BY_ALIAS[normalized] ?: normalized
        }

    private fun Set<String>.matches(canonicalMime: String): Boolean = any { supported ->
        canonicalMimeType(supported) == canonicalMime
    }
}
