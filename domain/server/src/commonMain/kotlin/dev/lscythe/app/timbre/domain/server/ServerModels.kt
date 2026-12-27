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

package dev.lscythe.app.timbre.domain.server

import dev.lscythe.app.timbre.core.model.CredentialId
import dev.lscythe.app.timbre.core.model.ServerAccountId
import dev.lscythe.app.timbre.core.model.SourceId

enum class ServerType {
    OPENSUBSONIC,
    JELLYFIN,
    PLEX,
}

data class ServerAccount(
    val id: ServerAccountId,
    val sourceId: SourceId,
    val serverType: ServerType,
    val displayName: String,
    val baseUrl: String,
    val username: String,
    val credentialId: CredentialId,
    val isEnabled: Boolean,
    val isLegacyAuthEnabled: Boolean,
    val createdAtEpochMs: Long,
    val lastSyncedAtEpochMs: Long?,
    val lastSyncError: String?,
    val trackCount: Int,
)

data class ServerAccountDraft(
    val id: ServerAccountId? = null,
    val serverType: ServerType = ServerType.OPENSUBSONIC,
    val displayName: String,
    val baseUrl: String,
    val username: String,
    val password: String? = null,
    val isLegacyAuthEnabled: Boolean = false,
    val isEnabled: Boolean = true,
    val isPlainHttpConfirmed: Boolean = false,
) {
    override fun toString(): String {
        val redactedPassword = if (password.isNullOrEmpty()) "<empty>" else "<redacted>"
        return "ServerAccountDraft(id=${id ?: "null"}, serverType=$serverType, " +
            "displayName=$displayName, baseUrl=$baseUrl, username=$username, " +
            "password=$redactedPassword, useLegacyAuth=$isLegacyAuthEnabled, " +
            "isEnabled=$isEnabled, isPlainHttpConfirmed=$isPlainHttpConfirmed)"
    }
}

data class ServerConnectionInfo(
    val serverType: String?,
    val serverVersion: String?,
    val apiVersion: String?,
    val isOpenSubsonic: Boolean,
)
