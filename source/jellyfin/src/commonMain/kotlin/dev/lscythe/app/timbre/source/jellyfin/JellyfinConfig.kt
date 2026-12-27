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
import dev.lscythe.app.timbre.core.network.normalizeServerUrl
import dev.lscythe.app.timbre.extension.api.ExtensionError

object JellyfinSourceIds {
    const val PREFIX: String = "builtin.jellyfin."

    fun forAccount(accountId: String): String = "$PREFIX$accountId"
}

data class JellyfinServerConfig(
    val accountId: String,
    val displayName: String,
    val baseUrl: String,
    val username: String,
    val passwordProvider: suspend () -> String?,
)

object JellyfinUrlNormalizer {
    fun normalize(rawUrl: String): Either<ExtensionError.ConfigurationRequired, String> =
        normalizeServerUrl(rawUrl).mapLeft { message ->
            ExtensionError.ConfigurationRequired(message)
        }
}
