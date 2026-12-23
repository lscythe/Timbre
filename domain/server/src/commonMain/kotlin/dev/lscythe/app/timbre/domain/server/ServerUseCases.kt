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

import arrow.core.Either
import arrow.core.left
import arrow.core.raise.either
import arrow.core.raise.ensureNotNull
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.model.ServerAccountId
import dev.lscythe.app.timbre.domain.library.LibraryRepository
import dev.lscythe.app.timbre.domain.library.SyncSummary
import kotlin.time.Clock

class SaveServerAccountUseCase(
    private val serverAccountRepository: ServerAccountRepository,
    private val libraryRepository: LibraryRepository,
    private val serverSourceSynchronizer: ServerSourceSynchronizer,
    private val remoteSyncPreferences: RemoteSyncPreferences,
    private val remoteSyncScheduler: RemoteSyncScheduler,
    private val syncCoordinator: ServerSyncCoordinator = ServerSyncCoordinator(),
) {
    suspend operator fun invoke(draft: ServerAccountDraft): Either<AppError, ServerAccount> {
        val existingId = draft.id
        return if (existingId != null) {
            syncCoordinator.cancelSyncAndRun(existingId) { saveLocked(draft) }
        } else {
            saveLocked(draft)
        }
    }

    private suspend fun saveLocked(draft: ServerAccountDraft): Either<AppError, ServerAccount> =
        either {
            val previous = draft.id?.let { id -> serverAccountRepository.getAccount(id).bind() }
            val saved = serverAccountRepository.saveAccount(draft).bind()
            if (previous != null && previous.pointsAtDifferentServerThan(saved)) {
                libraryRepository.removeSourceCatalog(saved.sourceId).map {}.bind()
            }
            serverSourceSynchronizer.refreshSources()
            val hasEnabledAccounts =
                saved.isEnabled ||
                    serverAccountRepository.listAccounts().bind().any(ServerAccount::isEnabled)
            val isPeriodicSyncDue = hasEnabledAccounts && remoteSyncPreferences.isAutoSyncEnabled()
            remoteSyncScheduler.configurePeriodicSync(isPeriodicSyncDue)
            if (saved.isEnabled) {
                remoteSyncScheduler.scheduleImmediateSync(saved.id)
            }
            saved
        }

    private fun ServerAccount.pointsAtDifferentServerThan(other: ServerAccount): Boolean =
        baseUrl != other.baseUrl || username != other.username
}

class SyncServerAccountUseCase(
    private val serverAccountRepository: ServerAccountRepository,
    private val libraryRepository: LibraryRepository,
    private val serverSourceSynchronizer: ServerSourceSynchronizer,
    private val connectionPolicy: ServerConnectionPolicy,
    private val syncCoordinator: ServerSyncCoordinator = ServerSyncCoordinator(),
    private val clockEpochMs: () -> Long = { Clock.System.now().toEpochMilliseconds() },
) {
    suspend operator fun invoke(accountId: ServerAccountId): Either<AppError, SyncSummary> =
        syncCoordinator.withSync(
            accountId = accountId,
            onPreempted = { syncPreemptedError(accountId).left() },
        ) {
            syncLocked(accountId)
        }

    private suspend fun syncLocked(accountId: ServerAccountId): Either<AppError, SyncSummary> =
        either {
            val account =
                serverAccountRepository.getAccount(accountId).bind()
                    ?: raise(accountNotFoundError(accountId))
            if (!account.isEnabled) {
                raise(
                    AppError.Source.NotFound(
                        sourceId = account.sourceId.value,
                        message = "Server account '${account.displayName}' is disabled",
                    ),
                )
            }
            connectionPolicy
                .check(account.id, account.baseUrl)
                .onLeft { error -> recordFailureIfEnabled(account.id, error) }
                .bind()
            serverSourceSynchronizer.refreshSources()
            when (val syncResult = libraryRepository.syncSource(account.sourceId)) {
                is Either.Right -> {
                    val summary = syncResult.value
                    val latest = serverAccountRepository.getAccount(account.id).bind()
                    if (latest != null && latest.isEnabled) {
                        serverAccountRepository
                            .recordSyncSuccess(
                                id = account.id,
                                trackCount = summary.scannedCount,
                                syncedAtEpochMs = clockEpochMs(),
                            )
                            .bind()
                    }
                    summary
                }
                is Either.Left -> {
                    recordFailureIfEnabled(account.id, syncResult.value)
                    raise(syncResult.value)
                }
            }
        }

    private suspend fun recordFailureIfEnabled(accountId: ServerAccountId, error: AppError) {
        if (serverAccountRepository.getAccount(accountId).getOrNull()?.isEnabled == true) {
            serverAccountRepository.recordSyncFailure(
                id = accountId,
                errorMessage = error.message,
            )
        }
    }
}

