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
import arrow.core.left
import dev.lscythe.app.timbre.extension.api.ExtensionError
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.header
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.http.parseUrl
import kotlinx.serialization.json.Json

private const val HTTP_OK_START = 200
private const val HTTP_OK_END = 299
private const val PRIORITY_REMOTE_HTTPS = 0
private const val PRIORITY_LOCAL = 1
private const val PRIORITY_REMOTE_HTTP = 2
private const val PRIORITY_RELAY = 3

internal data class PlexSession(
    val serverBaseUrl: String,
    val accessToken: String,
    val username: String?,
)

internal fun isPlexTvHost(baseUrl: String): Boolean {
    val host = parseUrl(baseUrl.trim())?.host?.lowercase() ?: return false
    return host == "plex.tv" || host == "app.plex.tv" || host.endsWith(".plex.tv")
}

internal fun connectionsByPriority(connections: List<PlexConnectionDto>): List<PlexConnectionDto> =
    connections
        .filter { conn -> conn.uri.isNotBlank() }
        .sortedBy { conn ->
            when {
                !conn.isRelay && conn.protocol.equals("https", ignoreCase = true) ->
                    PRIORITY_REMOTE_HTTPS
                conn.isLocal -> PRIORITY_LOCAL
                !conn.isRelay -> PRIORITY_REMOTE_HTTP
                else -> PRIORITY_RELAY
            }
        }

internal suspend inline fun <reified T> decodePlexResponse(
    response: HttpResponse,
    json: Json,
): Either<ExtensionError, T> {
    val status = response.status
    if (status == HttpStatusCode.Unauthorized || status == HttpStatusCode.Forbidden) {
        return ExtensionError.Unauthorized("Plex rejected credentials (HTTP ${status.value})")
            .left()
    }
    if (status.value !in HTTP_OK_START..HTTP_OK_END) {
        return ExtensionError.Unknown("Plex request failed with HTTP ${status.value}").left()
    }
    val body = response.bodyAsText()
    return Either.catch { json.decodeFromString<T>(body) }
        .mapLeft { error ->
            ExtensionError.Unknown(
                message = "Failed to decode Plex response: ${error.message.orEmpty()}",
                cause = error,
            )
        }
}

internal fun HttpRequestBuilder.plexHeaders(clientId: String, token: String? = null) {
    PlexEndpoints.clientHeaders(clientId).forEach { (name, value) -> header(name, value) }
    token?.let { value -> header(PlexEndpoints.TOKEN_HEADER, value) }
}
