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
import dev.lscythe.app.timbre.core.model.ServerAccountId
import dev.lscythe.app.timbre.domain.server.RemoteSyncScheduler
import dev.lscythe.app.timbre.domain.server.SyncAllEnabledServersUseCase
import dev.lscythe.app.timbre.domain.server.SyncServerAccountUseCase
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class CoroutineRemoteSyncScheduler(
    private val syncServerAccount: SyncServerAccountUseCase,
    private val syncAllEnabledServers: SyncAllEnabledServersUseCase,
    private val scope: CoroutineScope,
    private val interval: Duration = DEFAULT_SYNC_INTERVAL,
) : RemoteSyncScheduler {
    private val commandChannel = Channel<SchedulerCommand>(Channel.UNLIMITED)
    private val syncMutex = Mutex()
    private var periodicJob: Job? = null
    private val immediateJobs = LinkedHashMap<ServerAccountId?, Job>()

    init {
        require(interval.isPositive()) { "Sync interval must be positive" }
        scope.launch {
            for (command in commandChannel) {
                handleCommand(command)
            }
        }
    }

    override fun configurePeriodicSync(isEnabled: Boolean) {
        commandChannel.trySend(SchedulerCommand.ConfigurePeriodic(isEnabled))
    }

    override fun scheduleImmediateSync(accountId: ServerAccountId?) {
        commandChannel.trySend(SchedulerCommand.ScheduleImmediate(accountId))
    }

    override fun cancelAll() {
        commandChannel.trySend(SchedulerCommand.CancelAll)
    }

    private suspend fun handleCommand(command: SchedulerCommand) {
        when (command) {
            is SchedulerCommand.ConfigurePeriodic -> handleConfigurePeriodic(command.isEnabled)
            is SchedulerCommand.ScheduleImmediate -> handleScheduleImmediate(command.accountId)
            SchedulerCommand.CancelAll -> handleCancelAll()
        }
    }

    private fun handleConfigurePeriodic(isEnabled: Boolean) {
        if (!isEnabled) {
            periodicJob?.cancel()
            periodicJob = null
            return
        }
        if (periodicJob?.isActive == true) {
            return
        }
        periodicJob = scope.launch {
            while (isActive) {
                delay(interval)
                runSerialized { syncAllEnabledServers() }
            }
        }
    }

    private suspend fun handleScheduleImmediate(accountId: ServerAccountId?) {
        val iterator = immediateJobs.entries.iterator()
        while (iterator.hasNext()) {
            val entry = iterator.next()
            if (entry.key != accountId && !entry.value.isActive) {
                iterator.remove()
            }
        }
        immediateJobs.remove(accountId)?.cancelAndJoin()
        immediateJobs[accountId] = scope.launch {
            runSerialized {
                if (accountId == null) {
                    syncAllEnabledServers()
                } else {
                    syncServerAccount(accountId)
                }
            }
        }
    }

    private fun handleCancelAll() {
        periodicJob?.cancel()
        periodicJob = null
        immediateJobs.values.forEach(Job::cancel)
        immediateJobs.clear()
    }

    private suspend fun runSerialized(block: suspend () -> Unit) {
        syncMutex.withLock {
            when (Either.catch { block() }) {
                is Either.Left,
                is Either.Right -> Unit
            }
        }
    }

    private sealed interface SchedulerCommand {
        data class ConfigurePeriodic(val isEnabled: Boolean) : SchedulerCommand

        data class ScheduleImmediate(val accountId: ServerAccountId?) : SchedulerCommand

        data object CancelAll : SchedulerCommand
    }

    companion object {
        val DEFAULT_SYNC_INTERVAL: Duration = 6.hours
    }
}
