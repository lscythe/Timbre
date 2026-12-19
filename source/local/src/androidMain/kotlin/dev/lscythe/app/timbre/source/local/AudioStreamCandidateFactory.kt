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
import android.net.Uri
import dev.lscythe.app.timbre.extension.api.StreamCandidate

internal class AudioStreamCandidateFactory(private val context: Context) {
    fun create(
        contentUri: Uri,
        mimeType: String,
        fileSizeBytes: Long?,
        durationMs: Long?,
        fallbackBitrateKbps: Int?,
    ): StreamCandidate {
        val codec = inferCodecFromMimeType(mimeType)
        val probed =
            AndroidAudioStreamProber.probe(
                context = context,
                request =
                    StreamProbeRequest(
                        uri = contentUri,
                        codec = codec,
                        mimeType = mimeType,
                        fileSizeBytes = fileSizeBytes,
                        durationMs = durationMs,
                        fallbackBitrateKbps = fallbackBitrateKbps,
                    ),
            )
        return StreamCandidate(
            url = contentUri.toString(),
            codec = codec,
            mimeType = mimeType,
            sampleRateHz = probed.sampleRateHz,
            bitrateKbps = probed.bitrateKbps,
            bitDepth = probed.bitDepth,
            channelCount = probed.channelCount,
            containerFormat = probed.containerFormat,
            fileSizeBytes = fileSizeBytes,
            quality =
                AudioQualityInferrer.infer(
                    codec = codec,
                    sampleRateHz = probed.sampleRateHz,
                    bitDepth = probed.bitDepth,
                    bitrateKbps = probed.bitrateKbps,
                ),
        )
    }

    private fun inferCodecFromMimeType(mimeType: String): String {
        val normalized = mimeType.trim().lowercase()
        return MimeToCodec[normalized]
            ?: normalized.removePrefix(AUDIO_MIME_PREFIX).uppercase().ifBlank { UNKNOWN_CODEC }
    }

    private companion object {
        const val AUDIO_MIME_PREFIX = "audio/"
        const val UNKNOWN_CODEC = "UNKNOWN"

        val MimeToCodec =
            mapOf(
                "audio/flac" to "FLAC",
                "audio/x-flac" to "FLAC",
                "audio/alac" to "ALAC",
                "audio/wav" to "WAV",
                "audio/x-wav" to "WAV",
                "audio/vnd.wave" to "WAV",
                "audio/aiff" to "AIFF",
                "audio/x-aiff" to "AIFF",
                "audio/l16" to "PCM",
                "audio/pcm" to "PCM",
                "audio/mpeg" to "MP3",
                "audio/mp3" to "MP3",
                "audio/mp4" to "AAC",
                "audio/m4a" to "AAC",
                "audio/aac" to "AAC",
                "audio/aacp" to "AAC",
                "audio/ogg" to "VORBIS",
                "application/ogg" to "VORBIS",
                "audio/vorbis" to "VORBIS",
                "audio/opus" to "OPUS",
            )
    }
}
