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

import arrow.core.left
import arrow.core.right
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.model.AudioQuality
import dev.lscythe.app.timbre.core.model.DecoderKind
import dev.lscythe.app.timbre.core.model.PlaybackStatus
import dev.lscythe.app.timbre.core.model.QueueItem
import dev.lscythe.app.timbre.core.model.RepeatMode
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.model.TrackSource
import dev.lscythe.app.timbre.extension.api.ExtensionError
import dev.lscythe.app.timbre.extension.api.SourceAudioQuality
import dev.lscythe.app.timbre.extension.api.StreamCandidate
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlin.random.Random
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest

class PlaybackControllerTest :
    FunSpec({
        test("playQueue loads stream, populates activeStreamInfo, sets PLAYING, persists queue") {
            runTest {
                val fixture = createPlaybackFixture(tracks = listOf(SampleTrack1, SampleTrack2))

                fixture.controller.playQueue(listOf(SampleTrack1, SampleTrack2))
                testScheduler.runCurrent()

                val state = fixture.controller.state.value
                state.status shouldBe PlaybackStatus.PLAYING
                state.currentTrack shouldBe SampleTrack1
                state.durationMs shouldBe SampleTrack1.durationMs
                state.queue.currentIndex shouldBe 0
                state.queue.items
                    .map(QueueItem::trackId)
                    .shouldContainExactly(SampleTrack1.id, SampleTrack2.id)

                val info = state.activeStreamInfo.shouldNotBeNull()
                info.codec shouldBe "FLAC"
                info.sampleRateHz shouldBe 44_100
                info.bitDepth shouldBe 16
                info.quality shouldBe AudioQuality.LOSSLESS
                info.decoderKind shouldBe DecoderKind.PLATFORM_NATIVE
                info.sourceId shouldBe LocalSourceId

                fixture.queueStore.savedItems
                    .map(QueueItem::trackId)
                    .shouldContainExactly(SampleTrack1.id, SampleTrack2.id)
                fixture.engine.loadedStreams.shouldHaveSize(1)
            }
        }

        test("fails over to second source and emits AllProvidersExhausted when all fail") {
            runTest {
                val failingSource =
                    fakeMusicSource(id = "source.primary") { _, _ ->
                        ExtensionError.Network(message = "Upstream timeout").left()
                    }
                val fallbackSource =
                    fakeMusicSource(id = "source.fallback") { _, _ ->
                        listOf(
                                StreamCandidate(
                                    url = "https://fallback.example/track.flac",
                                    codec = "FLAC",
                                    mimeType = "audio/flac",
                                    sampleRateHz = 48_000,
                                    bitDepth = 24,
                                    quality = SourceAudioQuality.LOSSLESS,
                                ),
                            )
                            .right()
                    }
                val multiSourceTrack =
                    SampleTrack1.copy(
                        sources =
                            listOf(
                                TrackSource(
                                    SourceId("source.primary"),
                                    "p-1",
                                    "https://p/1",
                                    priority = 0,
                                ),
                                TrackSource(
                                    SourceId("source.fallback"),
                                    "f-1",
                                    "https://f/1",
                                    priority = 1,
                                ),
                            ),
                    )
                val doomedTrack =
                    SampleTrack2.copy(
                        sources =
                            listOf(
                                TrackSource(
                                    SourceId("source.primary"),
                                    "p-2",
                                    "https://p/2",
                                    priority = 0,
                                ),
                            ),
                    )
                val fixture =
                    createPlaybackFixture(
                        sources = setOf(failingSource, fallbackSource),
                        tracks = listOf(multiSourceTrack, doomedTrack),
                    )
                val observedErrors = mutableListOf<AppError.Playback>()
                val errorJob = backgroundScope.launch {
                    fixture.controller.errors.collect { observedErrors += it }
                }
                testScheduler.runCurrent()

                fixture.controller.playQueue(listOf(multiSourceTrack, doomedTrack))
                testScheduler.runCurrent()
                fixture.controller.state.value.status shouldBe PlaybackStatus.PLAYING
                fixture.controller.state.value.activeStreamInfo?.sourceId shouldBe
                    SourceId("source.fallback")

                fixture.controller.skipNext()
                testScheduler.runCurrent()
                fixture.controller.state.value.status shouldBe PlaybackStatus.ERROR
                fixture.controller.state.value.activeStreamInfo.shouldBeNull()
                observedErrors.shouldHaveSize(1)
                val exhausted =
                    observedErrors
                        .single()
                        .shouldBeInstanceOf<AppError.Playback.AllProvidersExhausted>()
                exhausted.attemptedSourceIds.shouldContainExactly("source.primary")
                errorJob.cancel()
            }
        }

        test("handles RepeatMode ONE, ALL, and OFF on Ended and cycles repeat modes") {
            runTest {
                val fixture = createPlaybackFixture(tracks = listOf(SampleTrack1, SampleTrack2))

                fixture.controller.state.value.queue.repeatMode shouldBe RepeatMode.OFF
                fixture.controller.cycleRepeatMode()
                testScheduler.runCurrent()
                fixture.controller.state.value.queue.repeatMode shouldBe RepeatMode.ALL
                fixture.controller.cycleRepeatMode()
                testScheduler.runCurrent()
                fixture.controller.state.value.queue.repeatMode shouldBe RepeatMode.ONE
                fixture.controller.cycleRepeatMode()
                testScheduler.runCurrent()
                fixture.controller.state.value.queue.repeatMode shouldBe RepeatMode.OFF

                fixture.controller.playQueue(listOf(SampleTrack1, SampleTrack2))
                testScheduler.runCurrent()

                fixture.controller.setRepeatMode(RepeatMode.ONE)
                fixture.engine.emitEvent(AudioEngineEvent.PositionUpdated(120_000L, 180_000L))
                fixture.engine.emitEvent(AudioEngineEvent.Ended)
                testScheduler.runCurrent()
                fixture.controller.state.value.queue.currentIndex shouldBe 0
                fixture.controller.state.value.positionMs shouldBe 0L
                fixture.controller.state.value.status shouldBe PlaybackStatus.PLAYING

                fixture.controller.setRepeatMode(RepeatMode.ALL)
                fixture.engine.emitEvent(AudioEngineEvent.Ended)
                testScheduler.runCurrent()
                fixture.controller.state.value.queue.currentIndex shouldBe 1

                fixture.engine.emitEvent(AudioEngineEvent.Ended)
                testScheduler.runCurrent()
                fixture.controller.state.value.queue.currentIndex shouldBe 0

                fixture.controller.setRepeatMode(RepeatMode.OFF)
                fixture.engine.emitEvent(AudioEngineEvent.Ended)
                testScheduler.runCurrent()
                fixture.engine.emitEvent(AudioEngineEvent.Ended)
                testScheduler.runCurrent()
                fixture.controller.state.value.status shouldBe PlaybackStatus.ENDED
            }
        }

        test("skipPrevious restarts at 0ms when position > 3s and steps back otherwise") {
            runTest {
                val fixture =
                    createPlaybackFixture(tracks = listOf(SampleTrack1, SampleTrack2, SampleTrack3))

                fixture.controller.playQueue(
                    listOf(SampleTrack1, SampleTrack2, SampleTrack3),
                    startIndex = 1,
                )
                testScheduler.runCurrent()

                fixture.engine.emitEvent(
                    AudioEngineEvent.PositionUpdated(4_500L, SampleTrack2.durationMs),
                )
                testScheduler.runCurrent()
                fixture.controller.skipPrevious()
                testScheduler.runCurrent()
                fixture.controller.state.value.queue.currentIndex shouldBe 1
                fixture.controller.state.value.positionMs shouldBe 0L
                fixture.engine.seekHistory.last() shouldBe 0L

                fixture.engine.emitEvent(
                    AudioEngineEvent.PositionUpdated(2_000L, SampleTrack2.durationMs),
                )
                testScheduler.runCurrent()
                fixture.controller.skipPrevious()
                testScheduler.runCurrent()
                fixture.controller.state.value.queue.currentIndex shouldBe 0
                fixture.controller.state.value.currentTrack shouldBe SampleTrack1

                fixture.controller.setRepeatMode(RepeatMode.ALL)
                fixture.controller.skipPrevious()
                testScheduler.runCurrent()
                fixture.controller.state.value.queue.currentIndex shouldBe 2
                fixture.controller.state.value.currentTrack shouldBe SampleTrack3
            }
        }

        test("toggleShuffle anchors current track and restores original order when disabled") {
            runTest {
                val tracks = listOf(SampleTrack1, SampleTrack2, SampleTrack3, SampleTrack4)
                val fixture = createPlaybackFixture(tracks = tracks, random = Random(seed = 42))

                fixture.controller.playQueue(tracks, startIndex = 2)
                testScheduler.runCurrent()

                val expectedRemaining =
                    listOf(SampleTrack1, SampleTrack2, SampleTrack4).shuffled(Random(seed = 42))
                fixture.controller.toggleShuffle()
                testScheduler.runCurrent()

                val shuffled = fixture.controller.state.value
                shuffled.queue.isShuffled shouldBe true
                shuffled.queue.currentIndex shouldBe 0
                shuffled.currentTrack shouldBe SampleTrack3
                shuffled.queue.items
                    .map(QueueItem::trackId)
                    .shouldContainExactly((listOf(SampleTrack3) + expectedRemaining).map(Track::id))
                fixture.engine.loadedStreams.shouldHaveSize(1)

                fixture.controller.toggleShuffle()
                testScheduler.runCurrent()

                val restored = fixture.controller.state.value
                restored.queue.isShuffled shouldBe false
                restored.queue.currentIndex shouldBe 2
                restored.currentTrack shouldBe SampleTrack3
                restored.queue.items
                    .map(QueueItem::trackId)
                    .shouldContainExactly(tracks.map(Track::id))
            }
        }

        test("logs PlayEvent on completion and skips >= 5s while ignoring skips < 5s") {
            runTest {
                var nowEpochMs = 10_000L
                val fixture =
                    createPlaybackFixture(
                        tracks = listOf(SampleTrack1, SampleTrack2, SampleTrack3),
                        clockEpochMs = { nowEpochMs },
                    )

                fixture.controller.playQueue(listOf(SampleTrack1, SampleTrack2, SampleTrack3))
                testScheduler.runCurrent()

                fixture.engine.emitEvent(
                    AudioEngineEvent.PositionUpdated(4_999L, SampleTrack1.durationMs),
                )
                testScheduler.runCurrent()
                fixture.controller.skipNext()
                testScheduler.runCurrent()
                fixture.historyStore.events.shouldBeEmpty()

                nowEpochMs = 20_000L
                fixture.engine.emitEvent(
                    AudioEngineEvent.PositionUpdated(15_000L, SampleTrack2.durationMs),
                )
                testScheduler.runCurrent()
                fixture.controller.skipNext()
                testScheduler.runCurrent()

                fixture.historyStore.events.shouldHaveSize(1)
                val skipped = fixture.historyStore.events[0]
                skipped.trackId shouldBe SampleTrack2.id
                skipped.sourceId shouldBe LocalSourceId
                skipped.playedDurationMs shouldBe 15_000L
                skipped.isCompleted shouldBe false
                skipped.isSkipped shouldBe true

                fixture.engine.emitEvent(
                    AudioEngineEvent.PositionUpdated(100_000L, SampleTrack3.durationMs),
                )
                fixture.engine.emitEvent(AudioEngineEvent.Ended)
                testScheduler.runCurrent()
                fixture.controller.stop()
                testScheduler.runCurrent()

                fixture.historyStore.events.shouldHaveSize(2)
                val completed = fixture.historyStore.events[1]
                completed.trackId shouldBe SampleTrack3.id
                completed.playedDurationMs shouldBe SampleTrack3.durationMs
                completed.isCompleted shouldBe true
                completed.isSkipped shouldBe false
            }
        }

        test("removeFromQueue adjusts currentIndex when removing before, after, and at active") {
            runTest {
                val tracks = listOf(SampleTrack1, SampleTrack2, SampleTrack3, SampleTrack4)
                val fixture = createPlaybackFixture(tracks = tracks)

                fixture.controller.playQueue(tracks, startIndex = 2)
                testScheduler.runCurrent()

                fixture.controller.removeFromQueue(3)
                testScheduler.runCurrent()
                fixture.controller.state.value.queue.currentIndex shouldBe 2
                fixture.controller.state.value.currentTrack shouldBe SampleTrack3

                fixture.controller.removeFromQueue(0)
                testScheduler.runCurrent()
                fixture.controller.state.value.queue.currentIndex shouldBe 1
                fixture.controller.state.value.currentTrack shouldBe SampleTrack3

                fixture.controller.removeFromQueue(1)
                testScheduler.runCurrent()
                fixture.controller.state.value.queue.currentIndex shouldBe 0
                fixture.controller.state.value.currentTrack shouldBe SampleTrack2
                fixture.controller.state.value.status shouldBe PlaybackStatus.IDLE

                fixture.controller.removeFromQueue(0)
                testScheduler.runCurrent()
                fixture.controller.state.value.queue.currentIndex shouldBe -1
                fixture.controller.state.value.queue.items.shouldBeEmpty()
                fixture.controller.state.value.currentTrack.shouldBeNull()
                fixture.controller.state.value.status shouldBe PlaybackStatus.IDLE
                fixture.queueStore.savedItems.shouldBeEmpty()
            }
        }

        test("cancels stale in-flight load on rapid switch and handles transport controls") {
            runTest {
                val firstTrackGate = CompletableDeferred<Unit>()
                val slowSource =
                    fakeMusicSource(id = LocalSourceId.value) { providerTrackId, _ ->
                        if (providerTrackId == "provider-1") {
                            firstTrackGate.await()
                        }
                        listOf(defaultFlacCandidate(url = "file:///$providerTrackId.flac")).right()
                    }
                val fixture =
                    createPlaybackFixture(
                        sources = setOf(slowSource),
                        tracks = listOf(SampleTrack1, SampleTrack2),
                    )

                fixture.controller.playQueue(listOf(SampleTrack1, SampleTrack2), startIndex = 0)
                fixture.controller.jumpToQueueIndex(1)
                firstTrackGate.complete(Unit)
                testScheduler.runCurrent()

                fixture.controller.state.value.currentTrack shouldBe SampleTrack2
                fixture.controller.state.value.status shouldBe PlaybackStatus.PLAYING

                fixture.engine.emitEvent(
                    AudioEngineEvent.PositionUpdated(positionMs = 12_000L, durationMs = 0L),
                )
                testScheduler.runCurrent()
                fixture.controller.state.value.positionMs shouldBe 12_000L
                fixture.controller.state.value.durationMs shouldBe SampleTrack2.durationMs

                fixture.controller.togglePlayPause()
                testScheduler.runCurrent()
                fixture.controller.state.value.status shouldBe PlaybackStatus.PAUSED

                fixture.controller.addToQueue(SampleTrack3)
                testScheduler.runCurrent()
                fixture.controller.state.value.queue.items
                    .map(QueueItem::trackId)
                    .shouldContainExactly(SampleTrack1.id, SampleTrack2.id, SampleTrack3.id)
            }
        }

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
    })
