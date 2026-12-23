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

package dev.lscythe.app.timbre.feature.library

import androidx.appstate.datastore.PersistToDataStore
import androidx.appstate.statestore.StateStoreKey
import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer

object LibraryChipKey : StateStoreKey<String>(""), PersistToDataStore<String> {
    override val name: String = "library.selected_chip"
    override val serializer: KSerializer<String> = String.serializer()
}

object LibrarySubChipKey : StateStoreKey<String>(""), PersistToDataStore<String> {
    override val name: String = "library.selected_sub_chip"
    override val serializer: KSerializer<String> = String.serializer()
}

object LibrarySortsKey :
    StateStoreKey<Map<String, String>>(emptyMap()), PersistToDataStore<Map<String, String>> {
    override val name: String = "library.sorts"
    override val serializer: KSerializer<Map<String, String>> =
        MapSerializer(String.serializer(), String.serializer())
}

object LibraryLayoutKey :
    StateStoreKey<String>(LibraryLayout.LIST.name), PersistToDataStore<String> {
    override val name: String = "library.layout"
    override val serializer: KSerializer<String> = String.serializer()
}

object LibrarySourceKey : StateStoreKey<String>(""), PersistToDataStore<String> {
    override val name: String = "library.selected_source"
    override val serializer: KSerializer<String> = String.serializer()
}

object LibrarySearchQueryKey : StateStoreKey<String>(""), PersistToDataStore<String> {
    override val name: String = "library.search_query"
    override val serializer: KSerializer<String> = String.serializer()
}
