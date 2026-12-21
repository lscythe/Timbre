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

package dev.lscythe.app.timbre.di

import arrow.core.Either
import arrow.core.right
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.domain.library.LocalScanController
import dev.lscythe.app.timbre.domain.library.LocalScanOutcome
import dev.lscythe.app.timbre.domain.library.LocalScanState
import dev.lscythe.app.timbre.domain.library.LocalScanTrigger
import dev.lscythe.app.timbre.source.local.LocalAudioChangeSource
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class StartLocalLibraryAutoScanTest :
    FunSpec({
        test("requests an automatic scan once at start") {
            runTest {
                val controller = RecordingLocalScanController()
                val changes = FakeLocalAudioChangeSource()

                startLocalLibraryAutoScan(controller, changes, backgroundScope)
                runCurrent()

                controller.requests shouldContainExactly listOf(LocalScanTrigger.AUTOMATIC)
            }
        }

        test("requests another scan once after a burst of changes settles") {
            runTest {
                val controller = RecordingLocalScanController()
                val changes = FakeLocalAudioChangeSource()
                startLocalLibraryAutoScan(controller, changes, backgroundScope)
                runCurrent()

                repeat(5) {
                    changes.emit()
                    advanceTimeBy(200.milliseconds)
                }
                advanceTimeBy(3.seconds)

                controller.requests shouldContainExactly
                    listOf(LocalScanTrigger.AUTOMATIC, LocalScanTrigger.AUTOMATIC)
            }
        }

        test("requests a scan for each separate burst of changes") {
            runTest {
                val controller = RecordingLocalScanController()
                val changes = FakeLocalAudioChangeSource()
                startLocalLibraryAutoScan(controller, changes, backgroundScope)
                runCurrent()

                changes.emit()
                advanceTimeBy(5.seconds)
                changes.emit()
                advanceTimeBy(5.seconds)

                controller.requests.size shouldBe 3
            }
        }
    })

private class RecordingLocalScanController : LocalScanController {
    val requests = mutableListOf<LocalScanTrigger>()

    override val state: StateFlow<LocalScanState> = MutableStateFlow(LocalScanState())
    override val outcomes: Flow<LocalScanOutcome> = emptyFlow()

    override fun requestScan(trigger: LocalScanTrigger) {
        requests += trigger
    }

    override suspend fun removeLocalLibrary(): Either<AppError, Int> = 0.right()
}

private class FakeLocalAudioChangeSource : LocalAudioChangeSource {
    private val source = MutableSharedFlow<Unit>(extraBufferCapacity = 16)

    override val changes: Flow<Unit> = source

    suspend fun emit() {
        source.emit(Unit)
    }
}
