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
import arrow.core.left
import arrow.core.right
import dev.lscythe.app.timbre.extension.api.ExtensionError
import io.ktor.http.URLBuilder
import io.ktor.http.encodedPath
import io.ktor.http.parseUrl

object OpenSubsonicSourceIds {
    const val PREFIX: String = "builtin.opensubsonic."

    fun forAccount(accountId: String): String = "$PREFIX$accountId"
}

data class OpenSubsonicServerConfig(
    val accountId: String,
    val displayName: String,
    val baseUrl: String,
    val username: String,
    val isLegacyAuthEnabled: Boolean = false,
    val passwordProvider: suspend () -> String?,
)

data class OpenSubsonicPingInfo(
    val serverType: String?,
    val serverVersion: String?,
    val apiVersion: String?,
    val isOpenSubsonic: Boolean,
    val extensions: List<String>,
)

object OpenSubsonicUrlNormalizer {
    private val AllowedSchemes = setOf("http", "https")
    private const val SCHEME_DELIMITER = "://"
    private const val REST_SUFFIX = "/rest"

    fun normalize(rawUrl: String): Either<ExtensionError.ConfigurationRequired, String> {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) {
            return ExtensionError.ConfigurationRequired("Server URL cannot be blank").left()
        }
        val schemeEnd = trimmed.indexOf(SCHEME_DELIMITER)
        if (schemeEnd <= 0) {
            return ExtensionError.ConfigurationRequired(
                    "Server URL must include http:// or https://",
                )
                .left()
        }
        val scheme = trimmed.substring(0, schemeEnd).lowercase()
        if (scheme !in AllowedSchemes) {
            return ExtensionError.ConfigurationRequired(
                    "Unsupported server URL scheme '$scheme'",
                )
                .left()
        }

        val parsed =
            parseUrl(trimmed)
                ?: return ExtensionError.ConfigurationRequired("Invalid server URL '$trimmed'")
                    .left()
        if (parsed.host.isBlank()) {
            return ExtensionError.ConfigurationRequired("Server URL is missing a host").left()
        }

        val normalizedPath = stripRestSuffix(parsed.encodedPath)
        val normalized =
            URLBuilder(parsed)
                .apply {
                    encodedPath = normalizedPath
                    parameters.clear()
                    fragment = ""
                }
                .buildString()
                .trimEnd('/')
        return normalized.right()
    }

    private fun stripRestSuffix(rawPath: String): String {
        val withoutTrailingSlashes = rawPath.trimEnd('/')
        return if (withoutTrailingSlashes.endsWith(REST_SUFFIX, ignoreCase = true)) {
            withoutTrailingSlashes.dropLast(REST_SUFFIX.length).trimEnd('/')
        } else {
            withoutTrailingSlashes
        }
    }
}
