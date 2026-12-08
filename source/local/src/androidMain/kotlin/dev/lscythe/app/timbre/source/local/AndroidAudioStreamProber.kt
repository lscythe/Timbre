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

package dev.lscythe.app.timbre.source.local

import android.content.Context
import android.media.AudioFormat
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.os.Build
import arrow.core.Either
import dev.lscythe.app.timbre.core.model.AudioCodecCatalog
import java.io.InputStream

internal data class StreamProbeRequest(
    val uri: Uri,
    val codec: String,
    val mimeType: String,
    val fileSizeBytes: Long?,
    val durationMs: Long?,
    val fallbackBitrateKbps: Int?,
)

internal data class ProbedAudioStream(
    val sampleRateHz: Int?,
    val bitDepth: Int?,
    val channelCount: Int?,
    val bitrateKbps: Int?,
    val containerFormat: String?,
)

/**
 * Probes an Android local content [Uri] for real technical audio metadata (`sampleRateHz`,
 * `bitDepth` for lossless codecs, `channelCount`, `bitrateKbps`, and `containerFormat`).
 */
internal object AndroidAudioStreamProber {
    private const val AUDIO_MIME_PREFIX = "audio/"
    private const val BITS_PER_KILOBIT = 1_000
    private const val BITS_PER_BYTE = 8L
    private const val KEY_BITS_PER_SAMPLE = "bits-per-sample"
    private const val FLAC_HEADER_MIN_BYTES = 42
    private const val FLAC_STREAMINFO_OFFSET = 8
    private const val FLAC_BLOCK_TYPE_MASK = 0x7F
    private const val FLAC_STREAMINFO_BLOCK_TYPE = 0
    private const val BYTE_MASK = 0xFF
    private const val PCM_8_BIT = 8
    private const val PCM_16_BIT = 16
    private const val PCM_24_BIT = 24
    private const val PCM_32_BIT = 32

    fun probe(
        context: Context,
        request: StreamProbeRequest,
    ): ProbedAudioStream {
        val isLossless = AudioCodecCatalog.isLosslessCodec(request.codec)
        val flacInfo =
            if (request.codec.equals("FLAC", ignoreCase = true)) {
                readFlacStreamInfo(context, request.uri)
            } else {
                null
            }
        val extractorInfo = readMediaExtractorInfo(context, request.uri)
        val sampleRateHz = flacInfo?.sampleRateHz ?: extractorInfo?.sampleRateHz
        val channelCount = flacInfo?.channelCount ?: extractorInfo?.channelCount
        val rawBitDepth = flacInfo?.bitDepth ?: extractorInfo?.bitDepth
        val bitDepth = if (isLossless) rawBitDepth?.takeIf { it > 0 } else null
        val computedAverageKbps =
            computeAverageBitrateKbps(request.fileSizeBytes, request.durationMs)
        val bitrateKbps =
            request.fallbackBitrateKbps?.takeIf { it > 0 }
                ?: extractorInfo?.bitrateKbps?.takeIf { it > 0 }
                ?: computedAverageKbps
        val containerFormat = inferContainerFormat(request.codec, request.mimeType)

        return ProbedAudioStream(
            sampleRateHz = sampleRateHz,
            bitDepth = bitDepth,
            channelCount = channelCount,
            bitrateKbps = bitrateKbps,
            containerFormat = containerFormat,
        )
    }

    private fun readMediaExtractorInfo(context: Context, uri: Uri): ExtractorProbe? {
        val extractor = MediaExtractor()
        return try {
            Either.catch {
                    extractor.setDataSource(context, uri, null)
                    val audioFormat = findFirstAudioFormat(extractor) ?: return@catch null
                    val sampleRateHz = audioFormat.readIntOrNull(MediaFormat.KEY_SAMPLE_RATE)
                    val channelCount = audioFormat.readIntOrNull(MediaFormat.KEY_CHANNEL_COUNT)
                    val bitrateKbps =
                        audioFormat
                            .readIntOrNull(MediaFormat.KEY_BIT_RATE)
                            ?.let { bps -> bps / BITS_PER_KILOBIT }
                            ?.takeIf { it > 0 }
                    val bitDepth = readBitDepth(audioFormat)
                    ExtractorProbe(
                        sampleRateHz = sampleRateHz,
                        bitDepth = bitDepth,
                        channelCount = channelCount,
                        bitrateKbps = bitrateKbps,
                    )
                }
                .getOrNull()
        } finally {
            extractor.release()
        }
    }

    private fun findFirstAudioFormat(extractor: MediaExtractor): MediaFormat? {
        for (index in 0 until extractor.trackCount) {
            val format = extractor.getTrackFormat(index)
            val mime = format.getString(MediaFormat.KEY_MIME)
            if (mime != null && mime.startsWith(AUDIO_MIME_PREFIX, ignoreCase = true)) {
                return format
            }
        }
        return null
    }

