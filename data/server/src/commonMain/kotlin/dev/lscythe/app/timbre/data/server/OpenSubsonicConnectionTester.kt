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
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.network.TimbreNetworkJson
import dev.lscythe.app.timbre.core.source.toAppError
import dev.lscythe.app.timbre.domain.server.ServerAccountDraft
import dev.lscythe.app.timbre.domain.server.ServerAccountRepository
import dev.lscythe.app.timbre.domain.server.ServerConnectionInfo
import dev.lscythe.app.timbre.domain.server.ServerConnectionPolicy
import dev.lscythe.app.timbre.domain.server.ServerConnectionTester
import dev.lscythe.app.timbre.domain.server.ServerType
import dev.lscythe.app.timbre.source.jellyfin.JellyfinApiClient
import dev.lscythe.app.timbre.source.jellyfin.JellyfinServerConfig
import dev.lscythe.app.timbre.source.jellyfin.JellyfinSourceIds
import dev.lscythe.app.timbre.source.jellyfin.JellyfinUrlNormalizer
import dev.lscythe.app.timbre.source.opensubsonic.OpenSubsonicApiClient
import dev.lscythe.app.timbre.source.opensubsonic.OpenSubsonicAuthSigner
import dev.lscythe.app.timbre.source.opensubsonic.OpenSubsonicServerConfig
import dev.lscythe.app.timbre.source.opensubsonic.OpenSubsonicSourceIds
import dev.lscythe.app.timbre.source.opensubsonic.OpenSubsonicUrlNormalizer
import dev.lscythe.app.timbre.source.plex.PlexApiClient
import dev.lscythe.app.timbre.source.plex.PlexServerConfig
import dev.lscythe.app.timbre.source.plex.PlexSourceIds
import dev.lscythe.app.timbre.source.plex.PlexUrlNormalizer
import io.ktor.client.HttpClient
import kotlinx.serialization.json.Json

