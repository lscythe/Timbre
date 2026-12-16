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
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import dev.lscythe.app.timbre.core.model.ServerAccountId
import dev.lscythe.app.timbre.domain.server.RemoteSyncScheduler
import java.util.concurrent.TimeUnit

class WorkManagerRemoteSyncScheduler(context: Context) : RemoteSyncScheduler {
    private val appContext: Context = context.applicationContext
    private val workManager: WorkManager by lazy { WorkManager.getInstance(appContext) }

    override fun configurePeriodicSync(isEnabled: Boolean) {
        if (!isEnabled) {
            workManager.cancelUniqueWork(PERIODIC_SYNC_WORK_NAME)
            return
        }
        val constraints =
            Constraints.Builder().setRequiredNetworkType(NetworkType.UNMETERED).build()
        val request =
            PeriodicWorkRequestBuilder<RemoteCatalogSyncWorker>(
                    SYNC_INTERVAL_HOURS,
                    TimeUnit.HOURS,
                )
                .setConstraints(constraints)
                .setBackoffCriteria(
                    BackoffPolicy.EXPONENTIAL,
                    BACKOFF_DELAY_SECONDS,
                    TimeUnit.SECONDS,
                )
                .build()
        workManager.enqueueUniquePeriodicWork(
            PERIODIC_SYNC_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request,
        )
    }

    override fun scheduleImmediateSync(accountId: ServerAccountId?) {
        val constraints =
            Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
        val request =
            OneTimeWorkRequestBuilder<RemoteCatalogSyncWorker>()
                .setConstraints(constraints)
                .setBackoffCriteria(
                    BackoffPolicy.EXPONENTIAL,
                    BACKOFF_DELAY_SECONDS,
                    TimeUnit.SECONDS,
                )
                .apply {
                    if (accountId != null) {
                        setInputData(
                            workDataOf(RemoteCatalogSyncWorker.KEY_ACCOUNT_ID to accountId.value),
                        )
                    }
                }
                .build()
        val policy =
            if (accountId == null) {
                ExistingWorkPolicy.REPLACE
            } else {
                ExistingWorkPolicy.APPEND_OR_REPLACE
            }
        workManager.enqueueUniqueWork(IMMEDIATE_SYNC_WORK_NAME, policy, request)
    }

    override fun cancelAll() {
        workManager.cancelUniqueWork(PERIODIC_SYNC_WORK_NAME)
        workManager.cancelUniqueWork(IMMEDIATE_SYNC_WORK_NAME)
    }

    private companion object {
        const val PERIODIC_SYNC_WORK_NAME = "timbre_remote_catalog_sync"
        const val IMMEDIATE_SYNC_WORK_NAME = "timbre_remote_catalog_sync_now"
        const val SYNC_INTERVAL_HOURS = 6L
        const val BACKOFF_DELAY_SECONDS = 30L
    }
}
