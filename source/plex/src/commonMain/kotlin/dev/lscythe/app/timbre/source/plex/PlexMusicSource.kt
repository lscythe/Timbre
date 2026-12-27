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

package dev.lscythe.app.timbre.source.plex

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

class PlexMusicSource(
    private val config: PlexServerConfig,
    private val apiClient: PlexApiClient,
) : CatalogMusicSource {
    override val manifest: ExtensionManifest =
        ExtensionManifest(
            id = PlexSourceIds.forAccount(config.accountId),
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

    override suspend fun scanCatalog(): Either<ExtensionError, CatalogScan> =
        apiClient.getMusicSections().flatMap { sections ->
            val collected = mutableListOf<PlexTrackDto>()
            val seenIds = mutableSetOf<String>()
            for (section in sections) {
                val result = collectSectionTracks(section.key, seenIds, collected)
                if (result is Either.Left) {
                    return@flatMap result
                }
            }
            val tracks = collected.map(::mapTrack)
            val coverage =
                if (tracks.isEmpty()) ScanCoverage.Only(emptySet()) else ScanCoverage.Complete
            CatalogScan(tracks = tracks, coverage = coverage).right()
        }

    override suspend fun search(
        query: String,
        limit: Int,
    ): Either<ExtensionError, List<SourceTrack>> {
        val normalized = query.trim()
        if (normalized.isEmpty() || limit <= 0) {
            return emptyList<SourceTrack>().right()
        }
        return apiClient.getMusicSections().flatMap { sections ->
            val results = mutableListOf<SourceTrack>()
            val seenIds = mutableSetOf<String>()
            for (section in sections) {
                if (results.size >= limit) {
                    break
                }
                val page =
                    when (
                        val result =
                            apiClient.getSectionTracks(
                                sectionKey = section.key,
                                start = 0,
                                size = limit - results.size,
                                titleQuery = normalized,
                            )
                    ) {
                        is Either.Left -> {
                            return@flatMap result
                        }
                        is Either.Right -> {
                            result.value
                        }
                    }
                page.metadata
                    .asSequence()
                    .filter { item -> item.ratingKey.isNotBlank() && seenIds.add(item.ratingKey) }
                    .map(::mapTrack)
                    .forEach(results::add)
            }
            results.take(limit).right()
        }
    }

    override suspend fun resolveStreams(
        providerTrackId: String,
        requestedQuality: SourceAudioQuality,
    ): Either<ExtensionError, List<StreamCandidate>> =
        apiClient.getTrackMetadata(providerTrackId).flatMap { track ->
            PlexStreamPlanner.plan(track, requestedQuality, apiClient)
        }

    private suspend fun collectSectionTracks(
        sectionKey: String,
        seenIds: MutableSet<String>,
        collected: MutableList<PlexTrackDto>,
    ): Either<ExtensionError, Unit> {
        var start = 0
        var hasMore = true
        while (hasMore) {
            val page =
                when (val result = apiClient.getSectionTracks(sectionKey, start, PAGE_SIZE)) {
                    is Either.Left -> {
                        return result
                    }
                    is Either.Right -> {
                        result.value
                    }
                }
            val newItems =
                page.metadata.filter { item ->
                    item.ratingKey.isNotBlank() && seenIds.add(item.ratingKey)
                }
            collected += newItems
            start += page.metadata.size
            val expectedTotal = if (page.totalSize > 0) page.totalSize else page.size
            hasMore = newItems.isNotEmpty() && start < expectedTotal
        }
        return Unit.right()
    }

    private fun mapTrack(track: PlexTrackDto): SourceTrack {
        val media = track.media.firstOrNull()
        val part = media?.parts?.firstOrNull()
        val audioStream =
            part?.streams?.firstOrNull { stream -> stream.streamType == AUDIO_STREAM_TYPE }
        val codec =
            PlexStreamPlanner.inferCodec(
                audioStream?.codec ?: media?.audioCodec,
                part?.container ?: media?.container,
            )
        val thumbPath =
            track.thumb?.takeIf(String::isNotBlank) ?: track.parentThumb?.takeIf(String::isNotBlank)
        val artworkUri = thumbPath?.let { path -> PlexArtworkUri.encode(config.accountId, path) }
        val artistName =
            track.originalTitle?.takeIf(String::isNotBlank)
                ?: track.grandparentTitle?.takeIf(String::isNotBlank)
                ?: UNKNOWN_ARTIST
        return SourceTrack(
            providerTrackId = track.ratingKey,
            title = track.title?.takeIf(String::isNotBlank) ?: track.ratingKey,
            artistName = artistName,
            albumTitle = track.parentTitle?.takeIf(String::isNotBlank),
            albumArtistName = track.grandparentTitle?.takeIf(String::isNotBlank),
            trackNumber = track.index?.takeIf { number -> number > 0 },
            discNumber = track.parentIndex?.takeIf { disc -> disc > 0 },
            durationMs = (track.durationMs ?: 0L).coerceAtLeast(0L),
            releaseYear = (track.year ?: track.parentYear)?.takeIf { year -> year > 0 },
            artworkUri = artworkUri,
            uri = "plex://${config.accountId}/track/${track.ratingKey}",
            mimeType = PlexStreamPlanner.inferMimeType(codec),
            sampleRateHz = audioStream?.samplingRateHz?.takeIf { rate -> rate > 0 },
            bitrateKbps =
                (audioStream?.bitrateKbps ?: media?.bitrateKbps)?.takeIf { rate -> rate > 0 },
            bitDepth = AudioCodecCatalog.effectiveBitDepth(codec, audioStream?.bitDepth),
            fileSizeBytes = part?.sizeBytes?.takeIf { bytes -> bytes > 0L },
        )
    }

    private companion object {
        const val PAGE_SIZE = 500
        const val AUDIO_STREAM_TYPE = 2
        const val SOURCE_VERSION = "1.0.0"
        const val SOURCE_AUTHOR = "Timbre"
        const val UNKNOWN_ARTIST = "Unknown Artist"
    }
}
