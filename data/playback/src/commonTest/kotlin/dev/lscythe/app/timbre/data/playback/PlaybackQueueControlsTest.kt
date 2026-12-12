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
import dev.lscythe.app.timbre.core.model.AlbumId
import dev.lscythe.app.timbre.core.model.PlaybackOrigin
import dev.lscythe.app.timbre.core.model.QueueItem
import dev.lscythe.app.timbre.domain.playback.AutoplayContinuation
import dev.lscythe.app.timbre.domain.playback.addTracksToQueue
import dev.lscythe.app.timbre.domain.playback.enqueuePlayNext
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest

class PlaybackQueueControlsTest :
    FunSpec({
        test("playNext plays the track right after the current one and keeps the queue") {
            runTest {
                val fixture =
                    createPlaybackFixture(tracks = listOf(SampleTrack1, SampleTrack2, SampleTrack3))
                fixture.controller.playQueue(listOf(SampleTrack1, SampleTrack2), startIndex = 0)
                testScheduler.runCurrent()

                fixture.controller.playNext(SampleTrack3)
                testScheduler.runCurrent()

                val state = fixture.controller.state.value
                state.currentTrack shouldBe SampleTrack3
                state.queue.currentIndex shouldBe 1
                state.queue.items
                    .map(QueueItem::trackId)
                    .shouldContainExactly(SampleTrack1.id, SampleTrack3.id, SampleTrack2.id)
                fixture.queueStore.saved.items
                    .map(QueueItem::trackId)
                    .shouldContainExactly(SampleTrack1.id, SampleTrack3.id, SampleTrack2.id)
            }
        }

        test("queuePlayRequests emits only when playQueue starts a non-empty queue") {
            runTest {
                val fixture = createPlaybackFixture(tracks = listOf(SampleTrack1, SampleTrack2))
                var emissions = 0
                val job = backgroundScope.launch {
                    fixture.controller.queuePlayRequests.collect { emissions++ }
                }
                testScheduler.runCurrent()

                fixture.controller.playQueue(emptyList())
                testScheduler.runCurrent()
                emissions shouldBe 0

                fixture.controller.playQueue(listOf(SampleTrack1, SampleTrack2), startIndex = 0)
                testScheduler.runCurrent()
                emissions shouldBe 1

                fixture.controller.skipNext()
                testScheduler.runCurrent()
                emissions shouldBe 1

                job.cancel()
            }
        }

        test("skipNext and track completion continue into autoplay from a single-track queue") {
            runTest {
                val fixture =
                    createPlaybackFixture(tracks = listOf(SampleTrack1, SampleTrack2, SampleTrack3))
                val autoplayQueue = ArrayDeque(listOf(SampleTrack2, SampleTrack3))
                fixture.controller.autoplayProvider = {
                    val next = autoplayQueue.removeFirstOrNull()
                    next?.let { track ->
                        AutoplayContinuation(
                            tracks = listOf(track),
                            origin = PlaybackOrigin.Autoplay(reason = "Same mood"),
                        )
                    }
                }

                fixture.controller.playQueue(
                    tracks = listOf(SampleTrack1),
                    startIndex = 0,
                    origin = PlaybackOrigin.Album(AlbumId("single-alb"), "Single"),
                )
                testScheduler.runCurrent()

                fixture.controller.skipNext()
                testScheduler.runCurrent()

                val afterSkip = fixture.controller.state.value
                afterSkip.currentTrack shouldBe SampleTrack2
                afterSkip.queue.currentIndex shouldBe 1
                afterSkip.queue.origin shouldBe PlaybackOrigin.Autoplay(reason = "Same mood")
                afterSkip.queue.items
                    .map(QueueItem::trackId)
                    .shouldContainExactly(SampleTrack1.id, SampleTrack2.id)

                fixture.controller.skipPrevious()
                testScheduler.runCurrent()
                fixture.controller.state.value.currentTrack shouldBe SampleTrack1

                fixture.controller.skipNext()
                testScheduler.runCurrent()
                fixture.engine.emitEvent(AudioEngineEvent.Ended)
                testScheduler.runCurrent()

                val afterEnded = fixture.controller.state.value
                afterEnded.currentTrack shouldBe SampleTrack3
                afterEnded.queue.currentIndex shouldBe 2
                afterEnded.queue.items
                    .map(QueueItem::trackId)
                    .shouldContainExactly(SampleTrack1.id, SampleTrack2.id, SampleTrack3.id)
            }
        }

        test("enqueuing with nothing loaded starts playing the enqueued tracks") {
            runTest {
                val fixture =
                    createPlaybackFixture(tracks = listOf(SampleTrack1, SampleTrack2, SampleTrack3))

                fixture.controller.enqueuePlayNext(listOf(SampleTrack2))
                testScheduler.runCurrent()

                val afterPlayNext = fixture.controller.state.value
                afterPlayNext.currentTrack shouldBe SampleTrack2
                afterPlayNext.queue.currentIndex shouldBe 0
                fixture.engine.loadedStreams shouldHaveSize 1

                fixture.controller.playQueue(emptyList())
                testScheduler.runCurrent()
                fixture.controller.addTracksToQueue(listOf(SampleTrack3, SampleTrack1))
                testScheduler.runCurrent()

                val afterAdd = fixture.controller.state.value
                afterAdd.currentTrack shouldBe SampleTrack3
                afterAdd.queue.items
                    .map(QueueItem::trackId)
                    .shouldContainExactly(SampleTrack3.id, SampleTrack1.id)
            }
        }

        test("skipNext with nothing loaded does not start autoplay") {
            runTest {
                val fixture = createPlaybackFixture(tracks = listOf(SampleTrack1, SampleTrack2))
                fixture.controller.autoplayProvider = {
                    AutoplayContinuation(
                        tracks = listOf(SampleTrack2),
                        origin = PlaybackOrigin.Autoplay(reason = "Same mood"),
                    )
                }

                fixture.controller.skipNext()
                testScheduler.runCurrent()

                fixture.controller.state.value.currentTrack.shouldBeNull()
                fixture.controller.state.value.queue.items.shouldBeEmpty()
                fixture.engine.loadedStreams.shouldBeEmpty()
            }
        }
    })
