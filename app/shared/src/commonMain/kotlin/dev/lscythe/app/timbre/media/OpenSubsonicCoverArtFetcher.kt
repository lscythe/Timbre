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

package dev.lscythe.app.timbre.media

import coil3.ImageLoader
import coil3.Uri
import coil3.decode.DataSource
import coil3.decode.ImageSource
import coil3.disk.DiskCache
import coil3.fetch.FetchResult
import coil3.fetch.Fetcher
import coil3.fetch.SourceFetchResult
import coil3.request.Options
import coil3.size.Dimension
import dev.lscythe.app.timbre.data.server.ServerSourceCoordinator
import dev.lscythe.app.timbre.source.jellyfin.JellyfinArtworkUri
import dev.lscythe.app.timbre.source.opensubsonic.OpenSubsonicArtworkUri
import dev.lscythe.app.timbre.source.opensubsonic.ParsedCoverArtUri
import dev.lscythe.app.timbre.source.plex.PlexArtworkUri
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.readRawBytes
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import okio.Buffer
import okio.IOException
import okio.use

/**
 * Coil [Fetcher] that resolves credential-free `timbre-subsonic://` artwork URIs at fetch time into
 * ephemeral signed `getCoverArt.view` requests, caching bytes in Coil's [DiskCache] under the
 * credential-free URI without leaking credentials into cache keys or exception messages.
 */
class OpenSubsonicCoverArtFetcher(
    private val parsedUri: ParsedCoverArtUri,
    private val rawUri: String,
    private val options: Options,
    private val diskCache: DiskCache?,
    private val httpClient: HttpClient,
    private val serverSourceCoordinator: ServerSourceCoordinator,
) : Fetcher {

    private val imageSourceOf: (ByteArray) -> ImageSource = ::bufferedImageSource

    override suspend fun fetch(): FetchResult? {
        val requestedSizePx = resolveRequestedSizePx(options)
        val diskCacheKey = options.diskCacheKey ?: "$rawUri?size=$requestedSizePx"

        readFromDiskCache(diskCacheKey)?.let { cachedResult ->
            return cachedResult
        }

        val signedUrl =
            serverSourceCoordinator.resolveCoverArtUrl(
                accountId = parsedUri.accountId,
                coverArtId = parsedUri.coverArtId,
                sizePx = requestedSizePx,
            ) ?: return null

        val response = executeRequest(signedUrl)
        val mimeType = response.contentType()?.withoutParameters()?.toString()
        validateResponse(response = response, mimeType = mimeType)

        val bytes = readBytesSafely(response)
        if (bytes.isEmpty()) {
            throw IOException("OpenSubsonic cover art response was empty")
        }

        writeToDiskCache(diskCacheKey, bytes)
        return SourceFetchResult(
            source = imageSourceOf(bytes),
            mimeType = mimeType,
            dataSource = DataSource.NETWORK,
        )
    }

    private fun readFromDiskCache(cacheKey: String): SourceFetchResult? {
        if (!options.diskCachePolicy.readEnabled) {
            return null
        }
        val cache = diskCache ?: return null
        val bytes =
            cache.openSnapshot(cacheKey)?.use { snapshot ->
                cache.fileSystem.read(snapshot.data) { readByteArray() }
            } ?: return null
        return SourceFetchResult(
            source = imageSourceOf(bytes),
            mimeType = null,
            dataSource = DataSource.DISK,
        )
    }

    private fun writeToDiskCache(cacheKey: String, bytes: ByteArray) {
        if (!options.diskCachePolicy.writeEnabled) {
            return
        }
        val cache = diskCache ?: return
        val editor = cache.openEditor(cacheKey) ?: return
        try {
            bytes.withBuffer { buffer -> cache.fileSystem.write(editor.data) { writeAll(buffer) } }
            editor.commit()
        } catch (_: Exception) {
            try {
                editor.abort()
            } catch (_: Exception) {
                // Best-effort abort; the in-memory buffer still serves this fetch.
            }
        }
    }

    private fun bufferedImageSource(bytes: ByteArray): ImageSource =
        bytes.withBuffer(::imageSourceOfBuffer)

    private fun imageSourceOfBuffer(buffer: Buffer): ImageSource =
        ImageSource(source = buffer, fileSystem = options.fileSystem)

    private fun validateResponse(response: HttpResponse, mimeType: String?) {
        if (!response.status.isSuccess()) {
            throw IOException(
                "OpenSubsonic cover art request failed with HTTP ${response.status.value}",
            )
        }
        if (mimeType != null && isNonImageContentType(mimeType)) {
            throw IOException("OpenSubsonic cover art request returned non-image response")
        }
    }

    private suspend fun executeRequest(signedUrl: String): HttpResponse =
        try {
            httpClient.get(signedUrl)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Exception) {
            throw IOException("Failed to fetch OpenSubsonic cover art")
        }

    private suspend fun readBytesSafely(response: HttpResponse): ByteArray =
        try {
            response.readRawBytes()
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Exception) {
            throw IOException("Failed to read OpenSubsonic cover art bytes")
        }

    private fun resolveRequestedSizePx(options: Options): Int {
        val widthPx = options.size.width.toPixelsOrZero()
        val heightPx = options.size.height.toPixelsOrZero()
        val largestDimension = maxOf(widthPx, heightPx)
        return maxOf(largestDimension, DEFAULT_COVER_ART_SIZE_PX)
    }

    private fun Dimension.toPixelsOrZero(): Int =
        when (this) {
            is Dimension.Pixels -> px
            Dimension.Undefined -> 0
        }

    private fun isNonImageContentType(mimeType: String): Boolean {
        val normalized = mimeType.lowercase()
        return normalized.startsWith("application/json") ||
            normalized.startsWith("application/xml") ||
            normalized.startsWith("text/")
    }

    class Factory(
        private val httpClient: HttpClient,
        private val serverSourceCoordinator: ServerSourceCoordinator,
    ) : Fetcher.Factory<Uri> {
        override fun create(
            data: Uri,
            options: Options,
            imageLoader: ImageLoader,
        ): Fetcher? {
            val rawUri = data.toString()
            val parsed =
                when (data.scheme) {
                    OpenSubsonicArtworkUri.SCHEME -> OpenSubsonicArtworkUri.parse(rawUri)
                    JellyfinArtworkUri.SCHEME ->
                        JellyfinArtworkUri.parse(rawUri)?.let { jf ->
                            ParsedCoverArtUri(
                                accountId = jf.accountId,
                                coverArtId = jf.toCoverArtToken(),
                            )
                        }
                    PlexArtworkUri.SCHEME ->
                        PlexArtworkUri.parse(rawUri)?.let { plex ->
                            ParsedCoverArtUri(
                                accountId = plex.accountId,
                                coverArtId = plex.thumbPath,
                            )
                        }
                    else -> null
                } ?: return null
            return OpenSubsonicCoverArtFetcher(
                parsedUri = parsed,
                rawUri = rawUri,
                options = options,
                diskCache = imageLoader.diskCache,
                httpClient = httpClient,
                serverSourceCoordinator = serverSourceCoordinator,
            )
        }
    }

    private companion object {
        const val DEFAULT_COVER_ART_SIZE_PX = 512
    }
}

private inline fun <T> ByteArray.withBuffer(block: (Buffer) -> T): T =
    Buffer().write(this).use(block)
