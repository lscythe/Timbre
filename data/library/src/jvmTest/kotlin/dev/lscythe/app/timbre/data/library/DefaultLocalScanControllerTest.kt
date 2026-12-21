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

package dev.lscythe.app.timbre.data.library

import androidx.datastore.core.DataStore
import arrow.core.Either
import arrow.core.left
import arrow.core.right
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.preferences.LocalLibrarySettings
import dev.lscythe.app.timbre.core.preferences.LocalRescanSchedule
import dev.lscythe.app.timbre.core.preferences.LocalScanRecord
import dev.lscythe.app.timbre.core.preferences.TimbreSettings
import dev.lscythe.app.timbre.core.preferences.TimbreSettingsRepository
import dev.lscythe.app.timbre.domain.library.LocalScanOutcome
import dev.lscythe.app.timbre.domain.library.LocalScanTrigger
import dev.lscythe.app.timbre.domain.library.SyncSummary
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

private const val SCAN_TIME_MS = 1_700_000_000_000L
private val TwelveTracks = SyncSummary(scannedCount = 12, addedCount = 12, removedCount = 0)

@OptIn(ExperimentalCoroutinesApi::class)
class DefaultLocalScanControllerTest :
    FunSpec({
        test("a successful scan stores the scan record and emits Completed") {
            runTest {
                val harness = createHarness { TwelveTracks.right() }

                harness.controller.requestScan(LocalScanTrigger.MANUAL)
                advanceUntilIdle()

                harness.settings.settings.first().lastLocalScan shouldBe
                    LocalScanRecord(completedAtEpochMs = SCAN_TIME_MS, trackCount = 12)
                harness.outcomes shouldContainExactly
                    listOf(LocalScanOutcome.Completed(TwelveTracks, LocalScanTrigger.MANUAL))
                harness.controller.state.value.isScanning shouldBe false
                harness.controller.state.value.isPermissionRequired shouldBe false
            }
        }

        test("an authorization failure marks permission required and emits PermissionRequired") {
            runTest {
                val harness = createHarness {
                    AppError.Source.ProviderFailure(
                            sourceId = "builtin.local",
                            message = "denied",
                            isAuthorizationRequired = true,
                        )
                        .left()
                }

                harness.controller.requestScan(LocalScanTrigger.AUTOMATIC)
                advanceUntilIdle()

                harness.controller.state.value.isPermissionRequired shouldBe true
                harness.controller.state.value.lastError shouldBe null
                harness.outcomes shouldContainExactly
                    listOf(LocalScanOutcome.PermissionRequired(LocalScanTrigger.AUTOMATIC))
                harness.settings.settings.first().lastLocalScan shouldBe null
            }
        }

        test("another failure is kept in state and emitted as Failed") {
            runTest {
                val error = AppError.Storage.DatabaseFailure("disk full")
                val harness = createHarness { error.left() }

                harness.controller.requestScan(LocalScanTrigger.MANUAL)
                advanceUntilIdle()

                harness.controller.state.value.lastError shouldBe error
                harness.outcomes shouldContainExactly
                    listOf(LocalScanOutcome.Failed(error, LocalScanTrigger.MANUAL))
            }
        }

        test("a successful scan clears an earlier permission requirement") {
            runTest {
                var isDenied = true
                val harness = createHarness {
                    if (isDenied) {
                        AppError.Source.ProviderFailure(
                                sourceId = "builtin.local",
                                message = "denied",
                                isAuthorizationRequired = true,
                            )
                            .left()
                    } else {
                        TwelveTracks.right()
                    }
                }
                harness.controller.requestScan(LocalScanTrigger.AUTOMATIC)
                advanceUntilIdle()
                isDenied = false

                harness.controller.requestScan(LocalScanTrigger.MANUAL)
                advanceUntilIdle()

                harness.controller.state.value.isPermissionRequired shouldBe false
            }
        }

        test("a request during a running scan runs exactly one more scan") {
            runTest {
                val gate = CompletableDeferred<Unit>()
                var scanCount = 0
                val harness = createHarness {
                    scanCount += 1
                    if (scanCount == 1) gate.await()
                    TwelveTracks.right()
                }

                harness.controller.requestScan(LocalScanTrigger.MANUAL)
                runCurrent()
                harness.controller.state.value.isScanning shouldBe true
                harness.controller.requestScan(LocalScanTrigger.MANUAL)
                harness.controller.requestScan(LocalScanTrigger.AUTOMATIC)
                runCurrent()
                scanCount shouldBe 1

                gate.complete(Unit)
                advanceUntilIdle()

                scanCount shouldBe 2
                harness.controller.state.value.isScanning shouldBe false
            }
        }

        test("a manual request during an automatic scan is reported as manual") {
            runTest {
                val gate = CompletableDeferred<Unit>()
                var scanCount = 0
                val harness = createHarness {
                    scanCount += 1
                    if (scanCount == 1) gate.await()
                    TwelveTracks.right()
                }

                harness.controller.requestScan(LocalScanTrigger.AUTOMATIC)
                runCurrent()
                harness.controller.requestScan(LocalScanTrigger.MANUAL)
                gate.complete(Unit)
                advanceUntilIdle()

                harness.outcomes.map { outcome -> outcome.trigger } shouldContainExactly
                    listOf(LocalScanTrigger.AUTOMATIC, LocalScanTrigger.MANUAL)
            }
        }

        test("manual and automatic requests never overlap") {
            runTest {
                var active = 0
                var maxActive = 0
                val harness = createHarness {
                    active += 1
                    maxActive = maxOf(maxActive, active)
                    delay(10)
                    active -= 1
                    TwelveTracks.right()
                }

                repeat(5) {
                    harness.controller.requestScan(LocalScanTrigger.MANUAL)
                    harness.controller.requestScan(LocalScanTrigger.AUTOMATIC)
                    delay(3)
                }
                advanceUntilIdle()

                maxActive shouldBe 1
                harness.controller.state.value.isScanning shouldBe false
            }
        }

        test("removeLocalLibrary removes catalog, clears settings, disables source, resets state") {
            runTest {
                var removeCalls = 0
                val harness =
                    createHarness(
                        initialSettings =
                            TimbreSettings(
                                localMusicFolders = listOf("/music"),
                                lastLocalScan = LocalScanRecord(SCAN_TIME_MS, trackCount = 12),
                                isLocalSourceEnabled = true,
                            ),
                        removeLocalSource = {
                            removeCalls += 1
                            12.right()
                        },
                    )

                harness.controller.removeLocalLibrary() shouldBe 12.right()
                advanceUntilIdle()

                removeCalls shouldBe 1
                val updated = harness.settings.settings.first()
                updated.isLocalSourceEnabled shouldBe false
                updated.localMusicFolders shouldBe emptyList()
                updated.lastLocalScan shouldBe null
                harness.controller.state.value.isPermissionRequired shouldBe false
                harness.controller.state.value.lastError shouldBe null
            }
        }

        test("removal during a running scan cancels it and leaves the source disabled") {
            runTest {
                val enabledSettings =
                    TimbreSettings(
                        localMusicFolders = listOf("/music"),
                        isLocalSourceEnabled = true,
                    )
                var removeCalls = 0
                val harness =
                    createHarness(
                        initialSettings = enabledSettings,
                        removeLocalSource = {
                            removeCalls += 1
                            12.right()
                        },
                        sync = {
                            awaitCancellation()
                        },
                    )
                harness.controller.requestScan(LocalScanTrigger.MANUAL)
                runCurrent()
                harness.controller.state.value.isScanning shouldBe true

                harness.controller.removeLocalLibrary() shouldBe 12.right()
                advanceUntilIdle()

                removeCalls shouldBe 1
                val updated = harness.settings.settings.first()
                updated.isLocalSourceEnabled shouldBe false
                updated.lastLocalScan shouldBe null
                harness.controller.state.value.isScanning shouldBe false
            }
        }

        test("a failed settings write returns Left and removes nothing") {
            runTest {
                var removeCalls = 0
                val harness =
                    createHarness(
                        removeLocalSource = {
                            removeCalls += 1
                            12.right()
                        },
                        isSettingsWriteFailing = true,
                    )

                harness.controller.removeLocalLibrary().isLeft() shouldBe true

                removeCalls shouldBe 0
            }
        }

        test("a scan can run again after removal") {
            runTest {
                var scanCalls = 0
                val harness =
                    createHarness(
                        sync = {
                            scanCalls += 1
                            TwelveTracks.right()
                        },
                    )
                harness.controller.requestScan(LocalScanTrigger.MANUAL)
                runCurrent()
                harness.controller.removeLocalLibrary()
                advanceUntilIdle()
                scanCalls = 0

                harness.controller.requestScan(LocalScanTrigger.MANUAL)
                advanceUntilIdle()

                scanCalls shouldBe 1
                harness.controller.state.value.isScanning shouldBe false
                harness.settings.settings.first().isLocalSourceEnabled shouldBe true
            }
        }

        test("a refresh scan does nothing when the local source is disabled") {
            runTest {
                var scanCalls = 0
                val harness =
                    createHarness(
                        initialSettings = TimbreSettings(isLocalSourceEnabled = false),
                        sync = {
                            scanCalls += 1
                            TwelveTracks.right()
                        },
                    )

                harness.controller.requestScan(LocalScanTrigger.REFRESH)
                advanceUntilIdle()

                scanCalls shouldBe 0
                harness.settings.settings.first().isLocalSourceEnabled shouldBe false
                harness.controller.state.value.isScanning shouldBe false
            }
        }

        test("a refresh scan syncs under a manual only schedule") {
            runTest {
                var scanCalls = 0
                val harness =
                    createHarness(
                        initialSettings =
                            TimbreSettings(
                                isLocalSourceEnabled = true,
                                localLibrary =
                                    LocalLibrarySettings(
                                        rescanSchedule = LocalRescanSchedule.MANUAL_ONLY,
                                    ),
                            ),
                        sync = {
                            scanCalls += 1
                            TwelveTracks.right()
                        },
                    )

                harness.controller.requestScan(LocalScanTrigger.REFRESH)
                advanceUntilIdle()

                scanCalls shouldBe 1
                harness.settings.settings.first().lastLocalScan shouldBe
                    LocalScanRecord(completedAtEpochMs = SCAN_TIME_MS, trackCount = 12)
            }
        }

        test("a refresh request outranks automatic requests") {
            runTest {
                val gate = CompletableDeferred<Unit>()
                var scanCount = 0
                val harness =
                    createHarness(
                        initialSettings = TimbreSettings(isLocalSourceEnabled = true),
                        sync = {
                            scanCount += 1
                            if (scanCount == 1) gate.await()
                            TwelveTracks.right()
                        },
                    )
                harness.controller.requestScan(LocalScanTrigger.AUTOMATIC)
                runCurrent()
                harness.controller.requestScan(LocalScanTrigger.AUTOMATIC)
                harness.controller.requestScan(LocalScanTrigger.REFRESH)
                harness.controller.requestScan(LocalScanTrigger.AUTOMATIC)
                gate.complete(Unit)
                advanceUntilIdle()

                harness.outcomes.map { outcome -> outcome.trigger } shouldContainExactly
                    listOf(LocalScanTrigger.AUTOMATIC, LocalScanTrigger.REFRESH)
            }
        }

        test("automatic scan is skipped when local source is disabled or manual only") {
            runTest {
                var scanCalls = 0
                val disabledHarness =
                    createHarness(
                        initialSettings = TimbreSettings(isLocalSourceEnabled = false),
                        sync = {
                            scanCalls += 1
                            TwelveTracks.right()
                        },
                    )
                disabledHarness.controller.requestScan(LocalScanTrigger.AUTOMATIC)
                advanceUntilIdle()

                val manualOnlyHarness =
                    createHarness(
                        initialSettings =
                            TimbreSettings(
                                localLibrary =
                                    LocalLibrarySettings(
                                        rescanSchedule = LocalRescanSchedule.MANUAL_ONLY,
                                    ),
                            ),
                        sync = {
                            scanCalls += 1
                            TwelveTracks.right()
                        },
                    )
                manualOnlyHarness.controller.requestScan(LocalScanTrigger.AUTOMATIC)
                advanceUntilIdle()

                scanCalls shouldBe 0
            }
        }

        test("manual scan runs even when disabled and re-enables local source on success") {
            runTest {
                var scanCalls = 0
                val harness =
                    createHarness(
                        initialSettings = TimbreSettings(isLocalSourceEnabled = false),
                        sync = {
                            scanCalls += 1
                            TwelveTracks.right()
                        },
                    )

                harness.controller.requestScan(LocalScanTrigger.MANUAL)
                advanceUntilIdle()

                scanCalls shouldBe 1
                harness.settings.settings.first().isLocalSourceEnabled shouldBe true
            }
        }
    })

