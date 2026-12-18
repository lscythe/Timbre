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
import arrow.core.left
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
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

class OpenSubsonicMusicSource(
    private val config: OpenSubsonicServerConfig,
    private val apiClient: OpenSubsonicApiClient,
    private val maxAlbumConcurrency: Int = DEFAULT_ALBUM_CONCURRENCY,
) : CatalogMusicSource {
    override val manifest: ExtensionManifest =
        ExtensionManifest(
            id = OpenSubsonicSourceIds.forAccount(config.accountId),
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
        fetchAllAlbumSummaries().flatMap { summaries ->
            fetchAlbumDetails(summaries).map { albums ->
                val tracks =
                    albums
                        .flatMap { album ->
                            album.song.orEmpty().map { song -> mapTrack(song, album) }
                        }
                        .distinctBy(SourceTrack::providerTrackId)
                CatalogScan(tracks = tracks, coverage = coverageOf(tracks))
            }
        }

    private fun coverageOf(tracks: List<SourceTrack>): ScanCoverage =
        if (tracks.isEmpty()) ScanCoverage.Only(emptySet()) else ScanCoverage.Complete

    override suspend fun search(
        query: String,
        limit: Int,
    ): Either<ExtensionError, List<SourceTrack>> {
        val normalizedQuery = query.trim()
        if (normalizedQuery.isEmpty() || limit <= 0) {
            return emptyList<SourceTrack>().right()
        }
        return apiClient.search3(query = normalizedQuery, songCount = limit).map { songs ->
            songs
                .asSequence()
                .map { song -> mapTrack(song, album = null) }
                .distinctBy(SourceTrack::providerTrackId)
                .take(limit)
                .toList()
        }
    }

    override suspend fun resolveStreams(
        providerTrackId: String,
        requestedQuality: SourceAudioQuality,
    ): Either<ExtensionError, List<StreamCandidate>> =
        apiClient.getSong(providerTrackId).flatMap { song ->
            OpenSubsonicStreamPlanner.plan(song, requestedQuality, apiClient)
        }

    private suspend fun fetchAllAlbumSummaries():
        Either<ExtensionError, List<SubsonicAlbumSummaryDto>> {
        val collected = mutableListOf<SubsonicAlbumSummaryDto>()
        val seenIds = mutableSetOf<String>()
        var offset = 0
        var hasMore = true

        while (hasMore) {
            val pageResult = apiClient.getAlbumList2(offset = offset, size = ALBUM_PAGE_SIZE)
            val page =
                when (pageResult) {
                    is Either.Left -> return pageResult
                    is Either.Right -> pageResult.value
                }
            val newAlbums = page.filter { album -> seenIds.add(album.id) }
            collected += newAlbums
            offset += page.size
            hasMore = newAlbums.isNotEmpty()
        }
        return collected.right()
    }

    private suspend fun fetchAlbumDetails(
        summaries: List<SubsonicAlbumSummaryDto>,
    ): Either<ExtensionError, List<SubsonicAlbumWithSongsDto>> {
        val semaphore = Semaphore(maxAlbumConcurrency.coerceAtLeast(1))
        return try {
            val albums = coroutineScope {
                summaries
                    .map { summary ->
                        async {
                            semaphore.withPermit {
                                when (val result = apiClient.getAlbum(summary.id)) {
                                    is Either.Left -> throw AlbumFetchAbortException(result.value)
                                    is Either.Right -> result.value
                                }
                            }
                        }
                    }
                    .awaitAll()
            }
            albums.right()
        } catch (abort: AlbumFetchAbortException) {
            abort.error.left()
        }
    }

    private fun mapTrack(
        song: SubsonicSongDto,
        album: SubsonicAlbumWithSongsDto?,
    ): SourceTrack {
        val codec = OpenSubsonicStreamPlanner.inferCodec(song.suffix, song.contentType)
        val coverArtId = firstNonBlank(song.coverArt, album?.coverArt)
        val artworkUri = coverArtId?.let { id ->
            OpenSubsonicArtworkUri.encode(config.accountId, id)
        }
        val releaseYear =
            song.year?.takeIf { year -> year > 0 } ?: album?.year?.takeIf { year -> year > 0 }
        return SourceTrack(
            providerTrackId = song.id,
            title = firstNonBlank(song.title) ?: song.id,
            artistName =
                firstNonBlank(song.displayArtist, song.artist, album?.artist) ?: UNKNOWN_ARTIST,
            albumTitle = firstNonBlank(song.album, album?.name, album?.title),
            albumArtistName =
                firstNonBlank(song.displayAlbumArtist, song.albumArtist, album?.artist),
            trackNumber = song.track?.takeIf { track -> track > 0 },
            discNumber = song.discNumber?.takeIf { disc -> disc > 0 },
            durationMs = (song.duration ?: 0).coerceAtLeast(0).toLong() * MILLIS_PER_SECOND,
            releaseYear = releaseYear,
            artworkUri = artworkUri,
            genres = extractGenres(song, album),
            uri = "opensubsonic://${config.accountId}/song/${song.id}",
            mimeType = OpenSubsonicStreamPlanner.inferMimeType(song.contentType, codec),
            sampleRateHz = song.samplingRate?.takeIf { rate -> rate > 0 },
            bitrateKbps = song.bitRate?.takeIf { rate -> rate > 0 },
            bitDepth = AudioCodecCatalog.effectiveBitDepth(codec, song.bitDepth),
            fileSizeBytes = song.size?.takeIf { bytes -> bytes > 0L },
            recordingMbid = firstNonBlank(song.musicBrainzId),
            isrc = song.isrc.orEmpty().firstNotNullOfOrNull { code -> firstNonBlank(code) },
        )
    }

    private fun extractGenres(
        song: SubsonicSongDto,
        album: SubsonicAlbumWithSongsDto?,
    ): List<String> {
        val songGenres = collectGenres(song.genres, song.genre)
        return songGenres.ifEmpty { collectGenres(album?.genres, album?.genre) }
    }

    private fun collectGenres(
        genreList: List<SubsonicGenreDto>?,
        legacyGenre: String?,
    ): List<String> = buildList {
        genreList.orEmpty().forEach { dto -> add(dto.name) }
        if (legacyGenre != null) {
            add(legacyGenre)
        }
    }
        .asSequence()
        .map(String::trim)
        .filter(String::isNotEmpty)
        .distinctBy(String::lowercase)
        .toList()

    private fun firstNonBlank(vararg values: String?): String? =
        values.firstNotNullOfOrNull { value ->
            value?.trim()?.takeIf(String::isNotEmpty)
        }

    private class AlbumFetchAbortException(val error: ExtensionError) : RuntimeException()

    private companion object {
        const val ALBUM_PAGE_SIZE = 500
        const val DEFAULT_ALBUM_CONCURRENCY = 8
        const val MILLIS_PER_SECOND = 1_000L
        const val SOURCE_VERSION = "1.0.0"
        const val SOURCE_AUTHOR = "Timbre"
        const val UNKNOWN_ARTIST = "Unknown Artist"
    }
}
