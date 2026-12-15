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

import android.content.Context
import android.media.MediaExtractor
import android.media.MediaFormat
import android.os.Build
import androidx.annotation.OptIn as AndroidxOptIn
import androidx.annotation.RequiresApi
import androidx.core.net.toUri
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import arrow.core.Either
import dev.lscythe.app.timbre.core.common.AppDispatchers
import dev.lscythe.app.timbre.core.model.AudioCodecCatalog
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal data class LiveBitrateSamplerConfig(
    val streamUrl: String,
    val scope: CoroutineScope,
    val dispatchers: AppDispatchers,
    val intervalMs: Long,
    val readPositionIfActive: () -> Long?,
    val onSampled: (Int) -> Unit,
)

/** Extracts real audio format and instantaneous VBR bitrate telemetry for [Media3AudioEngine]. */
internal object Media3StreamTelemetry {
    private const val BITS_PER_KILOBIT = 1_000
    private const val BITS_PER_BYTE = 8L
    private const val MICROS_PER_MILLI = 1_000L
    private const val VBR_WINDOW_MICROS = 1_000_000L
    private const val MIN_WINDOW_MICROS = 150_000L
    private const val MAX_PACKETS_PER_WINDOW = 256
    private const val AUDIO_MIME_PREFIX = "audio/"
    private const val PCM_8_BIT = 8
    private const val PCM_16_BIT = 16
    private const val PCM_24_BIT = 24
    private const val PCM_32_BIT = 32

    private val MimeToCodec =
        mapOf(
            "audio/flac" to "FLAC",
            "audio/x-flac" to "FLAC",
            "audio/alac" to "ALAC",
            "audio/raw" to "PCM",
            "audio/wav" to "WAV",
            "audio/mpeg" to "MP3",
            "audio/mp4a-latm" to "AAC",
            "audio/aac" to "AAC",
            "audio/opus" to "OPUS",
            "audio/vorbis" to "VORBIS",
        )

    @AndroidxOptIn(UnstableApi::class)
    fun extractFromTracks(
        tracks: Tracks,
        fallbackCodec: String,
    ): AudioEngineEvent.StreamTelemetryUpdated? {
        val audioFormat = findSelectedAudioFormat(tracks) ?: return null
        val codec = inferCodec(audioFormat.sampleMimeType) ?: fallbackCodec
        val sampleRateHz = audioFormat.sampleRate.takeIf { it > 0 }
        val channelCount = audioFormat.channelCount.takeIf { it > 0 }
        val rawBitDepth = pcmEncodingToBitDepth(audioFormat.pcmEncoding)
        val bitDepth = AudioCodecCatalog.effectiveBitDepth(codec, rawBitDepth)
        val averageBitrateKbps =
            audioFormat.averageBitrate.takeIf { it > 0 }?.div(BITS_PER_KILOBIT)?.takeIf { it > 0 }
        val peakOrCurrentBitrateKbps =
            audioFormat.bitrate.takeIf { it > 0 }?.div(BITS_PER_KILOBIT)?.takeIf { it > 0 }
        val containerFormat = inferContainer(audioFormat.containerMimeType)

        return AudioEngineEvent.StreamTelemetryUpdated(
            codec = codec,
            sampleRateHz = sampleRateHz,
            bitDepth = bitDepth,
            channelCount = channelCount,
            bitrateKbps = averageBitrateKbps ?: peakOrCurrentBitrateKbps,
            containerFormat = containerFormat,
        )
    }

    /**
     * Measures the real instantaneous bitrate (in kbps) across a ~1 second packet window at
     * [positionMs] for local audio URIs (`content://` or `file://`).
     */
    fun sampleLocalInstantaneousBitrateKbps(
        context: Context,
        url: String,
        positionMs: Long,
    ): Int? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return null
        val isLocalUri =
            url.startsWith("content://", ignoreCase = true) ||
                url.startsWith("file://", ignoreCase = true)
        if (!isLocalUri) return null
        val extractor = MediaExtractor()
        return try {
            Either.catch {
                    extractor.setDataSource(context, url.toUri(), null)
                    val trackIndex = findAudioTrackIndex(extractor)
                    if (trackIndex < 0) return@catch null
                    extractor.selectTrack(trackIndex)
                    val targetUs = positionMs.coerceAtLeast(0L) * MICROS_PER_MILLI
                    extractor.seekTo(targetUs, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
                    measureWindowBitrateKbps(extractor)
                }
                .getOrNull()
        } finally {
            extractor.release()
        }
    }

