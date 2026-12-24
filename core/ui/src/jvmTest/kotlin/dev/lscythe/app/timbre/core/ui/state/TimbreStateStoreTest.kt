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

import androidx.appstate.datastore.PersistToDataStore
import androidx.appstate.statestore.StateStoreKey
import androidx.compose.runtime.snapshots.Snapshot
import dev.lscythe.app.timbre.core.common.DefaultAppDispatchers
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import java.nio.file.Files
import java.nio.file.Path as JvmPath
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.job
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.serializer
import okio.FileSystem
import okio.Path.Companion.toOkioPath

private object EphemeralFilterKey : StateStoreKey<String>("all")

internal object PersistedTabKey : StateStoreKey<String>("home"), PersistToDataStore<String> {
    override val name: String = "selected_tab"
    override val serializer: KSerializer<String> = String.serializer()
}

class TimbreStateStoreTest :
    FunSpec({
        val tempDirs = mutableListOf<JvmPath>()
        val activeScopes = mutableListOf<CoroutineScope>()

        afterTest {
            activeScopes.forEach { scope ->
                scope.cancel()
                scope.coroutineContext.job.join()
            }
            activeScopes.clear()

            tempDirs.forEach { dir -> dir.toFile().deleteRecursively() }
            tempDirs.clear()
        }

        test("in-memory store reads defaults and updates state") {
            val store = createInMemoryTimbreStateStore()

            store[EphemeralFilterKey].value shouldBe "all"

            store[EphemeralFilterKey] = "favorites"
            store[EphemeralFilterKey].value shouldBe "favorites"

            store.update(EphemeralFilterKey) { current -> "$current:lossless" }
            store[EphemeralFilterKey].value shouldBe "favorites:lossless"
        }

        test("writing a key that was never read registers it with its default") {
            val writtenStore = createInMemoryTimbreStateStore()
            writtenStore[EphemeralFilterKey] = "favorites"
            writtenStore[EphemeralFilterKey].value shouldBe "favorites"

            val updatedStore = createInMemoryTimbreStateStore()
            updatedStore.update(EphemeralFilterKey) { current -> "$current:lossless" }
            updatedStore[EphemeralFilterKey].value shouldBe "all:lossless"
        }

        test("DataStore-backed store persists durable keys and reloads across instances") {
            val tempDir = Files.createTempDirectory("timbre-statestore-test")
            tempDirs.add(tempDir)
            val storeFile = tempDir.resolve("ui_state.json")

            val writerScope = CoroutineScope(SupervisorJob() + DefaultAppDispatchers.default)
            activeScopes += writerScope
            val writerStore =
                createTimbreStateStore(
                    fileSystem = FileSystem.SYSTEM,
                    producePath = { storeFile.toOkioPath() },
                    scope = writerScope,
                    mainDispatcher = DefaultAppDispatchers.default,
                )

            writerStore[PersistedTabKey] = "library"
            Snapshot.sendApplyNotifications()

            withTimeout(5_000L) {
                while (
                    !Files.exists(storeFile) || !Files.readString(storeFile).contains("library")
                ) {
                    delay(25L)
                }
            }

            writerScope.cancel()
            writerScope.coroutineContext.job.join()
            activeScopes.remove(writerScope)

            val readerScope = CoroutineScope(SupervisorJob() + DefaultAppDispatchers.default)
            activeScopes += readerScope
            val readerStore =
                createTimbreStateStore(
                    fileSystem = FileSystem.SYSTEM,
                    producePath = { storeFile.toOkioPath() },
                    scope = readerScope,
                    mainDispatcher = DefaultAppDispatchers.default,
                )

            val restoredState = readerStore[PersistedTabKey]
            Snapshot.sendApplyNotifications()

            withTimeout(5_000L) {
                while (restoredState.value != "library") {
                    delay(25L)
                }
            }

            restoredState.value shouldBe "library"
        }
    })
