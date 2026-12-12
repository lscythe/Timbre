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

package dev.lscythe.app.timbre.feature.player.queue

import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.feature.player.QueueTrackUi
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly

class QueueDragReorderTest :
    FunSpec({
        fun upcoming(index: Int, id: String) =
            QueueTrackUi(
                index = index,
                trackId = TrackId(id),
                title = id,
                artistDisplayName = "Artist",
                artworkUri = null,
                durationMs = 1_000L,
                isCurrent = false,
            )

        test("gives previewed rows the queue index their position will have after the move") {
            val beforeMove = listOf(upcoming(5, "a"), upcoming(6, "b"), upcoming(7, "c"))
            val previewed = listOf(beforeMove[1], beforeMove[2], beforeMove[0])

            val reindexed = previewed.withQueueIndicesFrom(firstQueueIndex = 5)

            reindexed.map { it.index }.shouldContainExactly(5, 6, 7)
            reindexed.map { it.trackId.value }.shouldContainExactly("b", "c", "a")
            reindexed.map { it.entryKey }.shouldContainExactly(previewed.map { it.entryKey })
        }
    })
