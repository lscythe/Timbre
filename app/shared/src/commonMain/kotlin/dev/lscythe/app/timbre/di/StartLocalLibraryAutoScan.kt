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

package dev.lscythe.app.timbre.di

import dev.lscythe.app.timbre.domain.library.LocalScanController
import dev.lscythe.app.timbre.domain.library.LocalScanTrigger
import dev.lscythe.app.timbre.source.local.LocalAudioChangeSource
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.launch

private val ChangeDebounce: Duration = 2.seconds

fun startLocalLibraryAutoScan(appGraph: TimbreAppGraph, scope: CoroutineScope): Job =
    startLocalLibraryAutoScan(
        controller = appGraph.localScanController,
        changeSource = appGraph.localAudioChangeSource,
        scope = scope,
    )

@OptIn(FlowPreview::class)
internal fun startLocalLibraryAutoScan(
    controller: LocalScanController,
    changeSource: LocalAudioChangeSource,
    scope: CoroutineScope,
): Job = scope.launch {
    controller.requestScan(LocalScanTrigger.AUTOMATIC)
    changeSource.changes.debounce(ChangeDebounce).collect {
        controller.requestScan(LocalScanTrigger.AUTOMATIC)
    }
}
