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
import arrow.core.getOrElse
import arrow.core.left
import arrow.core.right
import dev.lscythe.app.timbre.core.network.TimbreNetworkJson
import dev.lscythe.app.timbre.extension.api.ExtensionError
import io.ktor.client.HttpClient
import io.ktor.client.request.forms.FormDataContent
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.Parameters
import io.ktor.http.URLBuilder
import io.ktor.http.isSuccess
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json

class PlexApiClient(
    private val httpClient: HttpClient,
    private val config: PlexServerConfig,
    private val json: Json = TimbreNetworkJson,
) {
    private val sessionMutex = Mutex()
    private var cachedSession: PlexSession? = null

    suspend fun ping(): Either<ExtensionError, PlexPingInfo> = executeAuthenticated { session ->
        val response =
            httpClient.get("${session.serverBaseUrl}${PlexEndpoints.IDENTITY_PATH}") {
                plexHeaders(config.accountId, session.accessToken)
            }
        decodePlexResponse<PlexIdentityEnvelope>(response, json).map { envelope ->
            val container = envelope.mediaContainer
            PlexPingInfo(
                serverName = container?.friendlyName,
                serverVersion = container?.version,
                username = session.username,
            )
        }
    }

    suspend fun getMusicSections(): Either<ExtensionError, List<PlexSectionDto>> =
        executeAuthenticated { session ->
            val response =
                httpClient.get("${session.serverBaseUrl}${PlexEndpoints.SECTIONS_PATH}") {
                    plexHeaders(config.accountId, session.accessToken)
                }
            decodePlexResponse<PlexSectionsEnvelope>(response, json).map { envelope ->
                envelope.mediaContainer?.directory.orEmpty().filter { section ->
                    section.type.equals(MUSIC_SECTION_TYPE, ignoreCase = true) &&
                        section.key.isNotBlank()
                }
            }
        }

    suspend fun getSectionTracks(
        sectionKey: String,
        start: Int,
        size: Int,
        titleQuery: String? = null,
    ): Either<ExtensionError, PlexTracksContainer> = executeAuthenticated { session ->
        val path = PlexEndpoints.sectionAllPath(sectionKey)
        val response =
            httpClient.get("${session.serverBaseUrl}$path") {
                plexHeaders(config.accountId, session.accessToken)
                parameter("type", TRACK_MEDIA_TYPE)
                parameter("X-Plex-Container-Start", start)
                parameter("X-Plex-Container-Size", size)
                if (!titleQuery.isNullOrBlank()) {
                    parameter("title", titleQuery)
                }
            }
        decodePlexResponse<PlexTracksEnvelope>(response, json).map { envelope ->
            envelope.mediaContainer ?: PlexTracksContainer()
        }
    }

    suspend fun getTrackMetadata(ratingKey: String): Either<ExtensionError, PlexTrackDto> =
        executeAuthenticated { session ->
            val path = PlexEndpoints.metadataPath(ratingKey)
            val response =
                httpClient.get("${session.serverBaseUrl}$path") {
                    plexHeaders(config.accountId, session.accessToken)
                }
            decodePlexResponse<PlexTracksEnvelope>(response, json).flatMap { envelope ->
                envelope.mediaContainer?.metadata?.firstOrNull()?.right()
                    ?: ExtensionError.NotFound("Plex track '$ratingKey' not found").left()
            }
        }

    suspend fun buildDirectStreamUrl(partKey: String): Either<ExtensionError, String> =
        authenticate(forceRefresh = false).map { session ->
            val normalizedPath = if (partKey.startsWith('/')) partKey else "/$partKey"
            URLBuilder("${session.serverBaseUrl}$normalizedPath")
                .apply { parameters.append(PlexEndpoints.TOKEN_HEADER, session.accessToken) }
                .buildString()
        }

    suspend fun buildTranscodeStreamUrl(
        ratingKey: String,
        maxBitrateKbps: Int,
    ): Either<ExtensionError, String> =
        authenticate(forceRefresh = false).map { session ->
            URLBuilder("${session.serverBaseUrl}${PlexEndpoints.AUDIO_TRANSCODE_PATH}")
                .apply {
                    parameters.append("path", PlexEndpoints.metadataPath(ratingKey))
                    parameters.append("mediaIndex", "0")
                    parameters.append("partIndex", "0")
                    parameters.append("protocol", "http")
                    parameters.append("maxAudioBitrate", maxBitrateKbps.toString())
                    parameters.append("X-Plex-Client-Identifier", config.accountId)
                    parameters.append(PlexEndpoints.TOKEN_HEADER, session.accessToken)
                }
                .buildString()
        }

    suspend fun buildCoverArtUrl(
        thumbPath: String,
        sizePx: Int? = null,
    ): Either<ExtensionError, String> =
        authenticate(forceRefresh = false).map { session ->
            val normalizedThumb = if (thumbPath.startsWith('/')) thumbPath else "/$thumbPath"
            if (sizePx == null || sizePx <= 0) {
                URLBuilder("${session.serverBaseUrl}$normalizedThumb")
                    .apply { parameters.append(PlexEndpoints.TOKEN_HEADER, session.accessToken) }
                    .buildString()
            } else {
                URLBuilder("${session.serverBaseUrl}${PlexEndpoints.PHOTO_TRANSCODE_PATH}")
                    .apply {
                        parameters.append("width", sizePx.toString())
                        parameters.append("height", sizePx.toString())
                        parameters.append("minSize", "1")
                        parameters.append("upscale", "1")
                        parameters.append("url", normalizedThumb)
                        parameters.append(PlexEndpoints.TOKEN_HEADER, session.accessToken)
                    }
                    .buildString()
            }
        }

    private suspend fun <T> executeAuthenticated(
        request: suspend (PlexSession) -> Either<ExtensionError, T>,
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

    private suspend fun authenticate(forceRefresh: Boolean): Either<ExtensionError, PlexSession> =
        sessionMutex.withLock {
            if (!forceRefresh) {
                cachedSession?.let { existing ->
                    return@withLock existing.right()
                }
            }
            val secret =
                config.passwordProvider()?.takeIf(String::isNotBlank)
                    ?: return@withLock ExtensionError.Unauthorized(
                            "Password or token is required for '${config.displayName}'",
                        )
                        .left()
            val resolved =
                if (
                    config.username.equals(TOKEN_USERNAME, ignoreCase = true) &&
                        !isPlexTvHost(config.baseUrl)
                ) {
                    PlexSession(
                            serverBaseUrl = config.baseUrl.trimEnd('/'),
                            accessToken = secret,
                            username = config.username,
                        )
                        .right()
                } else {
                    signInWithPlexTv(secret)
                }
            resolved.onRight { session -> cachedSession = session }
        }

    private suspend fun signInWithPlexTv(password: String): Either<ExtensionError, PlexSession> =
        performSafe {
            val response =
                httpClient.post(
                    "${PlexEndpoints.PLEX_TV_BASE_URL}${PlexEndpoints.PLEX_TV_SIGNIN_PATH}",
                ) {
                    plexHeaders(config.accountId)
                    setBody(
                        FormDataContent(
                            Parameters.build {
                                append("login", config.username)
                                append("password", password)
                            },
                        ),
                    )
                }
            decodePlexResponse<PlexTvSignInResponse>(response, json).flatMap { auth ->
                if (auth.authToken.isBlank()) {
                    ExtensionError.Unauthorized("Plex.tv sign-in response missing token").left()
                } else {
                    val user = auth.username?.takeIf(String::isNotBlank) ?: config.username
                    if (isPlexTvHost(config.baseUrl)) {
                        discoverServer(auth.authToken, user)
                    } else {
                        PlexSession(
                                serverBaseUrl = config.baseUrl.trimEnd('/'),
                                accessToken = auth.authToken,
                                username = user,
                            )
                            .right()
                    }
                }
            }
        }

    private suspend fun discoverServer(
        accountToken: String,
        username: String,
    ): Either<ExtensionError, PlexSession> {
        val response =
            httpClient.get(
                "${PlexEndpoints.PLEX_TV_BASE_URL}${PlexEndpoints.PLEX_TV_RESOURCES_PATH}",
            ) {
                plexHeaders(config.accountId, accountToken)
                parameter("includeHttps", "1")
                parameter("includeRelay", "1")
            }
        return decodePlexResponse<List<PlexResourceDto>>(response, json).flatMap { resources ->
            val server = resources.firstOrNull { resource ->
                resource.provides.split(',').any { entry ->
                    entry.trim().equals(SERVER_ROLE, ignoreCase = true)
                }
            }
            val connections = connectionsByPriority(server?.connections.orEmpty())
            if (server == null || connections.isEmpty()) {
                ExtensionError.ConfigurationRequired(
                        "Signed in to Plex.tv as '$username', " +
                            "but no Plex Media Server was found on this account",
                    )
                    .left()
            } else {
                val token = server.accessToken?.takeIf(String::isNotBlank) ?: accountToken
                connections
                    .map { connection ->
                        PlexSession(connection.uri.trimEnd('/'), token, username)
                    }
                    .firstOrNull { session -> isReachable(session) }
                    ?.right() ?: ExtensionError.Network("Plex Media Server did not answer").left()
            }
        }
    }

    private suspend fun isReachable(session: PlexSession): Boolean =
        withTimeoutOrNull(CONNECTION_CHECK_TIMEOUT_MS) {
            Either.catch {
                    httpClient
                        .get("${session.serverBaseUrl}${PlexEndpoints.IDENTITY_PATH}") {
                            plexHeaders(config.accountId, session.accessToken)
                        }
                        .status
                        .isSuccess()
                }
                .getOrElse { false }
        } ?: false

    private companion object {
        const val TOKEN_USERNAME = "token"
        const val SERVER_ROLE = "server"
        const val MUSIC_SECTION_TYPE = "artist"
        const val TRACK_MEDIA_TYPE = 10
        const val CONNECTION_CHECK_TIMEOUT_MS = 5_000L
    }
}

private suspend fun <T> performSafe(
    block: suspend () -> Either<ExtensionError, T>,
): Either<ExtensionError, T> =
    Either.catch { block() }
        .mapLeft { error ->
            ExtensionError.Network(
                message = error.message ?: "Failed to reach Plex server",
                cause = error,
            )
        }
        .flatMap { result -> result }
