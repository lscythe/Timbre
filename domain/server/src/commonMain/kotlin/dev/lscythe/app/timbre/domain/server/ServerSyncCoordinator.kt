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

import dev.lscythe.app.timbre.core.model.ServerAccountId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Serializes catalog sync and account lifecycle mutations per server account.
 *
 * - [withSync] serializes syncs for the same [ServerAccountId] and isolates coordinator-initiated
 *   preemption so callers (e.g., multi-server batch syncs and periodic schedulers) receive the
 *   `onPreempted` fallback instead of an unhandled [CancellationException], while true external
 *   caller cancellation still propagates.
 * - [withAccountLock] serializes non-cancellable account mutations (such as enabling an account)
 *   without registering as a preemptable sync.
 * - [cancelSyncAndRun] preempts any active sync for the account and waits for it to exit cleanly
 *   before modifying account state or wiping catalog rows.
 */
class ServerSyncCoordinator {
    private val slotsMutex = Mutex()
    private val slots = LinkedHashMap<ServerAccountId, AccountSlot>()

    val syncingAccountIds: StateFlow<Set<ServerAccountId>>
        field = MutableStateFlow<Set<ServerAccountId>>(emptySet())

    suspend fun <T> withSync(
        accountId: ServerAccountId,
        onPreempted: () -> T,
        block: suspend () -> T,
    ): T {
        val slot = acquireSlot(accountId, cancelPendingSync = false, isSync = true)
        return try {
            slot.mutex.withLock {
                runTrackedSync(slot = slot, onPreempted = onPreempted, block = block)
            }
        } finally {
            withContext(NonCancellable) {
                releaseSlot(accountId, slot, decrementPendingCancels = false, isSync = true)
            }
        }
    }

    suspend fun <T> withAccountLock(
        accountId: ServerAccountId,
        block: suspend () -> T,
    ): T {
        val slot = acquireSlot(accountId, cancelPendingSync = false)
        return try {
            slot.mutex.withLock { block() }
        } finally {
            withContext(NonCancellable) {
                releaseSlot(accountId, slot, decrementPendingCancels = false)
            }
        }
    }

    suspend fun <T> cancelSyncAndRun(
        accountId: ServerAccountId,
        block: suspend () -> T,
    ): T {
        val slot = acquireSlot(accountId, cancelPendingSync = true)
        var isPendingCancelCleared = false
        return try {
            slot.mutex.withLock {
                clearPendingCancel(slot)
                isPendingCancelCleared = true
                block()
            }
        } finally {
            withContext(NonCancellable) {
                releaseSlot(
                    accountId = accountId,
                    slot = slot,
                    decrementPendingCancels = !isPendingCancelCleared,
                )
            }
        }
    }

    private suspend fun <T> runTrackedSync(
        slot: AccountSlot,
        onPreempted: () -> T,
        block: suspend () -> T,
    ): T {
        return coroutineScope {
            val syncJob = async(start = CoroutineStart.LAZY) { block() }
            val handle = registerActiveSync(slot, syncJob)
            if (handle == null) {
                syncJob.cancel()
                return@coroutineScope onPreempted()
            }
            try {
                syncJob.start()
                syncJob.join()
                val isPreempted = syncJob.isCancelled && slotsMutex.withLock { handle.isPreempted }
                if (isPreempted) onPreempted() else syncJob.await()
            } finally {
                withContext(NonCancellable) { clearActiveSync(slot, handle) }
            }
        }
    }

    private suspend fun acquireSlot(
        accountId: ServerAccountId,
        cancelPendingSync: Boolean,
        isSync: Boolean = false,
    ): AccountSlot = slotsMutex.withLock {
        val slot = slots.getOrPut(accountId) { AccountSlot() }
        slot.activeCallers += 1
        if (isSync) {
            slot.syncCallers += 1
            publishSyncingAccountsLocked()
        }
        if (cancelPendingSync) {
            slot.pendingCancels += 1
            slot.activeSync?.let { active ->
                active.isPreempted = true
                active.job?.cancel(SyncPreemptedException())
            }
        }
        slot
    }

    private suspend fun registerActiveSync(
        slot: AccountSlot,
        syncJob: Job?,
    ): ActiveSyncHandle? = slotsMutex.withLock {
        if (slot.pendingCancels > 0) {
            return@withLock null
        }
        ActiveSyncHandle(job = syncJob).also { handle -> slot.activeSync = handle }
    }

    private suspend fun clearActiveSync(
        slot: AccountSlot,
        handle: ActiveSyncHandle,
    ) {
        slotsMutex.withLock {
            if (slot.activeSync === handle) {
                slot.activeSync = null
            }
        }
    }

    private suspend fun clearPendingCancel(slot: AccountSlot) {
        slotsMutex.withLock {
            slot.pendingCancels = (slot.pendingCancels - 1).coerceAtLeast(0)
        }
    }

    private suspend fun releaseSlot(
        accountId: ServerAccountId,
        slot: AccountSlot,
        decrementPendingCancels: Boolean,
        isSync: Boolean = false,
    ) {
        slotsMutex.withLock {
            slot.activeCallers -= 1
            if (isSync) {
                slot.syncCallers -= 1
                publishSyncingAccountsLocked()
            }
            if (decrementPendingCancels) {
                slot.pendingCancels = (slot.pendingCancels - 1).coerceAtLeast(0)
            }
            pruneIfIdleLocked(accountId, slot)
        }
    }

    private fun publishSyncingAccountsLocked() {
        syncingAccountIds.value = slots.filterValues { slot -> slot.syncCallers > 0 }.keys.toSet()
    }

    private fun pruneIfIdleLocked(
        accountId: ServerAccountId,
        slot: AccountSlot,
    ) {
        if (slot.isIdle() && slots[accountId] === slot) {
            slots.remove(accountId)
        }
    }

    private class SyncPreemptedException :
        CancellationException("Sync preempted by pending account state change")

    private class ActiveSyncHandle(
        val job: Job?,
        var isPreempted: Boolean = false,
    )

    private class AccountSlot {
        val mutex = Mutex()
        var activeCallers: Int = 0
        var syncCallers: Int = 0
        var pendingCancels: Int = 0
        var activeSync: ActiveSyncHandle? = null

        fun isIdle(): Boolean {
            val hasNoCallers = activeCallers == 0 && pendingCancels == 0
            val isUnlocked = !mutex.isLocked && activeSync == null
            return hasNoCallers && isUnlocked
        }
    }
}
