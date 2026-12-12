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

import dev.lscythe.app.timbre.core.model.PlaybackOrigin
import dev.lscythe.app.timbre.core.model.TrackId
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe

class StartTrackMixUseCaseTest :
    FunSpec({
        test("plays a mix seeded by the track and labels it after the seed") {
            val seed = track("seed", artist = "artist")
            val library = listOf(track("other"), seed, track("same-artist", artist = "artist"))
            val playback = RecordingPlaybackController()

            val started = StartTrackMixUseCase(FakeLibraryRepository(library), playback)(seed.id)

            started shouldBe seed
            playback.playQueueCalls shouldHaveSize 1
            val call = playback.playQueueCalls.single()
            call.tracks.first() shouldBe seed
            call.startIndex shouldBe 0
            call.origin shouldBe PlaybackOrigin.Autoplay(reason = "seed mix")
        }

        test("does nothing for a seed missing from the library") {
            val playback = RecordingPlaybackController()

            StartTrackMixUseCase(FakeLibraryRepository(emptyList()), playback)(TrackId("missing"))
                .shouldBeNull()
            playback.playQueueCalls.shouldBeEmpty()
        }
    })
