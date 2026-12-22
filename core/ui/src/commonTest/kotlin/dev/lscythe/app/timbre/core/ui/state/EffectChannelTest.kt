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

package dev.lscythe.app.timbre.core.ui.state

import dev.lscythe.app.timbre.core.ui.track.formatDurationMs
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class EffectChannelTest :
    FunSpec({
        context("EffectChannel") {
            test("delivers effects in FIFO order to an active collector") {
                runTest {
                    val channel = EffectChannel<String>()
                    val received = mutableListOf<String>()

                    val collector =
                        launch(UnconfinedTestDispatcher(testScheduler)) {
                            channel.effects.take(3).toList(received)
                        }

                    channel.send("first")
                    channel.send("second")
                    channel.send("third")
                    collector.join()

                    received.shouldContainExactly("first", "second", "third")
                }
            }

            test("buffers effects sent before a collector attaches") {
                runTest {
                    val channel = EffectChannel<Int>()

                    channel.send(1)
                    channel.send(2)
                    channel.send(3)

                    val received = channel.effects.take(3).toList()
                    received.shouldContainExactly(1, 2, 3)
                }
            }
        }

        context("formatDurationMs") {
            test("formats zero, sub-hour, hour-plus, and negative durations") {
                formatDurationMs(0L) shouldBe "0:00"
                formatDurationMs(999L) shouldBe "0:00"
                formatDurationMs(65_000L) shouldBe "1:05"
                formatDurationMs(225_000L) shouldBe "3:45"
                formatDurationMs(3_661_000L) shouldBe "1:01:01"
                formatDurationMs(3_725_000L) shouldBe "1:02:05"
                formatDurationMs(-5_000L) shouldBe "0:00"
            }
        }
    })
