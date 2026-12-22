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

package dev.lscythe.app.timbre.core.ui.track

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.ints.shouldBeInRange
import io.kotest.matchers.shouldBe

class PlayingIndicatorTest :
    FunSpec({
        val frames = 0 until 240

        test("holds the cellular signal shape while paused") {
            frames.forEach { frame ->
                playingIndicatorBarHeights(frame = frame, isPlaying = false)
                    .shouldContainExactly(6, 10, 16)
            }
        }

        test("keeps every playing bar on the pixel grid between the base and full height") {
            frames.forEach { frame ->
                playingIndicatorBarHeights(frame = frame, isPlaying = true).forEach { height ->
                    height shouldBeInRange 4..16
                    height % 2 shouldBe 0
                }
            }
        }

        test("moves each bar through several heights while playing") {
            repeat(3) { bar ->
                frames
                    .map { frame -> playingIndicatorBarHeights(frame, isPlaying = true)[bar] }
                    .toSet()
                    .size shouldBeGreaterThan 3
            }
        }

        test("moves the bars out of phase with each other") {
            frames.count { frame ->
                playingIndicatorBarHeights(frame, isPlaying = true).toSet().size > 1
            } shouldBeGreaterThan frames.count() * 3 / 4
        }

        test("animates only the current track while playback runs") {
            TrackPlaybackState.of(isCurrent = false, isPlaybackActive = true) shouldBe
                TrackPlaybackState.INACTIVE
            TrackPlaybackState.of(isCurrent = true, isPlaybackActive = false) shouldBe
                TrackPlaybackState.PAUSED
            TrackPlaybackState.of(isCurrent = true, isPlaybackActive = true) shouldBe
                TrackPlaybackState.PLAYING
        }
    })
