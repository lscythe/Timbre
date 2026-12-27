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

package dev.lscythe.app.timbre.data.server

import arrow.core.Either
import arrow.core.raise.either
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.database.Server_account
import dev.lscythe.app.timbre.core.model.CredentialId
import dev.lscythe.app.timbre.core.model.ServerAccountId
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.source.toAppError
import dev.lscythe.app.timbre.domain.server.ServerAccount
import dev.lscythe.app.timbre.domain.server.ServerAccountDraft
import dev.lscythe.app.timbre.domain.server.ServerType
import dev.lscythe.app.timbre.source.jellyfin.JellyfinSourceIds
import dev.lscythe.app.timbre.source.jellyfin.JellyfinUrlNormalizer
import dev.lscythe.app.timbre.source.opensubsonic.OpenSubsonicSourceIds
import dev.lscythe.app.timbre.source.opensubsonic.OpenSubsonicUrlNormalizer
import dev.lscythe.app.timbre.source.plex.PlexSourceIds
import dev.lscythe.app.timbre.source.plex.PlexUrlNormalizer
import kotlin.random.Random

internal object ServerAccountMapper {
    private const val CREDENTIAL_PREFIX = "server:"
    private const val ACCOUNT_ID_BYTES = 16
    private const val HEX_DIGITS = "0123456789abcdef"
    private const val BYTE_MASK = 0xFF
    private const val HIGH_NIBBLE_SHIFT = 4
    private const val NIBBLE_MASK = 0x0F

    fun toDomain(row: Server_account): ServerAccount =
        ServerAccount(
            id = ServerAccountId(row.id),
            sourceId = SourceId(row.source_id),
            serverType =
                ServerType.entries.firstOrNull { type -> type.name == row.server_type }
                    ?: ServerType.OPENSUBSONIC,
            displayName = row.display_name,
            baseUrl = row.base_url,
            username = row.username,
            credentialId = CredentialId(row.credential_id),
            isEnabled = row.is_enabled != 0L,
            isLegacyAuthEnabled = row.use_legacy_auth != 0L,
            createdAtEpochMs = row.created_at,
            lastSyncedAtEpochMs = row.last_synced_at,
            lastSyncError = row.last_sync_error,
            trackCount = row.track_count.toInt(),
        )

    fun validateDraft(draft: ServerAccountDraft): Either<AppError, ValidatedServerDraft> = either {
        val sourceId = sourceIdFor(draft.serverType, draft.id?.value)

        val cleanDisplayName = draft.displayName.trim()
        if (cleanDisplayName.isEmpty()) {
            raise(
                AppError.Source.ProviderFailure(
                    sourceId = sourceId.value,
                    message = "Server display name cannot be blank",
                ),
            )
        }
        val cleanUsername = draft.username.trim()
        if (cleanUsername.isEmpty()) {
            raise(
                AppError.Source.ProviderFailure(
                    sourceId = sourceId.value,
                    message = "Username cannot be blank",
                ),
            )
        }
        val normalizedUrl =
            when (draft.serverType) {
                    ServerType.OPENSUBSONIC -> OpenSubsonicUrlNormalizer.normalize(draft.baseUrl)
                    ServerType.JELLYFIN -> JellyfinUrlNormalizer.normalize(draft.baseUrl)
                    ServerType.PLEX -> PlexUrlNormalizer.normalize(draft.baseUrl)
                }
                .mapLeft { error -> error.toAppError(sourceId) }
                .bind()

        ValidatedServerDraft(
            sourceId = sourceId,
            displayName = cleanDisplayName,
            baseUrl = normalizedUrl,
            username = cleanUsername,
        )
    }

    private fun sourceIdFor(serverType: ServerType, accountId: String?): SourceId =
        when (serverType) {
            ServerType.OPENSUBSONIC ->
                accountId?.let { id -> SourceId(OpenSubsonicSourceIds.forAccount(id)) }
                    ?: SourceId(OpenSubsonicSourceIds.PREFIX.trimEnd('.'))
            ServerType.JELLYFIN ->
                accountId?.let { id -> SourceId(JellyfinSourceIds.forAccount(id)) }
                    ?: SourceId(JellyfinSourceIds.PREFIX.trimEnd('.'))
            ServerType.PLEX ->
                accountId?.let { id -> SourceId(PlexSourceIds.forAccount(id)) }
                    ?: SourceId(PlexSourceIds.PREFIX.trimEnd('.'))
        }

    fun buildAccount(
        existing: ServerAccount?,
        draft: ServerAccountDraft,
        validated: ValidatedServerDraft,
        clockEpochMs: () -> Long,
        idGenerator: () -> String,
    ): ServerAccount {
        if (existing != null) {
            return existing.copy(
                serverType = draft.serverType,
                displayName = validated.displayName,
                baseUrl = validated.baseUrl,
                username = validated.username,
                isEnabled = draft.isEnabled,
                isLegacyAuthEnabled = draft.isLegacyAuthEnabled,
            )
        }
        val accountId = ServerAccountId(idGenerator())
        return ServerAccount(
            id = accountId,
            sourceId = sourceIdFor(draft.serverType, accountId.value),
            serverType = draft.serverType,
            displayName = validated.displayName,
            baseUrl = validated.baseUrl,
            username = validated.username,
            credentialId = CredentialId("$CREDENTIAL_PREFIX${accountId.value}"),
            isEnabled = draft.isEnabled,
            isLegacyAuthEnabled = draft.isLegacyAuthEnabled,
            createdAtEpochMs = clockEpochMs(),
            lastSyncedAtEpochMs = null,
            lastSyncError = null,
            trackCount = 0,
        )
    }

    fun generateAccountId(): String {
        val bytes = Random.nextBytes(ACCOUNT_ID_BYTES)
        return buildString(bytes.size * 2) {
            for (byte in bytes) {
                val unsigned = byte.toInt() and BYTE_MASK
                append(HEX_DIGITS[unsigned ushr HIGH_NIBBLE_SHIFT])
                append(HEX_DIGITS[unsigned and NIBBLE_MASK])
            }
        }
    }
}

internal data class ValidatedServerDraft(
    val sourceId: SourceId,
    val displayName: String,
    val baseUrl: String,
    val username: String,
)
