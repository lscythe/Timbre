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

package dev.lscythe.app.timbre.sync

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import arrow.core.Either
import dev.lscythe.app.timbre.TimbreApplication
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.model.ServerAccountId

class RemoteCatalogSyncWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val appGraph = (applicationContext as TimbreApplication).appGraph
        val targetAccountId =
            inputData.getString(KEY_ACCOUNT_ID)?.takeIf(String::isNotBlank)?.let(::ServerAccountId)

        val hasTransientFailure =
            if (targetAccountId != null) {
                when (val outcome = appGraph.syncServerAccountUseCase(targetAccountId)) {
                    is Either.Right -> false
                    is Either.Left -> outcome.value.isTransientSyncFailure()
                }
            } else {
                appGraph.syncAllEnabledServersUseCase().values.any { outcome ->
                    outcome is Either.Left && outcome.value.isTransientSyncFailure()
                }
            }

        return if (hasTransientFailure && runAttemptCount < MAX_RETRY_ATTEMPTS) {
            Result.retry()
        } else {
            Result.success()
        }
    }

    private fun AppError.isTransientSyncFailure(): Boolean =
        this is AppError.Source.ProviderFailure && !isAuthorizationRequired && !isContentMissing

    companion object {
        const val KEY_ACCOUNT_ID = "account_id"
        private const val MAX_RETRY_ATTEMPTS = 3
    }
}
