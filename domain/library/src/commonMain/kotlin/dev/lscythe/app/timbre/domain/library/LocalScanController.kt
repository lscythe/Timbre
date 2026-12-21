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

package dev.lscythe.app.timbre.domain.library

import arrow.core.Either
import dev.lscythe.app.timbre.core.common.AppError
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

enum class LocalScanTrigger {
    MANUAL,
    REFRESH,
    AUTOMATIC,
}

data class LocalScanState(
    val isScanning: Boolean = false,
    val isPermissionRequired: Boolean = false,
    val lastError: AppError? = null,
)

sealed interface LocalScanOutcome {
    val trigger: LocalScanTrigger

    data class Completed(val summary: SyncSummary, override val trigger: LocalScanTrigger) :
        LocalScanOutcome

    data class PermissionRequired(override val trigger: LocalScanTrigger) : LocalScanOutcome

    data class Failed(val error: AppError, override val trigger: LocalScanTrigger) :
        LocalScanOutcome
}

interface LocalScanController {
    val state: StateFlow<LocalScanState>
    val outcomes: Flow<LocalScanOutcome>

    fun requestScan(trigger: LocalScanTrigger)

    suspend fun removeLocalLibrary(): Either<AppError, Int>
}
