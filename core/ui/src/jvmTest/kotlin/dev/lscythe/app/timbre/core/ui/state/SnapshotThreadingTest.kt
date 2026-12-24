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

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import dev.lscythe.app.timbre.core.common.AppDispatchers
import dev.lscythe.app.timbre.core.common.DefaultAppDispatchers
import io.kotest.assertions.nondeterministic.eventually
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainOnly
import io.kotest.matchers.shouldBe
import java.nio.file.Files
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.cancel
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.Path.Companion.toOkioPath

private const val MAIN_THREAD = "fake-main"

private object FakeMainDispatchers : AppDispatchers {
    override val main: CoroutineDispatcher =
        Executors.newSingleThreadExecutor { task ->
                Thread(task, MAIN_THREAD).apply { isDaemon = true }
            }
            .asCoroutineDispatcher()
    override val io: CoroutineDispatcher = DefaultAppDispatchers.io
    override val default: CoroutineDispatcher = DefaultAppDispatchers.default
}

private fun currentThreadName(): String = Thread.currentThread().name.substringBefore(" @")

class SnapshotThreadingTest :
    FunSpec({
        test("state transforms and store sync notify snapshot observers only on the main thread") {
            val tempDir = Files.createTempDirectory("timbre-snapshot-threading")
            val scope = CoroutineScope(SupervisorJob() + FakeMainDispatchers.default)
            val notifyingThreads = ConcurrentHashMap.newKeySet<String>()
            val buildThreads = ConcurrentHashMap.newKeySet<String>()
            val observer = Snapshot.registerApplyObserver { _, _ ->
                notifyingThreads += currentThreadName()
            }
            try {
                val store =
                    createTimbreStateStore(
                        fileSystem = FileSystem.SYSTEM,
                        producePath = { tempDir.resolve("ui_state.json").toOkioPath() },
                        scope = scope,
                        mainDispatcher = FakeMainDispatchers.main,
                    )
                store[PersistedTabKey]
                var count by mutableIntStateOf(0)
                val uiState =
                    launchUiStateTransform(
                        initialValue = "",
                        scope = scope,
                        dispatchers = FakeMainDispatchers,
                    ) {
                        rememberBuiltOn(FakeMainDispatchers.default, input = count) { current ->
                                buildThreads += currentThreadName()
                                "count $current"
                            }
                            .orEmpty()
                    }

                eventually(5.seconds) { uiState.value shouldBe "count 0" }
                withContext(FakeMainDispatchers.default) {
                    count = 1
                    store[PersistedTabKey] = "library"
                }
                eventually(5.seconds) {
                    uiState.value shouldBe "count 1"
                    Files.readString(tempDir.resolve("ui_state.json")) shouldBe
                        """{"selected_tab":"\"library\""}"""
                }

                notifyingThreads shouldContainOnly setOf(MAIN_THREAD)
                (MAIN_THREAD in buildThreads) shouldBe false
            } finally {
                observer.dispose()
                scope.cancel()
                tempDir.toFile().deleteRecursively()
            }
        }
    })
