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
import arrow.core.getOrElse
import arrow.core.left
import arrow.core.right
import dev.lscythe.app.timbre.core.network.TimbreNetworkJson
import dev.lscythe.app.timbre.extension.api.ExtensionError
import io.ktor.client.HttpClient
import io.ktor.client.request.accept
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.URLBuilder
import io.ktor.http.appendPathSegments
import kotlinx.serialization.json.Json

class OpenSubsonicApiClient(
    private val httpClient: HttpClient,
    private val config: OpenSubsonicServerConfig,
    private val saltGenerator: () -> String = OpenSubsonicAuthSigner::generateSalt,
    private val json: Json = TimbreNetworkJson,
) {
    suspend fun ping(): Either<ExtensionError, OpenSubsonicPingInfo> =
        execute(OpenSubsonicEndpoints.PING).flatMap { response ->
            val isOpenSubsonic = response.isOpenSubsonic == true
            val extensions =
                if (isOpenSubsonic) {
                    fetchExtensions()
                } else {
                    emptyList()
                }
            OpenSubsonicPingInfo(
                    serverType = response.type,
                    serverVersion = response.serverVersion,
                    apiVersion = response.version,
                    isOpenSubsonic = isOpenSubsonic,
                    extensions = extensions,
                )
                .right()
        }

    suspend fun getAlbumList2(
        offset: Int,
        size: Int,
        type: String = DEFAULT_ALBUM_LIST_TYPE,
    ): Either<ExtensionError, List<SubsonicAlbumSummaryDto>> =
        execute(
                endpoint = OpenSubsonicEndpoints.GET_ALBUM_LIST_2,
                queryParams =
                    listOf(
                        "type" to type,
                        "offset" to offset.toString(),
                        "size" to size.toString(),
                    ),
            )
            .map { response -> response.albumList2?.album.orEmpty() }

    suspend fun getAlbum(albumId: String): Either<ExtensionError, SubsonicAlbumWithSongsDto> =
        execute(
                endpoint = OpenSubsonicEndpoints.GET_ALBUM,
                queryParams = listOf(PARAM_ID to albumId),
            )
            .flatMap { response ->
                response.album?.right()
                    ?: ExtensionError.NotFound("Album '$albumId' not found").left()
            }

    suspend fun getSong(songId: String): Either<ExtensionError, SubsonicSongDto> =
        execute(
                endpoint = OpenSubsonicEndpoints.GET_SONG,
                queryParams = listOf(PARAM_ID to songId),
            )
            .flatMap { response ->
                response.song?.right() ?: ExtensionError.NotFound("Song '$songId' not found").left()
            }

    suspend fun search3(
        query: String,
        songCount: Int,
        artistCount: Int = 0,
        albumCount: Int = 0,
    ): Either<ExtensionError, List<SubsonicSongDto>> =
        execute(
                endpoint = OpenSubsonicEndpoints.SEARCH_3,
                queryParams =
                    listOf(
                        "query" to query,
                        "songCount" to songCount.toString(),
                        "artistCount" to artistCount.toString(),
                        "albumCount" to albumCount.toString(),
                    ),
            )
            .map { response -> response.searchResult3?.song.orEmpty() }

    suspend fun buildStreamUrl(
        songId: String,
        maxBitRate: Int? = null,
        format: String? = null,
        estimateContentLength: Boolean = false,
    ): Either<ExtensionError, String> {
        val params = buildList {
            add(PARAM_ID to songId)
            if (maxBitRate != null && maxBitRate > 0) {
                add("maxBitRate" to maxBitRate.toString())
            }
            val normalizedFormat = format?.trim()
            if (!normalizedFormat.isNullOrEmpty()) {
                add("format" to normalizedFormat)
            }
            if (estimateContentLength) {
                add("estimateContentLength" to "true")
            }
        }
        return buildEndpointUrl(endpoint = OpenSubsonicEndpoints.STREAM, queryParams = params)
    }

    suspend fun buildCoverArtUrl(
        coverArtId: String,
        sizePx: Int? = null,
    ): Either<ExtensionError, String> {
        val params = buildList {
            add(PARAM_ID to coverArtId)
            if (sizePx != null && sizePx > 0) {
                add("size" to sizePx.toString())
            }
        }
        return buildEndpointUrl(
            endpoint = OpenSubsonicEndpoints.GET_COVER_ART,
            queryParams = params,
        )
    }

    private suspend fun fetchExtensions(): List<String> =
        execute(OpenSubsonicEndpoints.GET_EXTENSIONS)
            .fold(
                ifLeft = { emptyList() },
                ifRight = { response ->
                    response.openSubsonicExtensions
                        .orEmpty()
                        .asSequence()
                        .map { extension -> extension.name.trim() }
                        .filter(String::isNotEmpty)
                        .distinct()
                        .toList()
                },
            )

    private suspend fun execute(
        endpoint: String,
        queryParams: List<Pair<String, String>> = emptyList(),
    ): Either<ExtensionError, SubsonicResponseDto> =
        buildEndpointUrl(endpoint, queryParams).flatMap { url ->
            Either.catch {
                    val httpResponse = httpClient.get(url) { accept(ContentType.Application.Json) }
                    Triple(
                        httpResponse.status,
                        httpResponse.headers[HttpHeaders.RetryAfter],
                        httpResponse.bodyAsText(),
                    )
                }
                .mapLeft { exception ->
                    ExtensionError.Network(
                        message =
                            OpenSubsonicResponseParser.sanitizeExceptionMessage(
                                endpoint = endpoint,
                                rawMessage = exception.message,
                            ),
                        cause = exception,
                    )
                }
                .flatMap { (status, retryAfter, bodyText) ->
                    OpenSubsonicResponseParser.decodeAndValidate(
                        status = status,
                        retryAfterHeader = retryAfter,
                        bodyText = bodyText,
                        json = json,
                    )
                }
        }

    private suspend fun buildEndpointUrl(
        endpoint: String,
        queryParams: List<Pair<String, String>>,
    ): Either<ExtensionError, String> {
        val normalizedBase =
            OpenSubsonicUrlNormalizer.normalize(config.baseUrl).getOrElse { error ->
                return error.left()
            }
        val password =
            config.passwordProvider()
                ?: return ExtensionError.Unauthorized(
                        "Missing credentials for server '${config.displayName}'",
                    )
                    .left()
        val authParams =
            OpenSubsonicAuthSigner.sign(
                username = config.username,
                password = password,
                isLegacyAuthEnabled = config.isLegacyAuthEnabled,
                saltGenerator = saltGenerator,
            )
        val url =
            URLBuilder(normalizedBase)
                .apply {
                    appendPathSegments(REST_PATH_SEGMENT, endpoint)
                    authParams.forEach { (key, value) -> parameters.append(key, value) }
                    queryParams.forEach { (key, value) -> parameters.append(key, value) }
                }
                .buildString()
        return url.right()
    }

    private companion object {
        const val REST_PATH_SEGMENT = "rest"
        const val DEFAULT_ALBUM_LIST_TYPE = "alphabeticalByName"
        const val PARAM_ID = "id"
    }
}
