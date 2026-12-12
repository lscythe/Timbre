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

import dev.lscythe.app.timbre.core.model.RepeatMode
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.feature.player.queue.AutoplayTrackUi
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import kotlinx.collections.immutable.persistentListOf

class PlayerUiStateTest :
    FunSpec({
        fun queued(index: Int, id: String) =
            QueueTrackUi(
                index = index,
                trackId = TrackId(id),
                title = id,
                artistDisplayName = "Artist",
                artworkUri = null,
                durationMs = 1_000L,
                isCurrent = index == 0,
            )

        val suggestion =
            AutoplayTrackUi(
                trackId = TrackId("suggested"),
                title = "Suggested",
                artistDisplayName = "Artist",
                artworkUri = null,
                glyphSeed = "suggested",
            )

        fun singleTrackState(repeatMode: RepeatMode) =
            PlayerUiState(
                queueItems = persistentListOf(queued(0, "only")),
                currentQueueIndex = 0,
                repeatMode = repeatMode,
                autoplayTracks = persistentListOf(suggestion),
            )

        test("repeat all on a single-track queue shows that track next, not a suggestion") {
            singleTrackState(RepeatMode.ALL).nextUpTrack?.trackId shouldBe TrackId("only")
        }

        test("repeat one shows the current track next") {
            val state =
                singleTrackState(RepeatMode.ONE)
                    .copy(queueItems = persistentListOf(queued(0, "a"), queued(1, "b")))

            state.nextUpTrack?.trackId shouldBe TrackId("a")
        }

        test("repeat off at the end of the queue previews the autoplay suggestion") {
            singleTrackState(RepeatMode.OFF).nextUpTrack?.trackId shouldBe TrackId("suggested")
        }
    })
