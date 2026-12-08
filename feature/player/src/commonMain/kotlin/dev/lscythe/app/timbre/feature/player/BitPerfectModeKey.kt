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

package dev.lscythe.app.timbre.feature.player

import androidx.appstate.datastore.PersistToDataStore
import androidx.appstate.statestore.StateStoreKey
import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.serializer

/** Persists the user's bit-perfect mode preference in Jetpack AppState's StateStore. */
object BitPerfectModeKey : StateStoreKey<Boolean>(false), PersistToDataStore<Boolean> {
    override val name: String = "player.bit_perfect_mode"
    override val serializer: KSerializer<Boolean> = Boolean.serializer()
}