class SyncAllEnabledServersUseCase(
    private val serverAccountRepository: ServerAccountRepository,
    private val syncServerAccount: SyncServerAccountUseCase,
) {
    suspend operator fun invoke(): Map<ServerAccountId, Either<AppError, SyncSummary>> {
        val enabledAccounts =
            serverAccountRepository
                .listAccounts()
                .fold(
                    ifLeft = { emptyList() },
                    ifRight = { accounts -> accounts.filter(ServerAccount::isEnabled) },
                )
        val results = LinkedHashMap<ServerAccountId, Either<AppError, SyncSummary>>()
        for (account in enabledAccounts) {
            results[account.id] = syncServerAccount(account.id)
        }
        return results
    }
}

class RemoveServerAccountUseCase(
    private val serverAccountRepository: ServerAccountRepository,
    private val libraryRepository: LibraryRepository,
    private val serverSourceSynchronizer: ServerSourceSynchronizer,
    private val remoteSyncScheduler: RemoteSyncScheduler,
    private val syncCoordinator: ServerSyncCoordinator = ServerSyncCoordinator(),
) {
    suspend operator fun invoke(accountId: ServerAccountId): Either<AppError, Unit> =
        syncCoordinator.cancelSyncAndRun(accountId) {
            either {
                val account =
                    serverAccountRepository.getAccount(accountId).bind()
                        ?: raise(accountNotFoundError(accountId))
                if (account.isEnabled) {
                    serverAccountRepository.setEnabled(account.id, isEnabled = false).bind()
                    serverSourceSynchronizer.refreshSources()
                }
                libraryRepository.removeSourceCatalog(account.sourceId).map {}.bind()
                serverAccountRepository.deleteAccount(account.id).bind()
                if (!account.isEnabled) {
                    serverSourceSynchronizer.refreshSources()
                }
                val hasEnabledAccounts =
                    serverAccountRepository.listAccounts().bind().any(ServerAccount::isEnabled)
                if (!hasEnabledAccounts) {
                    remoteSyncScheduler.cancelAll()
                }
            }
        }
}

class ToggleServerAccountUseCase(
    private val serverAccountRepository: ServerAccountRepository,
    private val serverSourceSynchronizer: ServerSourceSynchronizer,
    private val remoteSyncPreferences: RemoteSyncPreferences,
    private val remoteSyncScheduler: RemoteSyncScheduler,
    private val syncCoordinator: ServerSyncCoordinator = ServerSyncCoordinator(),
) {
    suspend operator fun invoke(
        accountId: ServerAccountId,
        isEnabled: Boolean,
    ): Either<AppError, Unit> =
        if (isEnabled) {
            syncCoordinator.withAccountLock(accountId) { toggleLocked(accountId, isEnabled = true) }
        } else {
            syncCoordinator.cancelSyncAndRun(accountId) {
                toggleLocked(accountId, isEnabled = false)
            }
        }

    private suspend fun toggleLocked(
        accountId: ServerAccountId,
        isEnabled: Boolean,
    ): Either<AppError, Unit> = either {
        ensureNotNull(serverAccountRepository.getAccount(accountId).bind()) {
            accountNotFoundError(accountId)
        }
        serverAccountRepository.setEnabled(accountId, isEnabled).bind()
        serverSourceSynchronizer.refreshSources()
        val hasEnabledAccounts =
            isEnabled || serverAccountRepository.listAccounts().bind().any(ServerAccount::isEnabled)
        val isPeriodicSyncDue = hasEnabledAccounts && remoteSyncPreferences.isAutoSyncEnabled()
        remoteSyncScheduler.configurePeriodicSync(isPeriodicSyncDue)
        if (isEnabled) {
            remoteSyncScheduler.scheduleImmediateSync(accountId)
        }
    }
}

private fun accountNotFoundError(accountId: ServerAccountId): AppError.Source.NotFound =
    AppError.Source.NotFound(
        sourceId = accountId.value,
        message = "Server account '${accountId.value}' not found",
    )

private fun syncPreemptedError(accountId: ServerAccountId): AppError.Source.NotFound =
    AppError.Source.NotFound(
        sourceId = accountId.value,
        message =
            "Sync cancelled because server account '${accountId.value}' was updated or removed",
    )
