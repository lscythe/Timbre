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
import dev.lscythe.app.timbre.core.audio.ResolvedAudioStream
import dev.lscythe.app.timbre.core.model.PlaybackStatus
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.model.TrackSource
import dev.lscythe.app.timbre.extension.api.MusicSource
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest

class PlaybackSourceRemovalTest :
    FunSpec({
        fun server(id: String, gate: CompletableDeferred<Unit>? = null): MusicSource =
            fakeMusicSource(id) { _, _ ->
                gate?.await()
                listOf(defaultFlacCandidate(url = id)).right()
            }

        fun trackIn(vararg sourceIds: String): Track =
            SampleTrack1.copy(
                sources =
                    sourceIds.mapIndexed { index, id ->
                        TrackSource(SourceId(id), "song", "https://$id/song", priority = index)
                    },
            )

        test("a playing song moves to another source when its own is removed") {
            runTest {
                val sources = MutableStateFlow(listOf(server("server.a"), server("server.b")))
                val track = trackIn("server.a", "server.b")
                val fixture = createPlaybackFixture(listOf(track), dynamicSources = sources)
                fixture.controller.playQueue(listOf(track))
                testScheduler.runCurrent()

                sources.value = sources.value.drop(1)
                testScheduler.runCurrent()

                fixture.engine.loadedStreams
                    .map(ResolvedAudioStream::url)
                    .shouldContainExactly("server.a", "server.b")
                fixture.controller.state.value.status shouldBe PlaybackStatus.PLAYING
            }
        }

        test("a playing song stops with an error when no other source has it") {
            runTest {
                val sources = MutableStateFlow(listOf(server("server.a")))
                val track = trackIn("server.a")
                val fixture = createPlaybackFixture(listOf(track), dynamicSources = sources)
                fixture.controller.playQueue(listOf(track))
                testScheduler.runCurrent()
                val stopsBefore = fixture.engine.stopCount

                sources.value = emptyList()
                testScheduler.runCurrent()

                fixture.engine.stopCount shouldBe stopsBefore + 1
                fixture.controller.state.value.status shouldBe PlaybackStatus.ERROR
            }
        }

        listOf(
                AudioEngineEvent.Paused to "paused",
                AudioEngineEvent.Ended to "finished",
            )
            .forEach { [event, description] ->
                test(
                    "a $description song is unloaded without starting when its source is removed",
                ) {
                    runTest {
                        val sources =
                            MutableStateFlow(listOf(server("server.a"), server("server.b")))
                        val track = trackIn("server.a", "server.b")
                        val fixture = createPlaybackFixture(listOf(track), dynamicSources = sources)
                        fixture.controller.playQueue(listOf(track))
                        testScheduler.runCurrent()
                        fixture.engine.emitEvent(event)
                        testScheduler.runCurrent()

                        sources.value = sources.value.drop(1)
                        testScheduler.runCurrent()

                        fixture.engine.clearCount shouldBe 1
                        fixture.controller.state.value.status shouldBe PlaybackStatus.IDLE
                        fixture.controller.state.value.currentTrack shouldBe track
                        fixture.controller.state.value.activeStreamInfo.shouldBeNull()

                        fixture.controller.play()
                        testScheduler.runCurrent()
                        fixture.engine.loadedStreams.last().url shouldBe "server.b"
                    }
                }
            }

        test("removing a source the song does not use leaves playback alone") {
            runTest {
                val sources = MutableStateFlow(listOf(server("server.a"), server("server.b")))
                val track = trackIn("server.a", "server.b")
                val fixture = createPlaybackFixture(listOf(track), dynamicSources = sources)
                fixture.controller.playQueue(listOf(track))
                testScheduler.runCurrent()

                sources.value = sources.value.dropLast(1)
                testScheduler.runCurrent()

                fixture.engine.loadedStreams
                    .map(ResolvedAudioStream::url)
                    .shouldContainExactly("server.a")
                fixture.controller.state.value.status shouldBe PlaybackStatus.PLAYING
            }
        }

        test("a stream is not started when its source is removed while it is being resolved") {
            runTest {
                val gate = CompletableDeferred<Unit>()
                val sources = MutableStateFlow(listOf(server("server.a", gate)))
                val track = trackIn("server.a")
                val fixture = createPlaybackFixture(listOf(track), dynamicSources = sources)
                fixture.controller.playQueue(listOf(track))
                testScheduler.runCurrent()

                sources.value = emptyList()
                gate.complete(Unit)
                testScheduler.runCurrent()

                fixture.engine.loadedStreams.shouldBeEmpty()
                fixture.controller.state.value.status shouldBe PlaybackStatus.ERROR
            }
        }
    })