class OpenSubsonicConnectionTester(
    private val httpClient: HttpClient,
    private val serverAccountRepository: ServerAccountRepository,
    private val connectionPolicy: ServerConnectionPolicy,
    private val json: Json = TimbreNetworkJson,
    private val saltGenerator: () -> String = OpenSubsonicAuthSigner::generateSalt,
) : ServerConnectionTester {
    override suspend fun testConnection(
        draft: ServerAccountDraft,
    ): Either<AppError, ServerConnectionInfo> =
        when (draft.serverType) {
            ServerType.OPENSUBSONIC -> testOpenSubsonicConnection(draft)
            ServerType.JELLYFIN -> testJellyfinConnection(draft)
            ServerType.PLEX -> testPlexConnection(draft)
        }

    private suspend fun testOpenSubsonicConnection(
        draft: ServerAccountDraft,
    ): Either<AppError, ServerConnectionInfo> = either {
        val accountId = draft.id?.value ?: TEMP_ACCOUNT_ID
        val sourceId = SourceId(OpenSubsonicSourceIds.forAccount(accountId))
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
            OpenSubsonicUrlNormalizer.normalize(draft.baseUrl)
                .mapLeft { error -> error.toAppError(sourceId) }
                .bind()
        connectionPolicy.check(draft.id, normalizedUrl, draft.isPlainHttpConfirmed).bind()
        val resolvedPassword = resolvePassword(draft, sourceId).bind()

        val config =
            OpenSubsonicServerConfig(
                accountId = accountId,
                displayName = draft.displayName.trim().ifEmpty { normalizedUrl },
                baseUrl = normalizedUrl,
                username = cleanUsername,
                isLegacyAuthEnabled = draft.isLegacyAuthEnabled,
                passwordProvider = { resolvedPassword },
            )
        val pingInfo =
            OpenSubsonicApiClient(
                    httpClient = httpClient,
                    config = config,
                    saltGenerator = saltGenerator,
                    json = json,
                )
                .ping()
                .mapLeft { error -> error.toAppError(sourceId) }
                .bind()

        ServerConnectionInfo(
            serverType = pingInfo.serverType,
            serverVersion = pingInfo.serverVersion,
            apiVersion = pingInfo.apiVersion,
            isOpenSubsonic = pingInfo.isOpenSubsonic,
        )
    }

    private suspend fun testJellyfinConnection(
        draft: ServerAccountDraft,
    ): Either<AppError, ServerConnectionInfo> = either {
        val accountId = draft.id?.value ?: TEMP_ACCOUNT_ID
        val sourceId = SourceId(JellyfinSourceIds.forAccount(accountId))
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
            JellyfinUrlNormalizer.normalize(draft.baseUrl)
                .mapLeft { error -> error.toAppError(sourceId) }
                .bind()
        connectionPolicy.check(draft.id, normalizedUrl, draft.isPlainHttpConfirmed).bind()
        val resolvedPassword = resolveJellyfinPassword(draft).bind()

        val config =
            JellyfinServerConfig(
                accountId = accountId,
                displayName = draft.displayName.trim().ifEmpty { normalizedUrl },
                baseUrl = normalizedUrl,
                username = cleanUsername,
                passwordProvider = { resolvedPassword },
            )
        val pingInfo =
            JellyfinApiClient(httpClient = httpClient, config = config, json = json)
                .ping()
                .mapLeft { error -> error.toAppError(sourceId) }
                .bind()

        ServerConnectionInfo(
            serverType = pingInfo.productName ?: "Jellyfin",
            serverVersion = pingInfo.serverVersion,
            apiVersion = null,
            isOpenSubsonic = false,
        )
    }

    private suspend fun testPlexConnection(
        draft: ServerAccountDraft,
    ): Either<AppError, ServerConnectionInfo> = either {
        val accountId = draft.id?.value ?: TEMP_ACCOUNT_ID
        val sourceId = SourceId(PlexSourceIds.forAccount(accountId))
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
            PlexUrlNormalizer.normalize(draft.baseUrl)
                .mapLeft { error -> error.toAppError(sourceId) }
                .bind()
        connectionPolicy.check(draft.id, normalizedUrl, draft.isPlainHttpConfirmed).bind()
        val resolvedPassword = resolvePassword(draft, sourceId).bind()

        val config =
            PlexServerConfig(
                accountId = accountId,
                displayName = draft.displayName.trim().ifEmpty { normalizedUrl },
                baseUrl = normalizedUrl,
                username = cleanUsername,
                passwordProvider = { resolvedPassword },
            )
        val pingInfo =
            PlexApiClient(httpClient = httpClient, config = config, json = json)
                .ping()
                .mapLeft { error -> error.toAppError(sourceId) }
                .bind()
        val serverName = pingInfo.serverName?.takeIf(String::isNotBlank)
        ServerConnectionInfo(
            serverType = if (serverName != null) "Plex ($serverName)" else "Plex Media Server",
            serverVersion = pingInfo.serverVersion,
            apiVersion = null,
            isOpenSubsonic = false,
        )
    }

    private suspend fun resolveJellyfinPassword(
        draft: ServerAccountDraft,
    ): Either<AppError, String> = either {
        val provided = draft.password
        if (!provided.isNullOrBlank()) {
            return@either provided
        }
        val existingId = draft.id ?: return@either ""
        val existing =
            serverAccountRepository.getAccount(existingId).bind()
                ?: raise(
                    AppError.Source.NotFound(
                        sourceId = existingId.value,
                        message = "Server account '${existingId.value}' not found",
                    ),
                )
        serverAccountRepository.readPassword(existing.credentialId).bind().orEmpty()
    }

    private suspend fun resolvePassword(
        draft: ServerAccountDraft,
        sourceId: SourceId,
    ): Either<AppError, String> = either {
        val provided = draft.password
        if (!provided.isNullOrBlank()) {
            return@either provided
        }
        val existingId =
            draft.id
                ?: raise(
                    AppError.Source.ProviderFailure(
                        sourceId = sourceId.value,
                        message = "Password is required to test connection",
                        isAuthorizationRequired = true,
                    ),
                )
        val existing =
            serverAccountRepository.getAccount(existingId).bind()
                ?: raise(
                    AppError.Source.NotFound(
                        sourceId = existingId.value,
                        message = "Server account '${existingId.value}' not found",
                    ),
                )
        val storedPassword = serverAccountRepository.readPassword(existing.credentialId).bind()
        if (storedPassword.isNullOrBlank()) {
            raise(
                AppError.Source.ProviderFailure(
                    sourceId = sourceId.value,
                    message = "Stored password is missing for '${existing.displayName}'",
                    isAuthorizationRequired = true,
                ),
            )
        }
        storedPassword
    }

    private companion object {
        const val TEMP_ACCOUNT_ID = "connection-test"
    }
}
