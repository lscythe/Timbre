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

package dev.lscythe.app.timbre.domain.playback

import dev.lscythe.app.timbre.core.model.TrackId
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe

class QueueTrackUseCaseTest :
    FunSpec({
        val song = track("song")

        test("queues a track right after the current one") {
            val playback = RecordingPlaybackController(currentTrack = track("playing"))
            val queueTrack = QueueTrackUseCase(FakeLibraryRepository(listOf(song)), playback)

            val queued = queueTrack(song.id, QueuePosition.NEXT)

            queued shouldBe QueuedTrack(title = "song", hasStartedPlayback = false)
            playback.enqueueCalls shouldContainExactly
                listOf(EnqueueCall(listOf(song), isPlayNext = true))
        }

        test("queues a track at the end and reports it started playback when idle") {
            val playback = RecordingPlaybackController(currentTrack = null)
            val queueTrack = QueueTrackUseCase(FakeLibraryRepository(listOf(song)), playback)

            val queued = queueTrack(song.id, QueuePosition.LAST)

            queued shouldBe QueuedTrack(title = "song", hasStartedPlayback = true)
            playback.enqueueCalls shouldContainExactly
                listOf(EnqueueCall(listOf(song), isPlayNext = false))
        }

        test("does nothing for a track missing from the library") {
            val playback = RecordingPlaybackController()
            val queueTrack = QueueTrackUseCase(FakeLibraryRepository(emptyList()), playback)

            queueTrack(TrackId("missing"), QueuePosition.NEXT).shouldBeNull()
            playback.enqueueCalls.shouldBeEmpty()
        }
    })
