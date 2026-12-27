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
import dev.lscythe.app.timbre.extension.api.CatalogMusicSource
import dev.lscythe.app.timbre.extension.api.CatalogScan
import dev.lscythe.app.timbre.extension.api.ExtensionCapability
import dev.lscythe.app.timbre.extension.api.ExtensionError
import dev.lscythe.app.timbre.extension.api.ExtensionManifest
import dev.lscythe.app.timbre.extension.api.ScanCoverage
import dev.lscythe.app.timbre.extension.api.SourceAudioQuality
import dev.lscythe.app.timbre.extension.api.SourceTrack
import dev.lscythe.app.timbre.extension.api.StreamCandidate

class JellyfinMusicSource(
    private val config: JellyfinServerConfig,
    private val apiClient: JellyfinApiClient,
) : CatalogMusicSource {
    override val manifest: ExtensionManifest =
        ExtensionManifest(
            id = JellyfinSourceIds.forAccount(config.accountId),
            name = config.displayName,
            version = SOURCE_VERSION,
            apiVersion = ExtensionManifest.CURRENT_API_VERSION,
            author = SOURCE_AUTHOR,
            capabilities =
                setOf(
                    ExtensionCapability.BROWSE_LIBRARY,
                    ExtensionCapability.SEARCH,
                    ExtensionCapability.STREAM_AUDIO,
                ),
            isBuiltIn = true,
        )

    override suspend fun scanCatalog(): Either<ExtensionError, CatalogScan> {
        val collected = mutableListOf<JellyfinAudioItemDto>()
        val seenIds = mutableSetOf<String>()
        var startIndex = 0
        var hasMore = true

        while (hasMore) {
            val page =
                when (val result = apiClient.getAudioItems(startIndex, PAGE_SIZE)) {
                    is Either.Left -> {
                        return result
                    }
                    is Either.Right -> {
                        result.value
                    }
                }
            val newItems =
                page.items.filter { item -> item.id.isNotBlank() && seenIds.add(item.id) }
            collected += newItems
            startIndex += page.items.size
            hasMore = newItems.isNotEmpty() && startIndex < page.totalRecordCount
        }
        val tracks = collected.map(::mapTrack)
        val coverage =
            if (tracks.isEmpty()) ScanCoverage.Only(emptySet()) else ScanCoverage.Complete
        return CatalogScan(tracks = tracks, coverage = coverage).right()
    }

    override suspend fun search(
        query: String,
        limit: Int,
    ): Either<ExtensionError, List<SourceTrack>> {
        val normalized = query.trim()
        if (normalized.isEmpty() || limit <= 0) {
            return emptyList<SourceTrack>().right()
        }
        return apiClient
            .getAudioItems(startIndex = 0, limit = limit, searchTerm = normalized)
            .map { page ->
                page.items
                    .asSequence()
                    .filter { item -> item.id.isNotBlank() }
                    .map(::mapTrack)
                    .distinctBy(SourceTrack::providerTrackId)
                    .take(limit)
                    .toList()
            }
    }

    override suspend fun resolveStreams(
        providerTrackId: String,
        requestedQuality: SourceAudioQuality,
    ): Either<ExtensionError, List<StreamCandidate>> =
        apiClient.getAudioItem(providerTrackId).flatMap { item ->
            JellyfinStreamPlanner.plan(item, requestedQuality, apiClient)
        }

    private fun mapTrack(item: JellyfinAudioItemDto): SourceTrack {
        val source = item.mediaSources?.firstOrNull()
        val audioStream =
            source?.mediaStreams?.firstOrNull { stream ->
                stream.type.equals(AUDIO_STREAM_TYPE, ignoreCase = true)
            }
        val codec = JellyfinStreamPlanner.inferCodec(audioStream?.codec, source?.container)
        val artworkUri = resolveArtworkUri(item)
        val artistName =
            item.artists?.firstOrNull { name -> name.isNotBlank() }
                ?: item.albumArtist?.takeIf(String::isNotBlank)
                ?: UNKNOWN_ARTIST
        val bitrateKbps =
            (audioStream?.bitRate ?: source?.bitrate)
                ?.takeIf { rate -> rate > 0 }
                ?.div(BPS_PER_KBPS)
        return SourceTrack(
            providerTrackId = item.id,
            title = item.name?.takeIf(String::isNotBlank) ?: item.id,
            artistName = artistName,
            albumTitle = item.album?.takeIf(String::isNotBlank),
            albumArtistName = item.albumArtist?.takeIf(String::isNotBlank),
            trackNumber = item.indexNumber?.takeIf { track -> track > 0 },
            discNumber = item.parentIndexNumber?.takeIf { disc -> disc > 0 },
            durationMs = (item.runTimeTicks ?: 0L).coerceAtLeast(0L) / TICKS_PER_MILLI,
            releaseYear = item.productionYear?.takeIf { year -> year > 0 },
            artworkUri = artworkUri,
            genres =
                item.genres
                    .orEmpty()
                    .asSequence()
                    .map(String::trim)
                    .filter(String::isNotEmpty)
                    .distinctBy(String::lowercase)
                    .toList(),
            uri = "jellyfin://${config.accountId}/item/${item.id}",
            mimeType = JellyfinStreamPlanner.inferMimeType(codec),
            sampleRateHz = audioStream?.sampleRate?.takeIf { rate -> rate > 0 },
            bitrateKbps = bitrateKbps,
            bitDepth = AudioCodecCatalog.effectiveBitDepth(codec, audioStream?.bitDepth),
            fileSizeBytes = source?.size?.takeIf { bytes -> bytes > 0L },
            recordingMbid = item.providerIds?.get("MusicBrainzTrack")?.takeIf(String::isNotBlank),
        )
    }

    private fun resolveArtworkUri(item: JellyfinAudioItemDto): String? {
        val primaryTag = item.imageTags?.get("Primary")?.takeIf(String::isNotBlank)
        if (primaryTag != null) {
            return JellyfinArtworkUri.encode(config.accountId, item.id, primaryTag)
        }
        val albumId = item.albumId?.takeIf(String::isNotBlank) ?: return null
        val albumTag = item.albumPrimaryImageTag?.takeIf(String::isNotBlank)
        return JellyfinArtworkUri.encode(config.accountId, albumId, albumTag)
    }

    private companion object {
        const val PAGE_SIZE = 500
        const val TICKS_PER_MILLI = 10_000L
        const val BPS_PER_KBPS = 1_000
        const val AUDIO_STREAM_TYPE = "Audio"
        const val SOURCE_VERSION = "1.0.0"
        const val SOURCE_AUTHOR = "Timbre"
        const val UNKNOWN_ARTIST = "Unknown Artist"
    }
}
