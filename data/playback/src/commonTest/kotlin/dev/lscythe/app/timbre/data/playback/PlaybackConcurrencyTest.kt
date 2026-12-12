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

import arrow.core.right
import dev.lscythe.app.timbre.core.audio.AudioEngineEvent
import dev.lscythe.app.timbre.core.model.PlaybackStatus
import dev.lscythe.app.timbre.core.model.QueueItem
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import kotlin.random.Random
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runTest

class PlaybackConcurrencyTest :
    FunSpec({
        test("ignores outgoing track PositionUpdated and Ended while incoming stream resolves") {
            runTest {
                val track2ResolveGate = CompletableDeferred<Unit>()
                val slowSource =
                    fakeMusicSource(id = LocalSourceId.value) { providerTrackId, _ ->
                        if (providerTrackId == "provider-2") {
                            track2ResolveGate.await()
                        }
                        listOf(defaultFlacCandidate(url = "file:///$providerTrackId.flac")).right()
                    }
                val fixture =
                    createPlaybackFixture(
                        sources = setOf(slowSource),
                        tracks = listOf(SampleTrack1, SampleTrack2, SampleTrack3),
                    )

                fixture.controller.playQueue(listOf(SampleTrack1, SampleTrack2, SampleTrack3))
                testScheduler.runCurrent()
                fixture.controller.state.value.status shouldBe PlaybackStatus.PLAYING
                val stopCountBeforeSkip = fixture.engine.stopCount

                // Skip to track 2 while its stream resolution suspends.
                fixture.controller.skipNext()
                testScheduler.runCurrent()
                fixture.controller.state.value.currentTrack shouldBe SampleTrack2
                fixture.controller.state.value.status shouldBe PlaybackStatus.BUFFERING
                fixture.engine.stopCount shouldBe stopCountBeforeSkip + 1

                // Late events from outgoing track 1 arrive before track 2 finishes resolving.
                fixture.engine.emitEvent(
                    AudioEngineEvent.PositionUpdated(150_000L, SampleTrack1.durationMs),
                )
                fixture.engine.emitEvent(AudioEngineEvent.Ended)
                testScheduler.runCurrent()

                // Track 2 must not have corrupted position, bogus PlayEvent, or double-advance.
                fixture.controller.state.value.currentTrack shouldBe SampleTrack2
                fixture.controller.state.value.queue.currentIndex shouldBe 1
                fixture.controller.state.value.positionMs shouldBe 0L
                fixture.controller.state.value.status shouldBe PlaybackStatus.BUFFERING
                fixture.historyStore.events.shouldBeEmpty()

                // Once track 2 resolves, playback starts cleanly at index 1.
                track2ResolveGate.complete(Unit)
                testScheduler.runCurrent()
                fixture.controller.state.value.currentTrack shouldBe SampleTrack2
                fixture.controller.state.value.queue.currentIndex shouldBe 1
                fixture.controller.state.value.status shouldBe PlaybackStatus.PLAYING
                fixture.controller.state.value.positionMs shouldBe 0L
                fixture.historyStore.events.shouldBeEmpty()
            }
        }

        test("preserves immediate Ended emitted during engine.loadAndPlay without clobbering") {
            runTest {
                val fixture = createPlaybackFixture(tracks = listOf(SampleTrack1))
                fixture.engine.isEmittingPlayingOnLoad = false
                fixture.engine.loadResultProvider = {
                    fixture.engine.emitEvent(AudioEngineEvent.Playing)
                    fixture.engine.emitEvent(AudioEngineEvent.Ended)
                    Unit.right()
                }

                fixture.controller.playQueue(listOf(SampleTrack1))
                testScheduler.runCurrent()

                fixture.controller.state.value.status shouldBe PlaybackStatus.ENDED
                fixture.historyStore.events.shouldHaveSize(1)
                val event = fixture.historyStore.events.single()
                event.trackId shouldBe SampleTrack1.id
                event.sourceId shouldBe LocalSourceId
                event.isCompleted shouldBe true
                event.isSkipped shouldBe false

                // Subsequent stop must not double-record a skip event.
                fixture.controller.stop()
                testScheduler.runCurrent()
                fixture.historyStore.events.shouldHaveSize(1)
            }
        }

        test("handles duplicate tracks distinctly across shuffle toggle and queue removal") {
            runTest {
                val tracks = listOf(SampleTrack1, SampleTrack2, SampleTrack1, SampleTrack3)
                val fixture = createPlaybackFixture(tracks = tracks, random = Random(seed = 7))

                // Play the SECOND copy of SampleTrack1 (index 2).
                fixture.controller.playQueue(tracks, startIndex = 2)
                testScheduler.runCurrent()
                fixture.controller.state.value.queue.currentIndex shouldBe 2

                // Toggle shuffle ON: anchors the second copy at index 0.
                fixture.controller.toggleShuffle()
                testScheduler.runCurrent()
                fixture.controller.state.value.queue.isShuffled shouldBe true
                fixture.controller.state.value.queue.currentIndex shouldBe 0

                // Toggle shuffle OFF: must restore to index 2 (NOT index 0!).
                fixture.controller.toggleShuffle()
                testScheduler.runCurrent()
                fixture.controller.state.value.queue.isShuffled shouldBe false
                fixture.controller.state.value.queue.currentIndex shouldBe 2

                // Toggle shuffle ON again and remove the other SampleTrack1 copy.
                fixture.controller.toggleShuffle()
                testScheduler.runCurrent()
                val otherCopyIndex =
                    fixture.controller.state.value.queue.items.indexOfLast { item ->
                        item.trackId == SampleTrack1.id
                    }
                fixture.controller.removeFromQueue(otherCopyIndex)
                testScheduler.runCurrent()

                // Toggle shuffle OFF: index 0 copy was removed, so remaining order is [2, 1, 3]
                // with active second copy now at index 1.
                fixture.controller.toggleShuffle()
                testScheduler.runCurrent()
                fixture.controller.state.value.queue.items
                    .map(QueueItem::trackId)
                    .shouldContainExactly(SampleTrack2.id, SampleTrack1.id, SampleTrack3.id)
                fixture.controller.state.value.queue.currentIndex shouldBe 1
            }
        }
    })