    private fun readBitDepth(format: MediaFormat): Int? {
        format.readIntOrNull(KEY_BITS_PER_SAMPLE)?.let { bits ->
            return bits
        }
        val pcmEncoding =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                format.readIntOrNull(MediaFormat.KEY_PCM_ENCODING)
            } else {
                null
            }
        return pcmEncoding?.let(::pcmEncodingToBitDepth)
    }

    private fun pcmEncodingToBitDepth(encoding: Int): Int? =
        when (encoding) {
            AudioFormat.ENCODING_PCM_8BIT -> PCM_8_BIT
            AudioFormat.ENCODING_PCM_16BIT -> PCM_16_BIT
            AudioFormat.ENCODING_PCM_FLOAT -> PCM_32_BIT
            else ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    when (encoding) {
                        AudioFormat.ENCODING_PCM_24BIT_PACKED -> PCM_24_BIT
                        AudioFormat.ENCODING_PCM_32BIT -> PCM_32_BIT
                        else -> null
                    }
                } else {
                    null
                }
        }

    private fun readFlacStreamInfo(context: Context, uri: Uri): FlacStreamInfo? =
        Either.catch {
                val header = ByteArray(FLAC_HEADER_MIN_BYTES)
                val bytesRead =
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        readFully(stream, header)
                    } ?: 0
                if (bytesRead < FLAC_HEADER_MIN_BYTES || !isFlacStreamInfoHeader(header)) {
                    return@catch null
                }

                val b10 = header[FLAC_STREAMINFO_OFFSET + 10].toInt() and BYTE_MASK
                val b11 = header[FLAC_STREAMINFO_OFFSET + 11].toInt() and BYTE_MASK
                val b12 = header[FLAC_STREAMINFO_OFFSET + 12].toInt() and BYTE_MASK
                val b13 = header[FLAC_STREAMINFO_OFFSET + 13].toInt() and BYTE_MASK

                val sampleRateHigh = b10 shl 12
                val sampleRateMid = b11 shl 4
                val sampleRateLow = b12 ushr 4
                val sampleRateHz = sampleRateHigh or sampleRateMid or sampleRateLow
                val channelBits = b12 ushr 1
                val channelCount = (channelBits and 0x07) + 1
                val depthBit = b12 and 0x01
                val depthHigh = depthBit shl 4
                val depthLow = b13 ushr 4
                val bitDepth = (depthHigh or depthLow) + 1
                FlacStreamInfo(
                    sampleRateHz = sampleRateHz.takeIf { it > 0 },
                    bitDepth = bitDepth.takeIf { it > 0 },
                    channelCount = channelCount.takeIf { it > 0 },
                )
            }
            .getOrNull()

    private fun isFlacStreamInfoHeader(header: ByteArray): Boolean {
        val hasFlacMagic =
            header[0] == 'f'.code.toByte() &&
                header[1] == 'L'.code.toByte() &&
                header[2] == 'a'.code.toByte() &&
                header[3] == 'C'.code.toByte()
        val blockType = header[4].toInt() and FLAC_BLOCK_TYPE_MASK
        return hasFlacMagic && blockType == FLAC_STREAMINFO_BLOCK_TYPE
    }

    private fun readFully(stream: InputStream, buffer: ByteArray): Int {
        var total = 0
        while (total < buffer.size) {
            val read = stream.read(buffer, total, buffer.size - total)
            if (read <= 0) break
            total += read
        }
        return total
    }

    private fun computeAverageBitrateKbps(fileSizeBytes: Long?, durationMs: Long?): Int? {
        val validSize = fileSizeBytes?.takeIf { it > 0L } ?: return null
        val validDuration = durationMs?.takeIf { it > 0L } ?: return null
        val kbps = validSize * BITS_PER_BYTE / validDuration
        return kbps.toInt().takeIf { it > 0 }
    }

    private fun inferContainerFormat(codec: String, mimeType: String): String {
        val normalizedMime = mimeType.trim().lowercase()
        return when (normalizedMime) {
            "audio/flac", "audio/x-flac" -> "FLAC"
            "audio/mp4", "audio/m4a", "audio/alac" -> "MP4"
            "audio/mpeg", "audio/mp3" -> "MPEG"
            "audio/ogg", "application/ogg", "audio/vorbis", "audio/opus" -> "OGG"
            "audio/wav", "audio/x-wav", "audio/vnd.wave" -> "WAV"
            "audio/aiff", "audio/x-aiff" -> "AIFF"
            else -> codec.uppercase()
        }
    }

    private fun MediaFormat.readIntOrNull(key: String): Int? =
        if (containsKey(key)) {
            runCatching { getInteger(key) }.getOrNull()?.takeIf { it > 0 }
        } else {
            null
        }

    private data class ExtractorProbe(
        val sampleRateHz: Int?,
        val bitDepth: Int?,
        val channelCount: Int?,
        val bitrateKbps: Int?,
    )

    private data class FlacStreamInfo(
        val sampleRateHz: Int?,
        val bitDepth: Int?,
        val channelCount: Int?,
    )
}
