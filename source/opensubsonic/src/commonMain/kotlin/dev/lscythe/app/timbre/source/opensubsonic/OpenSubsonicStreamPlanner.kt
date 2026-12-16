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

package dev.lscythe.app.timbre.source.opensubsonic

import arrow.core.Either
import arrow.core.flatMap
import arrow.core.right
import dev.lscythe.app.timbre.core.model.AudioCodecCatalog
import dev.lscythe.app.timbre.core.model.AudioQuality
import dev.lscythe.app.timbre.extension.api.ExtensionError
import dev.lscythe.app.timbre.extension.api.SourceAudioQuality
import dev.lscythe.app.timbre.extension.api.StreamCandidate

internal object OpenSubsonicStreamPlanner {
    private const val FORMAT_RAW = "raw"
    private const val FORMAT_MP3 = "mp3"
    private const val CODEC_MP3 = "MP3"
    private const val CODEC_FLAC = "FLAC"
    private const val CODEC_ALAC = "ALAC"
    private const val CODEC_AAC = "AAC"
    private const val CODEC_OPUS = "OPUS"
    private const val CODEC_VORBIS = "VORBIS"
    private const val CODEC_WAV = "WAV"
    private const val CODEC_AIFF = "AIFF"
    private const val CODEC_DSD = "DSD"
    private const val CODEC_PCM = "PCM"
    private const val MIME_MP3 = "audio/mpeg"
    private const val MIME_FLAC = "audio/flac"
    private const val MIME_ALAC = "audio/alac"
    private const val MIME_AAC = "audio/mp4"
    private const val MIME_OPUS = "audio/opus"
    private const val MIME_VORBIS = "audio/ogg"
    private const val MIME_WAV = "audio/wav"
    private const val MIME_AIFF = "audio/aiff"
    private const val MIME_DSD = "audio/dsf"
    private const val HIGH_MAX_BITRATE_KBPS = 320
    private const val MEDIUM_MAX_BITRATE_KBPS = 192
    private const val LOW_MAX_BITRATE_KBPS = 128

    private val CodecBySuffix: Map<String, String> =
        mapOf(
            "flac" to CODEC_FLAC,
            "mp3" to CODEC_MP3,
            "alac" to CODEC_ALAC,
            "m4a" to CODEC_AAC,
            "mp4" to CODEC_AAC,
            "aac" to CODEC_AAC,
            "opus" to CODEC_OPUS,
            "ogg" to CODEC_VORBIS,
            "oga" to CODEC_VORBIS,
            "wav" to CODEC_WAV,
            "aif" to CODEC_AIFF,
            "aiff" to CODEC_AIFF,
            "dsf" to CODEC_DSD,
            "dff" to CODEC_DSD,
            "pcm" to CODEC_PCM,
        )

    private val CodecByMimeType: Map<String, String> =
        mapOf(
            MIME_FLAC to CODEC_FLAC,
            "audio/x-flac" to CODEC_FLAC,
            MIME_MP3 to CODEC_MP3,
            "audio/mp3" to CODEC_MP3,
            MIME_ALAC to CODEC_ALAC,
            MIME_AAC to CODEC_AAC,
            "audio/aac" to CODEC_AAC,
            "audio/x-m4a" to CODEC_AAC,
            "audio/mp4a-latm" to CODEC_AAC,
            MIME_OPUS to CODEC_OPUS,
            "audio/x-opus" to CODEC_OPUS,
            MIME_VORBIS to CODEC_VORBIS,
            "audio/vorbis" to CODEC_VORBIS,
            MIME_WAV to CODEC_WAV,
            "audio/x-wav" to CODEC_WAV,
            MIME_AIFF to CODEC_AIFF,
            "audio/x-aiff" to CODEC_AIFF,
            MIME_DSD to CODEC_DSD,
        )