    fun launchLiveBitrateSampler(
        context: Context,
        config: LiveBitrateSamplerConfig,
    ): Job =
        config.scope.launch(config.dispatchers.main) {
            while (isActive) {
                val positionMs = config.readPositionIfActive()
                if (positionMs != null) {
                    val sampledKbps =
                        withContext(config.dispatchers.io) {
                            sampleLocalInstantaneousBitrateKbps(
                                context = context,
                                url = config.streamUrl,
                                positionMs = positionMs,
                            )
                        }
                    if (sampledKbps != null) {
                        config.onSampled(sampledKbps)
                    }
                }
                delay(config.intervalMs.milliseconds)
            }
        }

    @RequiresApi(Build.VERSION_CODES.P)
    private fun measureWindowBitrateKbps(extractor: MediaExtractor): Int? {
        val firstTimeUs = extractor.sampleTime
        if (firstTimeUs < 0L) return null
        var totalBytes = 0L
        var lastTimeUs = firstTimeUs
        var packetCount = 0
        var isSampling = true
        while (isSampling && packetCount < MAX_PACKETS_PER_WINDOW) {
            val sampleSize = extractor.sampleSize
            val sampleTime = extractor.sampleTime
            if (sampleSize <= 0L || sampleTime < 0L) {
                isSampling = false
            } else {
                totalBytes += sampleSize
                lastTimeUs = sampleTime
                packetCount++
                val hasReachedWindow = lastTimeUs - firstTimeUs >= VBR_WINDOW_MICROS
                isSampling = !hasReachedWindow && extractor.advance()
            }
        }
        val elapsedUs = lastTimeUs - firstTimeUs
        if (elapsedUs < MIN_WINDOW_MICROS || totalBytes <= 0L) return null
        val kbps = totalBytes * BITS_PER_BYTE * BITS_PER_KILOBIT / elapsedUs
        return kbps.toInt().takeIf { it > 0 }
    }

    private fun findAudioTrackIndex(extractor: MediaExtractor): Int {
        for (index in 0 until extractor.trackCount) {
            val mime = extractor.getTrackFormat(index).getString(MediaFormat.KEY_MIME)
            if (mime != null && mime.startsWith(AUDIO_MIME_PREFIX, ignoreCase = true)) {
                return index
            }
        }
        return -1
    }

    private fun findSelectedAudioFormat(tracks: Tracks): Format? {
        for (group in tracks.groups) {
            if (group.type != C.TRACK_TYPE_AUDIO) continue
            for (index in 0 until group.length) {
                if (group.isTrackSelected(index)) {
                    return group.getTrackFormat(index)
                }
            }
            if (group.length > 0) {
                return group.getTrackFormat(0)
            }
        }
        return null
    }

    private fun inferCodec(mimeType: String?): String? {
        val normalized = mimeType?.trim()?.lowercase() ?: return null
        return MimeToCodec[normalized]
    }

    private fun inferContainer(containerMimeType: String?): String? {
        val normalized = containerMimeType?.trim()?.lowercase() ?: return null
        return when (normalized) {
            "audio/flac", "audio/x-flac" -> "FLAC"
            "audio/mp4", "video/mp4" -> "MP4"
            "audio/mpeg" -> "MPEG"
            "audio/ogg", "application/ogg" -> "OGG"
            "audio/wav", "audio/x-wav" -> "WAV"
            "audio/x-matroska", "audio/webm" -> "MKV"
            else -> null
        }
    }

    @AndroidxOptIn(UnstableApi::class)
    private fun pcmEncodingToBitDepth(encoding: Int): Int? =
        when (encoding) {
            C.ENCODING_PCM_8BIT -> PCM_8_BIT
            C.ENCODING_PCM_16BIT, C.ENCODING_PCM_16BIT_BIG_ENDIAN -> PCM_16_BIT
            C.ENCODING_PCM_24BIT, C.ENCODING_PCM_24BIT_BIG_ENDIAN -> PCM_24_BIT
            C.ENCODING_PCM_32BIT,
            C.ENCODING_PCM_32BIT_BIG_ENDIAN,
            C.ENCODING_PCM_FLOAT -> PCM_32_BIT
            else -> null
        }
}
