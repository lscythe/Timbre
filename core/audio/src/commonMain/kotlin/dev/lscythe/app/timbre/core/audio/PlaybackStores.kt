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

package dev.lscythe.app.timbre.core.audio

import dev.lscythe.app.timbre.core.data.PlayHistoryStore
import dev.lscythe.app.timbre.core.data.QueueStore
import dev.lscythe.app.timbre.core.data.TrackLookup

/** Persistence stores used by [PlaybackController] for queue hydration and play history. */
data class PlaybackStores(
    val trackLookup: TrackLookup,
    val queueStore: QueueStore,
    val playHistoryStore: PlayHistoryStore,
)
