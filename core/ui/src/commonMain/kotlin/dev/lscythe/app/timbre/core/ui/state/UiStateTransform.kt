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

package dev.lscythe.app.timbre.core.ui.state

import androidx.appstate.transform.RunnableTransformScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import dev.lscythe.app.timbre.core.common.AppDispatchers
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Runs a headless AppState transformation on the main dispatcher and publishes results to the
 * returned [State] via [SideEffect].
 *
 * Composing on a worker thread can deadlock with the UI over Compose's snapshot observer locks, so
 * expensive work belongs in [rememberBuiltOn] instead of [onUpdate].
 *
 * Unlike `transform(...)` (which uses `CoroutineStart.UNDISPATCHED`), this never executes snapshot
 * mutations synchronously on the caller's thread, avoiding concurrent snapshot conflicts when a
 * ViewModel is instantiated during an active Compose UI composition.
 *
 * Optional [beforeRun] runs before the headless composition starts so external snapshot stores
 * (such as `StateStore` keys) can be pre-registered outside composition.
 */
fun <T> launchUiStateTransform(
    initialValue: T,
    scope: CoroutineScope,
    dispatchers: AppDispatchers,
    beforeRun: () -> Unit = {},
    onUpdate: @Composable (T) -> T,
): State<T> {
    val resultState = mutableStateOf(initialValue)
    scope.launch(dispatchers.main) {
        beforeRun()
        val transformScope = RunnableTransformScope()
        val transformation =
            transformScope.launchTransform(initialState = initialValue) { previous ->
                val next = onUpdate(previous)
                SideEffect { resultState.value = next }
                next
            }
        try {
            transformScope.run()
        } finally {
            transformation.dispose()
        }
    }
    return resultState
}

@Composable
fun <I, T : Any> rememberBuiltOn(
    dispatcher: CoroutineDispatcher,
    input: I,
    build: (I) -> T,
): T? {
    val latestInput = rememberUpdatedState(input)
    val latestBuild = rememberUpdatedState(build)
    val built = remember { mutableStateOf<T?>(null) }
    LaunchedEffect(dispatcher) {
        snapshotFlow { latestInput.value }
            .collect { current ->
                val buildCurrent = latestBuild.value
                built.value = withContext(dispatcher) { buildCurrent(current) }
            }
    }
    return built.value
}
