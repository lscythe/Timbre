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
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.model.CredentialId
import dev.lscythe.app.timbre.core.model.ServerAccountId
import kotlinx.coroutines.flow.Flow

interface ServerAccountRepository {
    fun observeAccounts(): Flow<List<ServerAccount>>

    suspend fun listAccounts(): Either<AppError.Storage, List<ServerAccount>>

    suspend fun getAccount(id: ServerAccountId): Either<AppError.Storage, ServerAccount?>

    suspend fun saveAccount(draft: ServerAccountDraft): Either<AppError, ServerAccount>

    suspend fun setEnabled(id: ServerAccountId, isEnabled: Boolean): Either<AppError.Storage, Unit>

    suspend fun recordSyncSuccess(
        id: ServerAccountId,
        trackCount: Int,
        syncedAtEpochMs: Long,
    ): Either<AppError.Storage, Unit>

    suspend fun recordSyncFailure(
        id: ServerAccountId,
        errorMessage: String,
    ): Either<AppError.Storage, Unit>

    suspend fun deleteAccount(id: ServerAccountId): Either<AppError.Storage, Unit>

    suspend fun readPassword(credentialId: CredentialId): Either<AppError.Storage, String?>
}
