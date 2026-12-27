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

package dev.lscythe.app.timbre.source.jellyfin

import arrow.core.Either
import arrow.core.flatMap
import arrow.core.right
import dev.lscythe.app.timbre.core.model.AudioCodecCatalog
import dev.lscythe.app.timbre.core.model.AudioQuality
import dev.lscythe.app.timbre.extension.api.ExtensionError
import dev.lscythe.app.timbre.extension.api.SourceAudioQuality
import dev.lscythe.app.timbre.extension.api.StreamCandidate

internal object JellyfinStreamPlanner {
    private const val AUDIO_STREAM_TYPE = "Audio"
    private const val CODEC_MP3 = "MP3"
    private const val CODEC_FLAC = "FLAC"
    private const val CODEC_ALAC = "ALAC"
    private const val CODEC_AAC = "AAC"
    private const val CODEC_OPUS = "OPUS"
    private const val CODEC_VORBIS = "VORBIS"
    private const val CODEC_WAV = "WAV"
    private const val MIME_MP3 = "audio/mpeg"
    private const val MIME_FLAC = "audio/flac"
    private const val MIME_ALAC = "audio/alac"
    private const val MIME_AAC = "audio/mp4"
    private const val MIME_OPUS = "audio/opus"
    private const val MIME_VORBIS = "audio/ogg"
    private const val MIME_WAV = "audio/wav"
    private const val HIGH_MAX_BITRATE_KBPS = 320
    private const val MEDIUM_MAX_BITRATE_KBPS = 192
    private const val LOW_MAX_BITRATE_KBPS = 128
    private const val BPS_PER_KBPS = 1_000

    private val CodecByToken: Map<String, String> =
        mapOf(
            "flac" to CODEC_FLAC,
            "mp3" to CODEC_MP3,
            "alac" to CODEC_ALAC,
            "aac" to CODEC_AAC,
            "m4a" to CODEC_AAC,
            "mp4" to CODEC_AAC,
            "opus" to CODEC_OPUS,
            "ogg" to CODEC_VORBIS,
            "vorbis" to CODEC_VORBIS,
            "wav" to CODEC_WAV,
        )

    private val MimeByCodec: Map<String, String> =
        mapOf(
            CODEC_FLAC to MIME_FLAC,
            CODEC_MP3 to MIME_MP3,
            CODEC_ALAC to MIME_ALAC,
            CODEC_AAC to MIME_AAC,
            CODEC_OPUS to MIME_OPUS,
            CODEC_VORBIS to MIME_VORBIS,
            CODEC_WAV to MIME_WAV,
        )

    suspend fun plan(
        item: JellyfinAudioItemDto,
        requestedQuality: SourceAudioQuality,
        apiClient: JellyfinApiClient,
    ): Either<ExtensionError, List<StreamCandidate>> {
        val source = item.mediaSources?.firstOrNull()
        val audioStream =
            source?.mediaStreams?.firstOrNull { stream ->
                stream.type.equals(AUDIO_STREAM_TYPE, ignoreCase = true)
            }
        val rawCodec = inferCodec(audioStream?.codec, source?.container)
        val bitrateKbps =
            (audioStream?.bitRate ?: source?.bitrate)
                ?.takeIf { rate -> rate > 0 }
                ?.div(BPS_PER_KBPS)
        val targetBitrate = targetBitrateFor(requestedQuality)
        val isTranscodeNeeded = shouldRequestTranscode(rawCodec, bitrateKbps, targetBitrate)

        return apiClient.buildDirectStreamUrl(item.id).flatMap { directUrl ->
            val directCandidate =
                buildDirectCandidate(
                    directUrl = directUrl,
                    source = source,
                    audioStream = audioStream,
                    codec = rawCodec,
                    bitrateKbps = bitrateKbps,
                )
            if (isTranscodeNeeded && targetBitrate != null) {
                apiClient
                    .buildUniversalStreamUrl(
                        itemId = item.id,
                        audioCodec = "opus",
                        maxBitrateKbps = targetBitrate,
                    )
                    .map { transcodedUrl ->
                        val transcodedCandidate =
                            StreamCandidate(
                                url = transcodedUrl,
                                codec = CODEC_OPUS,
                                mimeType = MIME_OPUS,
                                bitrateKbps = targetBitrate,
                                channelCount = audioStream?.channels?.takeIf { count -> count > 0 },
                                containerFormat = CODEC_OPUS,
                                quality = requestedQuality,
                            )
                        listOf(transcodedCandidate, directCandidate)
                    }
            } else {
                listOf(directCandidate).right()
            }
        }
    }

