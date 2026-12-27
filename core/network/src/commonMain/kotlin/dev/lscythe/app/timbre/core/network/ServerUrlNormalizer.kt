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

package dev.lscythe.app.timbre.core.network

import arrow.core.Either
import arrow.core.raise.either
import arrow.core.raise.ensure
import arrow.core.raise.ensureNotNull
import io.ktor.http.URLBuilder
import io.ktor.http.encodedPath
import io.ktor.http.parseUrl

private val AllowedSchemes = setOf("http", "https")
private const val SCHEME_DELIMITER = "://"

fun normalizeServerUrl(
    rawUrl: String,
    transformPath: (String) -> String = { path -> path },
): Either<String, String> = either {
    val trimmed = rawUrl.trim()
    ensure(trimmed.isNotEmpty()) { "Server URL cannot be blank" }
    val schemeEnd = trimmed.indexOf(SCHEME_DELIMITER)
    ensure(schemeEnd > 0) { "Server URL must include http:// or https://" }
    val scheme = trimmed.substring(0, schemeEnd).lowercase()
    ensure(scheme in AllowedSchemes) { "Unsupported server URL scheme '$scheme'" }
    val parsed = ensureNotNull(parseUrl(trimmed)) { "Invalid server URL '$trimmed'" }
    ensure(parsed.host.isNotBlank()) { "Server URL is missing a host" }
    URLBuilder(parsed)
        .apply {
            encodedPath = transformPath(parsed.encodedPath.trimEnd('/')).trimEnd('/')
            parameters.clear()
            fragment = ""
        }
        .buildString()
        .trimEnd('/')
}
