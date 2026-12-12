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

package dev.lscythe.app.timbre.data.playback

import dev.lscythe.app.timbre.core.audio.AudioEngineEvent
import dev.lscythe.app.timbre.core.audio.SkipDirection
import dev.lscythe.app.timbre.core.model.PlaybackStatus
import dev.lscythe.app.timbre.core.model.RepeatMode
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest

class PlaybackTransitionTest :
    FunSpec({
        test("moving to the next track keeps the platform session while stopping clears it") {
            runTest {
                val fixture = createPlaybackFixture(tracks = listOf(SampleTrack1, SampleTrack2))

                fixture.controller.playQueue(listOf(SampleTrack1, SampleTrack2))
                testScheduler.runCurrent()
                fixture.engine.emitEvent(AudioEngineEvent.Ended)
                testScheduler.runCurrent()
                fixture.controller.skipPrevious()
                testScheduler.runCurrent()

                fixture.controller.state.value.currentTrack shouldBe SampleTrack1
                fixture.engine.clearCount shouldBe 0

                fixture.controller.stop()
                testScheduler.runCurrent()

                fixture.engine.clearCount shouldBe 1
            }
        }

        test("skip requests from system media controls move through the queue") {
            runTest {
                val tracks = listOf(SampleTrack1, SampleTrack2)
                val fixture = createPlaybackFixture(tracks = tracks)

                fixture.controller.playQueue(tracks)
                testScheduler.runCurrent()
                fixture.engine.requestSkip(SkipDirection.NEXT)
                testScheduler.runCurrent()
                fixture.controller.state.value.currentTrack shouldBe SampleTrack2

                fixture.engine.requestSkip(SkipDirection.PREVIOUS)
                testScheduler.runCurrent()
                fixture.controller.state.value.currentTrack shouldBe SampleTrack1
            }
        }

        test(
            "removing the playing last track ends playback instead of replaying the previous one",
        ) {
            runTest {
                val tracks = listOf(SampleTrack1, SampleTrack2, SampleTrack3)
                val fixture = createPlaybackFixture(tracks = tracks)

                fixture.controller.playQueue(tracks, startIndex = 2)
                testScheduler.runCurrent()
                fixture.controller.removeFromQueue(2)
                testScheduler.runCurrent()

                fixture.controller.state.value.status shouldBe PlaybackStatus.IDLE
                fixture.controller.state.value.currentTrack shouldBe SampleTrack2
                fixture.engine.loadedStreams shouldHaveSize 1
            }
        }

        test("removing the playing last track wraps to the first track under repeat all") {
            runTest {
                val tracks = listOf(SampleTrack1, SampleTrack2, SampleTrack3)
                val fixture = createPlaybackFixture(tracks = tracks)

                fixture.controller.playQueue(tracks, startIndex = 2)
                fixture.controller.setRepeatMode(RepeatMode.ALL)
                testScheduler.runCurrent()
                fixture.controller.removeFromQueue(2)
                testScheduler.runCurrent()

                fixture.controller.state.value.status shouldBe PlaybackStatus.PLAYING
                fixture.controller.state.value.currentTrack shouldBe SampleTrack1
                fixture.controller.state.value.queue.currentIndex shouldBe 0
            }
        }
    })
