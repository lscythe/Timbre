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

import androidx.appstate.datastore.StateStoreSerializer
import androidx.appstate.datastore.syncToDataStore
import androidx.appstate.statestore.StateStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.core.okio.OkioStorage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import okio.FileSystem
import okio.Path

/**
 * Creates a Jetpack AppState [StateStore] backed by an Okio DataStore file so keys implementing
 * [androidx.appstate.datastore.PersistToDataStore] survive process death without
 * `SavedStateHandle`.
 *
 * Synchronization runs in [scope] and terminates cleanly when [scope] is cancelled.
 */
fun createTimbreStateStore(
    fileSystem: FileSystem,
    producePath: () -> Path,
    scope: CoroutineScope,
): StateStore {
    val dataStore =
        DataStoreFactory.create(
            storage =
                OkioStorage(
                    fileSystem = fileSystem,
                    serializer = StateStoreSerializer,
                    producePath = producePath,
                ),
            corruptionHandler = ReplaceFileCorruptionHandler { StateStoreSerializer.defaultValue },
            scope = scope,
        )
    val stateStore = StateStore()
    scope.launch { stateStore.syncToDataStore(dataStore) }
    return stateStore
}

/** Creates an ephemeral in-memory [StateStore] with no disk persistence, suited for unit tests. */
fun createInMemoryTimbreStateStore(): StateStore = StateStore()
