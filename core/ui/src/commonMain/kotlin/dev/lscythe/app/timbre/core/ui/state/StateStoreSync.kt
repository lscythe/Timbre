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
import androidx.appstate.statestore.StateStore
import androidx.appstate.statestore.StateStoreKey
import androidx.compose.runtime.snapshotFlow
import androidx.datastore.core.CorruptionException
import androidx.datastore.core.DataStore
import androidx.datastore.core.okio.OkioSerializer
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import okio.BufferedSink
import okio.BufferedSource

internal typealias PersistedValues = Map<String, String>

internal object PersistedValuesSerializer : OkioSerializer<PersistedValues> {
    private val serializer = MapSerializer(String.serializer(), String.serializer())

    override val defaultValue: PersistedValues = emptyMap()

    override suspend fun readFrom(source: BufferedSource): PersistedValues {
        val raw = source.readUtf8()
        if (raw.isEmpty()) {
            return defaultValue
        }
        return try {
            Json.decodeFromString(serializer, raw)
        } catch (exception: SerializationException) {
            throw CorruptionException("Unable to decode the saved UI state JSON", exception)
        }
    }

    @Suppress("MissingUseCall")
    override suspend fun writeTo(t: PersistedValues, sink: BufferedSink) {
        sink.writeUtf8(Json.encodeToString(serializer, t))
    }
}

internal suspend fun StateStore.syncPersistedKeys(dataStore: DataStore<PersistedValues>) =
    coroutineScope {
        val syncedKeys = mutableSetOf<StateStoreKey<*>>()
        snapshotFlow { keys.toSet() }
            .collect { registeredKeys ->
                registeredKeys.forEach { key ->
                    if (key is PersistToDataStore<*> && syncedKeys.add(key)) {
                        @Suppress("UNCHECKED_CAST")
                        launch {
                            syncKey(
                                key = key as StateStoreKey<Any?>,
                                name = key.name,
                                serializer = key.serializer as KSerializer<Any?>,
                                dataStore = dataStore,
                            )
                        }
                    }
                }
            }
    }

private suspend fun <T> StateStore.syncKey(
    key: StateStoreKey<T>,
    name: String,
    serializer: KSerializer<T>,
    dataStore: DataStore<PersistedValues>,
) {
    var lastSynced = key.defaultValue
    dataStore.data.first()[name]?.let { saved ->
        lastSynced = Json.decodeFromString(serializer, saved)
        set(key, lastSynced)
    }
    snapshotFlow { get(key).value }
        .collect { value ->
            if (value != lastSynced) {
                val encoded = Json.encodeToString(serializer, value)
                dataStore.updateData { persisted -> persisted + (name to encoded) }
                lastSynced = value
            }
        }
}
