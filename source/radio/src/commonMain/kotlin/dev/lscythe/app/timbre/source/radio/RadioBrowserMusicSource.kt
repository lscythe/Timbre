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

package dev.lscythe.app.timbre.source.radio

import arrow.core.Either
import arrow.core.left
import arrow.core.right
import dev.lscythe.app.timbre.extension.api.ExtensionCapability
import dev.lscythe.app.timbre.extension.api.ExtensionError
import dev.lscythe.app.timbre.extension.api.ExtensionManifest
import dev.lscythe.app.timbre.extension.api.MusicSource
import dev.lscythe.app.timbre.extension.api.SourceAudioQuality
import dev.lscythe.app.timbre.extension.api.SourceTrack
import dev.lscythe.app.timbre.extension.api.StreamCandidate

class RadioBrowserMusicSource(
    private val apiClient: RadioBrowserApiClient,
) : MusicSource {
    private val registeredStreams = mutableMapOf<String, RegisteredRadioStream>()

    override val manifest: ExtensionManifest =
        ExtensionManifest(
            id = RadioSourceIds.ID,
            name = "Live Radio",
            version = SOURCE_VERSION,
            apiVersion = ExtensionManifest.CURRENT_API_VERSION,
            author = SOURCE_AUTHOR,
            capabilities = setOf(ExtensionCapability.SEARCH, ExtensionCapability.STREAM_AUDIO),
            isBuiltIn = true,
        )

    fun registerStationStream(
        stationId: String,
        streamUrl: String,
        codec: String,
        bitrateKbps: Int?,
    ) {
        if (stationId.isNotBlank() && streamUrl.isNotBlank()) {
            registeredStreams[stationId] =
                RegisteredRadioStream(
                    streamUrl = streamUrl,
                    codec = normalizeCodec(codec),
                    bitrateKbps = bitrateKbps,
                )
        }
    }

    override suspend fun search(
        query: String,
        limit: Int,
    ): Either<ExtensionError, List<SourceTrack>> {
        val normalized = query.trim()
        if (normalized.isEmpty() || limit <= 0) {
            return emptyList<SourceTrack>().right()
        }
        return apiClient.searchByName(normalized, limit).map { stations ->
            stations
                .asSequence()
                .filter(RadioBrowserStationDto::isPlayable)
                .map { dto ->
                    val streamUrl = dto.bestStreamUrl()
                    val knownBitrate = dto.bitrate.takeIf { rate -> rate > 0 }
                    registerStationStream(dto.stationUuid, streamUrl, dto.codec, knownBitrate)
                    SourceTrack(
                        providerTrackId = dto.stationUuid,
                        title = dto.name.trim().ifEmpty { dto.stationUuid },
                        artistName = dto.country.trim().ifEmpty { "Live Radio" },
                        albumTitle = dto.state.trim().ifEmpty { null },
                        durationMs = 0L,
                        artworkUri = dto.artworkUrl(),
                        uri = streamUrl,
                        mimeType = mimeTypeFor(normalizeCodec(dto.codec)),
                        bitrateKbps = knownBitrate,
                    )
                }
                .take(limit)
                .toList()
        }
    }

    override suspend fun resolveStreams(
        providerTrackId: String,
        requestedQuality: SourceAudioQuality,
    ): Either<ExtensionError, List<StreamCandidate>> {
        val registered = registeredStreams[providerTrackId]
        val resolvedUrl =
            registered?.streamUrl
                ?: providerTrackId.takeIf { id ->
                    id.startsWith("http://") || id.startsWith("https://")
                }
                ?: return ExtensionError.NotFound("Radio station '$providerTrackId' not found")
                    .left()
        val codec = registered?.codec ?: DEFAULT_CODEC
        return listOf(
                StreamCandidate(
                    url = resolvedUrl,
                    codec = codec,
                    mimeType = mimeTypeFor(codec),
                    bitrateKbps = registered?.bitrateKbps,
                    containerFormat = codec,
                    quality = SourceAudioQuality.HIGH,
                ),
            )
            .right()
    }

    private fun normalizeCodec(raw: String): String {
        val upper = raw.trim().uppercase()
        return when {
            upper.contains("AAC") -> "AAC"
            upper.contains("OGG") || upper.contains("VORBIS") -> "VORBIS"
            upper.contains("OPUS") -> "OPUS"
            upper.contains("FLAC") -> "FLAC"
            else -> DEFAULT_CODEC
        }
    }

    private fun mimeTypeFor(codec: String): String =
        when (codec) {
            "AAC" -> "audio/aac"
            "VORBIS" -> "audio/ogg"
            "OPUS" -> "audio/opus"
            "FLAC" -> "audio/flac"
            else -> "audio/mpeg"
        }

    private data class RegisteredRadioStream(
        val streamUrl: String,
        val codec: String,
        val bitrateKbps: Int?,
    )

    private companion object {
        const val DEFAULT_CODEC = "MP3"
        const val SOURCE_VERSION = "1.0.0"
        const val SOURCE_AUTHOR = "Timbre"
    }
}
