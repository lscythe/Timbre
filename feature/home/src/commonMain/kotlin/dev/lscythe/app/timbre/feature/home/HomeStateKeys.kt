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

package dev.lscythe.app.timbre.feature.home

import androidx.appstate.datastore.PersistToDataStore
import androidx.appstate.statestore.StateStoreKey
import dev.lscythe.app.timbre.domain.library.curation.HomeAlbumFilter
import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.serializer

/** Persists the active [HomeAlbumFilter] name in Jetpack AppState's DataStore-backed StateStore. */
object HomeAlbumFilterKey :
    StateStoreKey<String>(HomeAlbumFilter.NEW.name), PersistToDataStore<String> {
    override val name: String = "home.album_filter"
    override val serializer: KSerializer<String> = String.serializer()
}

/** Persists the suggested-mood rotation offset in Jetpack AppState's StateStore. */
object HomeMoodOffsetKey : StateStoreKey<Int>(0), PersistToDataStore<Int> {
    override val name: String = "home.mood_offset"
    override val serializer: KSerializer<Int> = Int.serializer()
}