    fun inferCodec(streamCodec: String?, container: String?): String {
        val normalizedCodec = streamCodec?.trim()?.lowercase().orEmpty()
        if (normalizedCodec.isNotEmpty()) {
            return CodecByToken[normalizedCodec] ?: normalizedCodec.uppercase()
        }
        val normalizedContainer = container?.trim()?.lowercase().orEmpty()
        return CodecByToken[normalizedContainer] ?: CODEC_MP3
    }

    fun inferMimeType(codec: String): String = MimeByCodec[codec.uppercase()] ?: MIME_MP3

    private fun buildDirectCandidate(
        directUrl: String,
        source: JellyfinMediaSourceDto?,
        audioStream: JellyfinMediaStreamDto?,
        codec: String,
        bitrateKbps: Int?,
    ): StreamCandidate {
        val sampleRateHz = audioStream?.sampleRate?.takeIf { rate -> rate > 0 }
        val bitDepth = AudioCodecCatalog.effectiveBitDepth(codec, audioStream?.bitDepth)
        val quality =
            AudioCodecCatalog.classifyQuality(
                    codec = codec,
                    sampleRateHz = sampleRateHz,
                    bitDepth = bitDepth,
                    bitrateKbps = bitrateKbps,
                )
                .toSourceAudioQuality()
        return StreamCandidate(
            url = directUrl,
            codec = codec,
            mimeType = inferMimeType(codec),
            sampleRateHz = sampleRateHz,
            bitrateKbps = bitrateKbps,
            bitDepth = bitDepth,
            channelCount = audioStream?.channels?.takeIf { count -> count > 0 },
            containerFormat = source?.container?.trim()?.uppercase()?.ifEmpty { null } ?: codec,
            fileSizeBytes = source?.size?.takeIf { bytes -> bytes > 0L },
            quality = quality,
        )
    }

    private fun targetBitrateFor(quality: SourceAudioQuality): Int? =
        when (quality) {
            SourceAudioQuality.HIGH -> HIGH_MAX_BITRATE_KBPS
            SourceAudioQuality.MEDIUM -> MEDIUM_MAX_BITRATE_KBPS
            SourceAudioQuality.LOW -> LOW_MAX_BITRATE_KBPS
            SourceAudioQuality.AUTO,
            SourceAudioQuality.LOSSLESS,
            SourceAudioQuality.HI_RES_LOSSLESS,
            SourceAudioQuality.DOLBY_ATMOS -> null
        }

    private fun shouldRequestTranscode(
        rawCodec: String,
        sourceBitrateKbps: Int?,
        targetBitrateKbps: Int?,
    ): Boolean {
        if (targetBitrateKbps == null) {
            return false
        }
        val isLossless = AudioCodecCatalog.isLosslessCodec(rawCodec)
        val validSourceBitrate = sourceBitrateKbps?.takeIf { rate -> rate > 0 }
        return isLossless || validSourceBitrate == null || validSourceBitrate > targetBitrateKbps
    }

    private fun AudioQuality.toSourceAudioQuality(): SourceAudioQuality =
        when (this) {
            AudioQuality.AUTO -> SourceAudioQuality.AUTO
            AudioQuality.LOW -> SourceAudioQuality.LOW
            AudioQuality.MEDIUM -> SourceAudioQuality.MEDIUM
            AudioQuality.HIGH -> SourceAudioQuality.HIGH
            AudioQuality.LOSSLESS -> SourceAudioQuality.LOSSLESS
            AudioQuality.HI_RES_LOSSLESS -> SourceAudioQuality.HI_RES_LOSSLESS
            AudioQuality.DOLBY_ATMOS -> SourceAudioQuality.DOLBY_ATMOS
        }
}
