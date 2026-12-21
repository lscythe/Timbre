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

package dev.lscythe.app.timbre.data.library

import arrow.core.Either
import arrow.core.raise.either
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.preferences.LocalRescanSchedule
import dev.lscythe.app.timbre.core.preferences.LocalScanRecord
import dev.lscythe.app.timbre.core.preferences.TimbreSettings
import dev.lscythe.app.timbre.core.preferences.TimbreSettingsRepository
import dev.lscythe.app.timbre.domain.library.LibraryRepository
import dev.lscythe.app.timbre.domain.library.LocalScanController
import dev.lscythe.app.timbre.domain.library.LocalScanOutcome
import dev.lscythe.app.timbre.domain.library.LocalScanState
import dev.lscythe.app.timbre.domain.library.LocalScanTrigger
import dev.lscythe.app.timbre.domain.library.SyncSummary
import kotlin.time.Clock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private const val OUTCOME_BUFFER_CAPACITY = 8

class DefaultLocalScanController
internal constructor(
    private val syncLocalSource: suspend () -> Either<AppError, SyncSummary>,
    private val settingsRepository: TimbreSettingsRepository,
    private val scope: CoroutineScope,
    private val clockEpochMs: () -> Long,
    private val removeLocalSource: suspend () -> Either<AppError, Int> = { Either.Right(0) },
) : LocalScanController {
    private val scanLoopActive = MutableStateFlow(false)
    private val pendingTrigger = MutableStateFlow<LocalScanTrigger?>(null)
    private val scanJob = MutableStateFlow<Job?>(null)
    private val removalLock = Mutex()
    private val outcomeFlow =
        MutableSharedFlow<LocalScanOutcome>(
            extraBufferCapacity = OUTCOME_BUFFER_CAPACITY,
            onBufferOverflow = BufferOverflow.DROP_OLDEST,
        )

    override val state: StateFlow<LocalScanState>
        field = MutableStateFlow(LocalScanState())

    override val outcomes: Flow<LocalScanOutcome> = outcomeFlow.asSharedFlow()

    constructor(
        libraryRepository: LibraryRepository,
        settingsRepository: TimbreSettingsRepository,
        scope: CoroutineScope,
        clockEpochMs: () -> Long = { Clock.System.now().toEpochMilliseconds() },
    ) : this(
        syncLocalSource = { libraryRepository.syncSource(LocalSourceId) },
        settingsRepository = settingsRepository,
        scope = scope,
        clockEpochMs = clockEpochMs,
        removeLocalSource = { libraryRepository.removeSourceCatalog(LocalSourceId) },
    )

    override suspend fun removeLocalLibrary(): Either<AppError, Int> {
        pendingTrigger.value = null
        scanJob.value?.cancelAndJoin()
        return removalLock.withLock {
            either {
                settingsRepository
                    .update { current ->
                        current.copy(
                            localMusicFolders = emptyList(),
                            lastLocalScan = null,
                            isLocalSourceEnabled = false,
                        )
                    }
                    .map {}
                    .bind()
                removeLocalSource().bind()
            }
                .onRight {
                    state.update { current ->
                        current.copy(isPermissionRequired = false, lastError = null)
                    }
                }
        }
    }

    override fun requestScan(trigger: LocalScanTrigger) {
        pendingTrigger.update { current -> strongest(current, trigger) }
        if (!scanLoopActive.compareAndSet(expect = false, update = true)) {
            return
        }
        state.update { current -> current.copy(isScanning = true, lastError = null) }
        val job = scope.launch(start = CoroutineStart.LAZY) { runPendingScans() }
        scanJob.value = job
        job.invokeOnCompletion { onScanLoopFinished() }
        job.start()
    }

    private suspend fun runPendingScans() {
        while (true) {
            val trigger = pendingTrigger.getAndUpdate { null } ?: break
            scanOnce(trigger)
        }
    }

    private fun onScanLoopFinished() {
        state.update { current -> current.copy(isScanning = false) }
        scanLoopActive.value = false
        if (scope.isActive) {
            pendingTrigger.value?.let(::requestScan)
        }
    }

    private suspend fun scanOnce(trigger: LocalScanTrigger) {
        removalLock.withLock {
            val settings = settingsRepository.settings.first()
            if (isScanAllowed(trigger, settings)) {
                syncLocalSource()
                    .fold(
                        ifLeft = { error -> handleFailure(error, trigger) },
                        ifRight = { summary -> handleSuccess(summary, trigger) },
                    )
            }
        }
    }

    private fun isScanAllowed(trigger: LocalScanTrigger, settings: TimbreSettings): Boolean =
        when (trigger) {
            LocalScanTrigger.MANUAL -> true
            LocalScanTrigger.REFRESH -> settings.isLocalSourceEnabled
            LocalScanTrigger.AUTOMATIC ->
                settings.isLocalSourceEnabled &&
                    settings.localLibrary.rescanSchedule != LocalRescanSchedule.MANUAL_ONLY
        }

    private fun handleFailure(error: AppError, trigger: LocalScanTrigger) {
        if (error is AppError.Source.ProviderFailure && error.isAuthorizationRequired) {
            state.update { current ->
                current.copy(isPermissionRequired = true, lastError = null)
            }
            outcomeFlow.tryEmit(LocalScanOutcome.PermissionRequired(trigger))
        } else {
            state.update { current -> current.copy(lastError = error) }
            outcomeFlow.tryEmit(LocalScanOutcome.Failed(error, trigger))
        }
    }

    private suspend fun handleSuccess(summary: SyncSummary, trigger: LocalScanTrigger) {
        state.update { current -> current.copy(isPermissionRequired = false, lastError = null) }
        val record =
            LocalScanRecord(completedAtEpochMs = clockEpochMs(), trackCount = summary.scannedCount)
        settingsRepository
            .update { current ->
                when {
                    trigger == LocalScanTrigger.MANUAL ->
                        current.copy(lastLocalScan = record, isLocalSourceEnabled = true)
                    current.isLocalSourceEnabled -> current.copy(lastLocalScan = record)
                    else -> current
                }
            }
            .onLeft { error -> outcomeFlow.tryEmit(LocalScanOutcome.Failed(error, trigger)) }
        outcomeFlow.tryEmit(LocalScanOutcome.Completed(summary, trigger))
    }

    private fun strongest(current: LocalScanTrigger?, requested: LocalScanTrigger) =
        listOfNotNull(current, requested).minBy(TriggerPriority::indexOf)

    private companion object {
        val LocalSourceId = SourceId("builtin.local")
        val TriggerPriority =
            listOf(LocalScanTrigger.MANUAL, LocalScanTrigger.REFRESH, LocalScanTrigger.AUTOMATIC)
    }
}
