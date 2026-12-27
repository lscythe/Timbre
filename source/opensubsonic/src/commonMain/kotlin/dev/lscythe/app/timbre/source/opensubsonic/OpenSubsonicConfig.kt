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
import dev.lscythe.app.timbre.core.network.normalizeServerUrl
import dev.lscythe.app.timbre.extension.api.ExtensionError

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
    private const val REST_SUFFIX = "/rest"

    fun normalize(rawUrl: String): Either<ExtensionError.ConfigurationRequired, String> =
        normalizeServerUrl(rawUrl, transformPath = ::stripRestSuffix).mapLeft { message ->
            ExtensionError.ConfigurationRequired(message)
        }

    private fun stripRestSuffix(path: String): String =
        if (path.endsWith(REST_SUFFIX, ignoreCase = true)) {
            path.dropLast(REST_SUFFIX.length)
        } else {
            path
        }
}
