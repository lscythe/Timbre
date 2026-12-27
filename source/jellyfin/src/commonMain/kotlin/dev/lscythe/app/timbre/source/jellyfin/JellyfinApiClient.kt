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
import arrow.core.left
import arrow.core.right
import dev.lscythe.app.timbre.core.network.TimbreNetworkJson
import dev.lscythe.app.timbre.extension.api.ExtensionError
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.URLBuilder
import io.ktor.http.contentType
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json

class JellyfinApiClient(
    private val httpClient: HttpClient,
    private val config: JellyfinServerConfig,
    private val json: Json = TimbreNetworkJson,
) {
    private val sessionMutex = Mutex()
    private var cachedSession: JellyfinSession? = null

    suspend fun ping(): Either<ExtensionError, JellyfinPingInfo> =
        authenticate(forceRefresh = false).flatMap {
            fetchPublicInfo()
        }

    suspend fun getAudioItems(
        startIndex: Int,
        limit: Int,
        searchTerm: String? = null,
    ): Either<ExtensionError, JellyfinItemsResponseDto> = executeAuthenticated { session ->
        val response =
            httpClient.get(
                endpointUrl(JellyfinEndpoints.userItemsPath(session.userId)),
            ) {
                header(
                    JellyfinEndpoints.AUTH_HEADER,
                    JellyfinEndpoints.buildAuthorizationHeader(
                        config.accountId,
                        session.accessToken,
                    ),
                )
                parameter("IncludeItemTypes", "Audio")
                parameter("Recursive", "true")
                parameter("Fields", ITEM_FIELDS)
                parameter("SortBy", "SortName")
                parameter("StartIndex", startIndex)
                parameter("Limit", limit)
                if (!searchTerm.isNullOrBlank()) {
                    parameter("SearchTerm", searchTerm)
                }
            }
        decodeResponse(response)
    }

    suspend fun getAudioItem(itemId: String): Either<ExtensionError, JellyfinAudioItemDto> =
        executeAuthenticated { session ->
            val path = JellyfinEndpoints.userItemDetailPath(session.userId, itemId)
            val response =
                httpClient.get(endpointUrl(path)) {
                    header(
                        JellyfinEndpoints.AUTH_HEADER,
                        JellyfinEndpoints.buildAuthorizationHeader(
                            config.accountId,
                            session.accessToken,
                        ),
                    )
                    parameter("Fields", ITEM_FIELDS)
                }
            decodeResponse(response)
        }

    suspend fun buildCoverArtUrl(
        itemId: String,
        sizePx: Int? = null,
        tag: String? = null,
    ): Either<ExtensionError, String> =
        authenticate(forceRefresh = false).map { session ->
            val path = JellyfinEndpoints.itemPrimaryImagePath(itemId)
            URLBuilder(endpointUrl(path))
                .apply {
                    parameters.append("api_key", session.accessToken)
                    if (sizePx != null && sizePx > 0) {
                        parameters.append("maxWidth", sizePx.toString())
                        parameters.append("maxHeight", sizePx.toString())
                    }
                    if (!tag.isNullOrBlank()) {
                        parameters.append("tag", tag)
                    }
                }
                .buildString()
        }

    suspend fun buildDirectStreamUrl(itemId: String): Either<ExtensionError, String> =
        authenticate(forceRefresh = false).map { session ->
            val path = JellyfinEndpoints.audioStreamPath(itemId)
            URLBuilder(endpointUrl(path))
                .apply {
                    parameters.append("static", "true")
                    parameters.append("api_key", session.accessToken)
                }
                .buildString()
        }

    suspend fun buildUniversalStreamUrl(
        itemId: String,
        audioCodec: String,
        maxBitrateKbps: Int,
    ): Either<ExtensionError, String> =
        authenticate(forceRefresh = false).map { session ->
            val path = JellyfinEndpoints.audioUniversalPath(itemId)
            URLBuilder(endpointUrl(path))
                .apply {
                    parameters.append("UserId", session.userId)
                    parameters.append("DeviceId", config.accountId)
                    parameters.append("Container", "opus,mp3,aac")
                    parameters.append("AudioCodec", audioCodec)
                    parameters.append(
                        "MaxStreamingBitrate",
                        (maxBitrateKbps * BPS_PER_KBPS).toString(),
                    )
                    parameters.append("api_key", session.accessToken)
                }
                .buildString()
        }

    private suspend fun fetchPublicInfo(): Either<ExtensionError, JellyfinPingInfo> = performSafe {
        val response = httpClient.get(endpointUrl(JellyfinEndpoints.SYSTEM_INFO_PUBLIC_PATH))
        decodeResponse<JellyfinPublicInfoDto>(response).map { dto ->
            JellyfinPingInfo(
                serverName = dto.serverName,
                serverVersion = dto.version,
                productName = dto.productName,
            )
        }
    }

    private suspend fun <T> executeAuthenticated(
        request: suspend (JellyfinSession) -> Either<ExtensionError, T>,
    ): Either<ExtensionError, T> {
        val firstSession =
            when (val result = authenticate(forceRefresh = false)) {
                is Either.Left -> {
                    return result
                }
                is Either.Right -> {
                    result.value
                }
            }
        val firstAttempt = performSafe { request(firstSession) }
        if (firstAttempt !is Either.Left || firstAttempt.value !is ExtensionError.Unauthorized) {
            return firstAttempt
        }
        val refreshed =
            when (val result = authenticate(forceRefresh = true)) {
                is Either.Left -> {
                    return result
                }
                is Either.Right -> {
                    result.value
                }
            }
        return performSafe { request(refreshed) }
    }

    private suspend fun authenticate(
        forceRefresh: Boolean,
    ): Either<ExtensionError, JellyfinSession> = sessionMutex.withLock {
        if (!forceRefresh) {
            cachedSession?.let { existing ->
                return@withLock existing.right()
            }
        }
        val password =
            config.passwordProvider()
                ?: return@withLock ExtensionError.Unauthorized(
                        "Password is required for '${config.displayName}'",
                    )
                    .left()
        val payload =
            json.encodeToString(
                JellyfinAuthRequest(username = config.username, password = password),
            )
        performSafe {
            val response =
                httpClient.post(endpointUrl(JellyfinEndpoints.AUTH_BY_NAME_PATH)) {
                    contentType(ContentType.Application.Json)
                    header(
                        JellyfinEndpoints.AUTH_HEADER,
                        JellyfinEndpoints.buildAuthorizationHeader(config.accountId),
                    )
                    setBody(payload)
                }
            decodeResponse<JellyfinAuthResponse>(response).flatMap { auth ->
                val userId = auth.user?.id.orEmpty()
                if (auth.accessToken.isBlank() || userId.isBlank()) {
                    ExtensionError.Unknown("Jellyfin auth response missing token").left()
                } else {
                    JellyfinSession(accessToken = auth.accessToken, userId = userId)
                        .also { session -> cachedSession = session }
                        .right()
                }
            }
        }
    }

    private suspend inline fun <reified T> decodeResponse(
        response: HttpResponse,
    ): Either<ExtensionError, T> {
        val status = response.status
        if (status == HttpStatusCode.Unauthorized || status == HttpStatusCode.Forbidden) {
            return ExtensionError.Unauthorized(
                    "Jellyfin rejected credentials (HTTP ${status.value})",
                )
                .left()
        }
        if (status.value !in HTTP_OK_START..HTTP_OK_END) {
            return ExtensionError.Unknown(
                    "Jellyfin request failed with HTTP ${status.value}",
                )
                .left()
        }
        val body = response.bodyAsText()
        return Either.catch { json.decodeFromString<T>(body) }
            .mapLeft { error ->
                ExtensionError.Unknown(
                    message = "Failed to decode Jellyfin response: ${error.message.orEmpty()}",
                    cause = error,
                )
            }
    }

    private suspend fun <T> performSafe(
        block: suspend () -> Either<ExtensionError, T>,
    ): Either<ExtensionError, T> =
        Either.catch { block() }
            .mapLeft { error ->
                ExtensionError.Network(
                    message = error.message ?: "Failed to reach Jellyfin server",
                    cause = error,
                )
            }
            .flatMap { result -> result }

    private fun endpointUrl(path: String): String = "${config.baseUrl.trimEnd('/')}$path"

    private data class JellyfinSession(
        val accessToken: String,
        val userId: String,
    )

    private companion object {
        const val ITEM_FIELDS = "MediaSources,Genres,ProviderIds"
        const val BPS_PER_KBPS = 1_000
        const val HTTP_OK_START = 200
        const val HTTP_OK_END = 299
    }
}
