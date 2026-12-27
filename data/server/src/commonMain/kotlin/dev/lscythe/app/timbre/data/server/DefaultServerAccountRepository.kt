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

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import arrow.core.Either
import arrow.core.raise.either
import dev.lscythe.app.timbre.core.common.AppDispatchers
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.database.TimbreDatabase
import dev.lscythe.app.timbre.core.model.CredentialId
import dev.lscythe.app.timbre.core.model.ServerAccountId
import dev.lscythe.app.timbre.core.preferences.SecureCredentialStore
import dev.lscythe.app.timbre.domain.server.ServerAccount
import dev.lscythe.app.timbre.domain.server.ServerAccountDraft
import dev.lscythe.app.timbre.domain.server.ServerAccountRepository
import dev.lscythe.app.timbre.domain.server.ServerType
import kotlin.time.Clock
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class DefaultServerAccountRepository(
    database: TimbreDatabase,
    private val credentialStore: SecureCredentialStore,
    private val dispatchers: AppDispatchers,
    private val clockEpochMs: () -> Long = { Clock.System.now().toEpochMilliseconds() },
    private val idGenerator: () -> String = ServerAccountMapper::generateAccountId,
) : ServerAccountRepository {
    private val queries = database.timbreDatabaseQueries

    override fun observeAccounts(): Flow<List<ServerAccount>> =
        queries
            .selectAllServerAccounts()
            .asFlow()
            .mapToList(dispatchers.io)
            .map { rows -> rows.map(ServerAccountMapper::toDomain) }
            .flowOn(dispatchers.default)

    override suspend fun listAccounts(): Either<AppError.Storage, List<ServerAccount>> =
        withContext(dispatchers.io) {
            Either.catch {
                    queries
                        .selectAllServerAccounts()
                        .executeAsList()
                        .map(ServerAccountMapper::toDomain)
                }
                .mapLeft { throwable ->
                    AppError.Storage.DatabaseFailure(
                        message = "Failed to list server accounts",
                        cause = throwable,
                    )
                }
        }

    override suspend fun getAccount(id: ServerAccountId): Either<AppError.Storage, ServerAccount?> =
        withContext(dispatchers.io) {
            Either.catch {
                    queries
                        .selectServerAccountById(id.value)
                        .executeAsOneOrNull()
                        ?.let(ServerAccountMapper::toDomain)
                }
                .mapLeft { throwable ->
                    AppError.Storage.DatabaseFailure(
                        message = "Failed to load server account '${id.value}'",
                        cause = throwable,
                    )
                }
        }

    override suspend fun saveAccount(draft: ServerAccountDraft): Either<AppError, ServerAccount> =
        either {
            val validated = ServerAccountMapper.validateDraft(draft).bind()
            val existing = loadExistingIfEditing(draft.id).bind()
            val isNewAccount = existing == null
            val isJellyfin = draft.serverType == ServerType.JELLYFIN
            val passwordToStore =
                when {
                    !draft.password.isNullOrBlank() -> draft.password
                    isNewAccount && isJellyfin -> ""
                    else -> null
                }
            if (isNewAccount && passwordToStore == null) {
                raise(
                    AppError.Source.ProviderFailure(
                        sourceId = validated.sourceId.value,
                        message = "Password is required for a new server account",
                        isAuthorizationRequired = true,
                    ),
                )
            }

            val account =
                ServerAccountMapper.buildAccount(
                    existing = existing,
                    draft = draft,
                    validated = validated,
                    clockEpochMs = clockEpochMs,
                    idGenerator = idGenerator,
                )
            val previousPassword =
                if (!isNewAccount && passwordToStore != null) {
                    credentialStore.read(account.credentialId).bind()
                } else {
                    null
                }
            if (passwordToStore != null) {
                credentialStore.save(account.credentialId, passwordToStore).bind()
            }

            val persistResult = persistAccount(account)
            if (persistResult is Either.Left && passwordToStore != null) {
                rollbackCredential(account.credentialId, isNewAccount, previousPassword)
            }
            persistResult.bind()
            account
        }

    override suspend fun setEnabled(
        id: ServerAccountId,
        isEnabled: Boolean,
    ): Either<AppError.Storage, Unit> =
        withContext(dispatchers.io) {
            Either.catch {
                    queries.updateServerAccountEnabled(
                        is_enabled = if (isEnabled) 1L else 0L,
                        id = id.value,
                    )
                }
                .map {}
                .mapLeft { throwable ->
                    AppError.Storage.DatabaseFailure(
                        message = "Failed to update enabled state for server '${id.value}'",
                        cause = throwable,
                    )
                }
        }

    override suspend fun recordSyncSuccess(
        id: ServerAccountId,
        trackCount: Int,
        syncedAtEpochMs: Long,
    ): Either<AppError.Storage, Unit> =
        withContext(dispatchers.io) {
            Either.catch {
                    queries.updateServerAccountSyncStatus(
                        last_synced_at = syncedAtEpochMs,
                        last_sync_error = null,
                        track_count = trackCount.coerceAtLeast(0).toLong(),
                        id = id.value,
                    )
                }
                .map {}
                .mapLeft { throwable ->
                    AppError.Storage.DatabaseFailure(
                        message = "Failed to record sync success for server '${id.value}'",
                        cause = throwable,
                    )
                }
        }

    override suspend fun recordSyncFailure(
        id: ServerAccountId,
        errorMessage: String,
    ): Either<AppError.Storage, Unit> =
        withContext(dispatchers.io) {
            Either.catch {
                    queries.transaction {
                        val existing =
                            queries.selectServerAccountById(id.value).executeAsOneOrNull()
                        if (existing != null) {
                            queries.updateServerAccountSyncStatus(
                                last_synced_at = existing.last_synced_at,
                                last_sync_error = errorMessage,
                                track_count = existing.track_count,
                                id = id.value,
                            )
                        }
                    }
                }
                .mapLeft { throwable ->
                    AppError.Storage.DatabaseFailure(
                        message = "Failed to record sync failure for server '${id.value}'",
                        cause = throwable,
                    )
                }
        }

    override suspend fun deleteAccount(id: ServerAccountId): Either<AppError.Storage, Unit> =
        either {
            val existing = getAccount(id).bind()
            if (existing != null) {
                credentialStore.delete(existing.credentialId).bind()
            }
            withContext(dispatchers.io) {
                    Either.catch {
                            queries.deleteServerAccountById(id.value)
                        }
                        .map {}
                        .mapLeft { throwable ->
                            AppError.Storage.DatabaseFailure(
                                message = "Failed to delete server account '${id.value}'",
                                cause = throwable,
                            )
                        }
                }
                .bind()
        }

    override suspend fun readPassword(
        credentialId: CredentialId,
    ): Either<AppError.Storage, String?> = credentialStore.read(credentialId)

    private suspend fun loadExistingIfEditing(
        accountId: ServerAccountId?,
    ): Either<AppError, ServerAccount?> = either {
        if (accountId == null) {
            return@either null
        }
        getAccount(accountId).bind()
            ?: raise(
                AppError.Source.NotFound(
                    sourceId = accountId.value,
                    message = "Server account '${accountId.value}' not found",
                ),
            )
    }

    private suspend fun persistAccount(account: ServerAccount): Either<AppError.Storage, Unit> =
        withContext(dispatchers.io) {
            Either.catch {
                    queries.upsertServerAccount(
                        id = account.id.value,
                        source_id = account.sourceId.value,
                        display_name = account.displayName,
                        base_url = account.baseUrl,
                        username = account.username,
                        credential_id = account.credentialId.value,
                        is_enabled = if (account.isEnabled) 1L else 0L,
                        created_at = account.createdAtEpochMs,
                        server_type = account.serverType.name,
                        use_legacy_auth = if (account.isLegacyAuthEnabled) 1L else 0L,
                        last_synced_at = account.lastSyncedAtEpochMs,
                        last_sync_error = account.lastSyncError,
                        track_count = account.trackCount.toLong(),
                    )
                }
                .map {}
                .mapLeft { throwable ->
                    AppError.Storage.DatabaseFailure(
                        message = "Failed to persist server account '${account.displayName}'",
                        cause = throwable,
                    )
                }
        }

    private suspend fun rollbackCredential(
        credentialId: CredentialId,
        isNewAccount: Boolean,
        previousPassword: String?,
    ) {
        if (isNewAccount || previousPassword == null) {
            credentialStore.delete(credentialId)
        } else {
            credentialStore.save(credentialId, previousPassword)
        }
    }
}
