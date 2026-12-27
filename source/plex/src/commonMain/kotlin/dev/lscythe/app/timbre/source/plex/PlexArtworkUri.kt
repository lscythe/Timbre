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

import io.ktor.http.decodeURLQueryComponent
import io.ktor.http.encodeURLParameter
import io.ktor.http.parseUrl

data class ParsedPlexArtworkUri(val accountId: String, val thumbPath: String)

object PlexArtworkUri {
    const val SCHEME: String = "timbre-plex"

    private const val PREFIX = "$SCHEME://"
    private const val QUERY_PARAM = "path"

    fun encode(accountId: String, thumbPath: String): String {
        val normalizedPath = thumbPath.trim().trimStart('/')
        val encodedPath = normalizedPath.encodeURLParameter()
        return "$PREFIX$accountId?$QUERY_PARAM=$encodedPath"
    }

    fun parse(uri: String): ParsedPlexArtworkUri? {
        if (!uri.startsWith(PREFIX)) {
            return null
        }
        val parsed = parseUrl(uri) ?: return null
        val accountId = parsed.host.takeIf(String::isNotBlank) ?: return null
        val rawPath = parsed.parameters[QUERY_PARAM]?.takeIf(String::isNotBlank) ?: return null
        val decoded = rawPath.decodeURLQueryComponent().trimStart('/')
        if (decoded.isEmpty()) {
            return null
        }
        return ParsedPlexArtworkUri(accountId = accountId, thumbPath = "/$decoded")
    }
}