    private val MimeTypeByCodec: Map<String, String> =
        mapOf(
            CODEC_FLAC to MIME_FLAC,
            CODEC_MP3 to MIME_MP3,
            CODEC_ALAC to MIME_ALAC,
            CODEC_AAC to MIME_AAC,
            CODEC_OPUS to MIME_OPUS,
            CODEC_VORBIS to MIME_VORBIS,
            CODEC_WAV to MIME_WAV,
            CODEC_AIFF to MIME_AIFF,
            CODEC_DSD to MIME_DSD,
        )

    suspend fun plan(
        song: SubsonicSongDto,
        requestedQuality: SourceAudioQuality,
        apiClient: OpenSubsonicApiClient,
    ): Either<ExtensionError, List<StreamCandidate>> {
        val rawCodec = inferCodec(song.suffix, song.contentType)
        val rawMimeType = inferMimeType(song.contentType, rawCodec)
        val targetBitrate = targetBitrateFor(requestedQuality)
        val isTranscodeRequested = shouldRequestTranscode(rawCodec, song.bitRate, targetBitrate)

        return apiClient.buildStreamUrl(songId = song.id, format = FORMAT_RAW).flatMap { rawUrl ->
            val rawCandidate = buildRawCandidate(song, rawUrl, rawCodec, rawMimeType)
            if (isTranscodeRequested && targetBitrate != null) {
                apiClient
                    .buildStreamUrl(
                        songId = song.id,
                        maxBitRate = targetBitrate,
                        format = FORMAT_MP3,
                        estimateContentLength = true,
                    )
                    .map { transcodedUrl ->
                        val transcodedCandidate =
                            StreamCandidate(
                                url = transcodedUrl,
                                codec = CODEC_MP3,
                                mimeType = MIME_MP3,
                                bitrateKbps = targetBitrate,
                                channelCount = song.channelCount?.takeIf { count -> count > 0 },
                                containerFormat = CODEC_MP3,
                                quality = requestedQuality,
                            )
                        listOf(transcodedCandidate, rawCandidate)
                    }
            } else {
                listOf(rawCandidate).right()
            }
        }
    }

    fun inferCodec(suffix: String?, contentType: String?): String {
        val normalizedMime = contentType?.substringBefore(';')?.trim()?.lowercase().orEmpty()
        if (normalizedMime == MIME_ALAC) {
            return CODEC_ALAC
        }
        val normalizedSuffix = suffix?.trim()?.lowercase().orEmpty()
        if (normalizedSuffix.isNotEmpty()) {
            return CodecBySuffix[normalizedSuffix] ?: normalizedSuffix.uppercase()
        }
        return CodecByMimeType[normalizedMime] ?: CODEC_MP3
    }

    fun inferMimeType(contentType: String?, codec: String): String {
        val explicitMime = contentType?.substringBefore(';')?.trim().orEmpty()
        return explicitMime.ifEmpty { MimeTypeByCodec[codec.uppercase()] ?: MIME_MP3 }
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

    private fun buildRawCandidate(
        song: SubsonicSongDto,
        rawUrl: String,
        codec: String,
        mimeType: String,
    ): StreamCandidate {
        val sampleRateHz = song.samplingRate?.takeIf { rate -> rate > 0 }
        val bitDepth = AudioCodecCatalog.effectiveBitDepth(codec, song.bitDepth)
        val bitrateKbps = song.bitRate?.takeIf { rate -> rate > 0 }
        val quality =
            AudioCodecCatalog.classifyQuality(
                    codec = codec,
                    sampleRateHz = sampleRateHz,
                    bitDepth = bitDepth,
                    bitrateKbps = bitrateKbps,
                )
                .toSourceAudioQuality()
        return StreamCandidate(
            url = rawUrl,
            codec = codec,
            mimeType = mimeType,
            sampleRateHz = sampleRateHz,
            bitrateKbps = bitrateKbps,
            bitDepth = bitDepth,
            channelCount = song.channelCount?.takeIf { count -> count > 0 },
            containerFormat = song.suffix?.trim()?.uppercase()?.ifEmpty { null } ?: codec,
            fileSizeBytes = song.size?.takeIf { bytes -> bytes > 0L },
            quality = quality,
        )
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