private class ControllerHarness(
    val controller: DefaultLocalScanController,
    val settings: TimbreSettingsRepository,
    val outcomes: MutableList<LocalScanOutcome>,
)

private fun TestScope.createHarness(
    initialSettings: TimbreSettings = TimbreSettings(),
    removeLocalSource: suspend () -> Either<AppError, Int> = { 0.right() },
    isSettingsWriteFailing: Boolean = false,
    sync: suspend () -> Either<AppError, SyncSummary> = { TwelveTracks.right() },
): ControllerHarness {
    val settings =
        TimbreSettingsRepository(InMemorySettingsDataStore(initialSettings, isSettingsWriteFailing))
    val scope = CoroutineScope(StandardTestDispatcher(testScheduler) + SupervisorJob())
    val controller =
        DefaultLocalScanController(
            syncLocalSource = sync,
            removeLocalSource = removeLocalSource,
            settingsRepository = settings,
            scope = scope,
            clockEpochMs = { SCAN_TIME_MS },
        )
    val outcomes = mutableListOf<LocalScanOutcome>()
    scope.launch { controller.outcomes.collect { outcomes += it } }
    runCurrent()
    return ControllerHarness(controller, settings, outcomes)
}

private class InMemorySettingsDataStore(
    initial: TimbreSettings = TimbreSettings(),
    private val isWriteFailing: Boolean = false,
) : DataStore<TimbreSettings> {
    private val state = MutableStateFlow(initial)

    override val data: Flow<TimbreSettings> = state

    override suspend fun updateData(
        transform: suspend (t: TimbreSettings) -> TimbreSettings,
    ): TimbreSettings {
        check(!isWriteFailing) { "disk full" }
        return transform(state.value).also { updated -> state.value = updated }
    }
}
