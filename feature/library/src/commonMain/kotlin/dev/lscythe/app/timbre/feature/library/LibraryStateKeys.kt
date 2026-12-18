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
import kotlinx.serialization.builtins.serializer

/** Persists the active [LibraryTab] name in Jetpack AppState's DataStore-backed StateStore. */
object LibraryTabKey : StateStoreKey<String>(LibraryTab.ALL.name), PersistToDataStore<String> {
    override val name: String = "library.selected_tab"
    override val serializer: KSerializer<String> = String.serializer()
}

object LibrarySourceScopeKey : StateStoreKey<String>(""), PersistToDataStore<String> {
    override val name: String = "library.source_scope"
    override val serializer: KSerializer<String> = String.serializer()
}

/** Persists the current Library search query in Jetpack AppState's DataStore-backed StateStore. */
object LibrarySearchQueryKey : StateStoreKey<String>(""), PersistToDataStore<String> {
    override val name: String = "library.search_query"
    override val serializer: KSerializer<String> = String.serializer()
}
