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

package dev.lscythe.app.timbre.core.preferences

import arrow.core.Either
import arrow.core.right
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.model.CredentialId

class IosSecureCredentialStore : SecureCredentialStore {
    private val inMemoryStore = mutableMapOf<CredentialId, String>()

    override suspend fun save(id: CredentialId, secret: String): Either<AppError.Storage, Unit> {
        inMemoryStore[id] = secret
        return Unit.right()
    }

    override suspend fun read(id: CredentialId): Either<AppError.Storage, String?> =
        inMemoryStore[id].right()

    override suspend fun delete(id: CredentialId): Either<AppError.Storage, Unit> {
        inMemoryStore.remove(id)
        return Unit.right()
    }
}
