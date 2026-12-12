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

import dev.lscythe.app.timbre.core.model.AlbumId
import dev.lscythe.app.timbre.core.model.PlaybackOrigin
import dev.lscythe.app.timbre.core.model.PlaybackStatus
import dev.lscythe.app.timbre.core.model.QueueItem
import dev.lscythe.app.timbre.domain.playback.SavedQueue
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest

class PlaybackQueueRestoreTest :
    FunSpec({
        test("restoreSavedQueue hydrates queue without auto-playing or overwriting active queue") {
            runTest {
                val fixture =
                    createPlaybackFixture(tracks = listOf(SampleTrack1, SampleTrack2, SampleTrack3))
                fixture.queueStore.savedItems =
                    listOf(
                        QueueItem(
                            position = 1,
                            trackId = SampleTrack1.id,
                            sourceId = LocalSourceId,
                        ),
                        QueueItem(
                            position = 0,
                            trackId = SampleTrack3.id,
                            sourceId = LocalSourceId,
                        ),
                    )

                fixture.controller.restoreSavedQueue()
                testScheduler.runCurrent()

                val restored = fixture.controller.state.value
                restored.status shouldBe PlaybackStatus.IDLE
                restored.currentTrack shouldBe SampleTrack3
                restored.queue.currentIndex shouldBe 0
                restored.queue.items
                    .map(QueueItem::trackId)
                    .shouldContainExactly(SampleTrack3.id, SampleTrack1.id)
                fixture.engine.loadedStreams.shouldBeEmpty()

                fixture.controller.play()
                testScheduler.runCurrent()
                fixture.controller.state.value.status shouldBe PlaybackStatus.PLAYING

                fixture.queueStore.savedItems =
                    listOf(
                        QueueItem(
                            position = 0,
                            trackId = SampleTrack2.id,
                            sourceId = LocalSourceId,
                        ),
                    )
                fixture.controller.restoreSavedQueue()
                testScheduler.runCurrent()
                fixture.controller.state.value.queue.items
                    .map(QueueItem::trackId)
                    .shouldContainExactly(SampleTrack3.id, SampleTrack1.id)
            }
        }

        test("persists the current queue position and restores it after a restart") {
            runTest {
                val tracks = listOf(SampleTrack1, SampleTrack2, SampleTrack3)
                val beforeRestart = createPlaybackFixture(tracks = tracks)
                beforeRestart.controller.playQueue(tracks, startIndex = 0)
                beforeRestart.controller.skipNext()
                beforeRestart.controller.skipNext()
                testScheduler.runCurrent()

                beforeRestart.queueStore.saved.currentPosition shouldBe 2

                val afterRestart = createPlaybackFixture(tracks = tracks)
                afterRestart.queueStore.saved = beforeRestart.queueStore.saved
                afterRestart.controller.restoreSavedQueue()
                testScheduler.runCurrent()

                val restored = afterRestart.controller.state.value
                restored.currentTrack shouldBe SampleTrack3
                restored.queue.currentIndex shouldBe 2
            }
        }

        test("keeps the queue's origin across a restart") {
            runTest {
                val tracks = listOf(SampleTrack1, SampleTrack2)
                val album = PlaybackOrigin.Album(albumId = AlbumId("album-1"), title = "Low Tide")
                val beforeRestart = createPlaybackFixture(tracks = tracks)
                beforeRestart.controller.playQueue(tracks, startIndex = 0, origin = album)
                testScheduler.runCurrent()

                beforeRestart.queueStore.saved.origin shouldBe album

                val afterRestart = createPlaybackFixture(tracks = tracks)
                afterRestart.queueStore.saved = beforeRestart.queueStore.saved
                afterRestart.controller.restoreSavedQueue()
                testScheduler.runCurrent()

                afterRestart.controller.state.value.queue.origin shouldBe album
            }
        }

        test("restoreSavedQueue starts from the first track when the current one was removed") {
            runTest {
                val fixture = createPlaybackFixture(tracks = listOf(SampleTrack1, SampleTrack3))
                fixture.queueStore.saved =
                    SavedQueue(
                        items =
                            listOf(SampleTrack1, SampleTrack2, SampleTrack3).mapIndexed {
                                position,
                                track ->
                                QueueItem(position, track.id, LocalSourceId)
                            },
                        currentPosition = 1,
                    )

                fixture.controller.restoreSavedQueue()
                testScheduler.runCurrent()

                val restored = fixture.controller.state.value
                restored.currentTrack shouldBe SampleTrack1
                restored.queue.items
                    .map(QueueItem::trackId)
                    .shouldContainExactly(SampleTrack1.id, SampleTrack3.id)
            }
        }
    })
