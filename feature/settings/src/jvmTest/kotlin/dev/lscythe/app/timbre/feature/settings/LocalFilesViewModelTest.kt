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

package dev.lscythe.app.timbre.feature.settings

import androidx.compose.runtime.snapshots.Snapshot
import dev.lscythe.app.timbre.core.common.AppDispatchers
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.common.LocalTimeProvider
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.settings_message_synced_tracks
import dev.lscythe.app.timbre.core.preferences.LocalScanRecord
import dev.lscythe.app.timbre.core.preferences.TimbreSettings
import dev.lscythe.app.timbre.core.preferences.TimbreSettingsRepository
import dev.lscythe.app.timbre.domain.library.LocalScanController
import dev.lscythe.app.timbre.domain.library.LocalScanOutcome
import dev.lscythe.app.timbre.domain.library.LocalScanState
import dev.lscythe.app.timbre.domain.library.LocalScanTrigger
import dev.lscythe.app.timbre.domain.library.SyncSummary
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield

private const val SETTLE_PASSES = 20
private val TwelveTracks = SyncSummary(scannedCount = 12, addedCount = 12, removedCount = 0)

class LocalFilesViewModelTest :
    BehaviorSpec({
        Given("a scan controller") {
            When("a scan is requested") {
                Then("a manual scan is requested from the controller") {
                    runTest {
                        val harness = createLocalFilesHarness()

                        harness.viewModel.onScanRequested()

                        harness.controller.requests shouldContainExactly
                            listOf(LocalScanTrigger.MANUAL)
                    }
                }
            }

            When("the controller is scanning and needs permission") {
                Then("the ui state mirrors the controller state") {
                    runTest {
                        val harness = createLocalFilesHarness()

                        harness.controller.state.value =
                            LocalScanState(isScanning = true, isPermissionRequired = true)
                        harness.settle()

                        harness.viewModel.uiState.value.isScanning shouldBe true
                        harness.viewModel.uiState.value.isPermissionRequired shouldBe true
                    }
                }
            }

            When("the controller reports an error") {
                Then("the error message is shown") {
                    runTest {
                        val harness = createLocalFilesHarness()

                        harness.controller.state.value =
                            LocalScanState(
                                lastError = AppError.Storage.DatabaseFailure("disk full"),
                            )
                        harness.settle()

                        harness.viewModel.uiState.value.scanError shouldBe "disk full"
                    }
                }
            }
        }

        Given("a stored scan record") {
            When("the screen state is built") {
                Then("the last scan comes from settings") {
                    runTest {
                        val harness =
                            createLocalFilesHarness(
                                initialSettings =
                                    TimbreSettings(
                                        lastLocalScan =
                                            LocalScanRecord(
                                                completedAtEpochMs = 1_700_000_000_000L,
                                                trackCount = 12,
                                            ),
                                    ),
                            )

                        harness.settle()

                        harness.viewModel.uiState.value.lastScan shouldBe
                            LastLocalScanUi(trackCount = 12, date = "2023-11-14")
                    }
                }
                Then("the date follows the device day, not UTC") {
                    runTest {
                        val harness =
                            createLocalFilesHarness(
                                initialSettings =
                                    TimbreSettings(
                                        lastLocalScan =
                                            LocalScanRecord(
                                                completedAtEpochMs = 1_700_000_000_000L,
                                                trackCount = 12,
                                            ),
                                    ),
                                localTimeProvider = FakeLocalTimeProvider(20_231_115L),
                            )

                        harness.settle()

                        harness.viewModel.uiState.value.lastScan shouldBe
                            LastLocalScanUi(trackCount = 12, date = "2023-11-15")
                    }
                }
            }
        }

        Given("outcomes from manual scans") {
            When("a scan completes") {
                Then("the synced track count is announced") {
                    runTest {
                        val harness = createLocalFilesHarness()
                        harness.settle()

                        harness.controller.emit(
                            LocalScanOutcome.Completed(TwelveTracks, LocalScanTrigger.MANUAL),
                        )
                        harness.settle()

                        harness.effects shouldContainExactly
                            listOf(
                                LocalFilesEffect.ShowMessage(
                                    UiText.Plural(
                                        I18nRes.plurals.settings_message_synced_tracks,
                                        12,
                                        12,
                                    ),
                                ),
                            )
                    }
                }
            }

            When("permission is required") {
                Then("the platform permission is requested") {
                    runTest {
                        val harness = createLocalFilesHarness()
                        harness.settle()

                        harness.controller.emit(
                            LocalScanOutcome.PermissionRequired(LocalScanTrigger.MANUAL),
                        )
                        harness.settle()

                        harness.effects shouldContainExactly
                            listOf(LocalFilesEffect.RequestAudioPermission)
                    }
                }
            }

            When("a scan fails") {
                Then("the error is shown as a message") {
                    runTest {
                        val harness = createLocalFilesHarness()
                        harness.settle()

                        harness.controller.emit(
                            LocalScanOutcome.Failed(
                                AppError.Storage.DatabaseFailure("disk full"),
                                LocalScanTrigger.MANUAL,
                            ),
                        )
                        harness.settle()

                        harness.effects shouldContainExactly
                            listOf(LocalFilesEffect.ShowMessage(UiText.Dynamic("disk full")))
                    }
                }
            }
        }

        Given("outcomes from automatic scans") {
            When("scans complete, fail or need permission") {
                Then("nothing is announced") {
                    runTest {
                        val harness = createLocalFilesHarness()
                        harness.settle()

                        harness.controller.emit(
                            LocalScanOutcome.Completed(TwelveTracks, LocalScanTrigger.AUTOMATIC),
                        )
                        harness.controller.emit(
                            LocalScanOutcome.PermissionRequired(LocalScanTrigger.AUTOMATIC),
                        )
                        harness.controller.emit(
                            LocalScanOutcome.Failed(
                                AppError.Storage.DatabaseFailure("disk full"),
                                LocalScanTrigger.AUTOMATIC,
                            ),
                        )
                        harness.settle()

                        harness.effects.shouldBeEmpty()
                    }
                }
            }
        }

        Given("the audio permission prompt") {
            When("permission is granted") {
                Then("a manual scan is requested") {
                    runTest {
                        val harness = createLocalFilesHarness()

                        harness.viewModel.onAudioPermissionResult(isGranted = true)

                        harness.controller.requests shouldContainExactly
                            listOf(LocalScanTrigger.MANUAL)
                    }
                }
            }

            When("permission is denied") {
                Then("no scan is requested") {
                    runTest {
                        val harness = createLocalFilesHarness()

                        harness.viewModel.onAudioPermissionResult(isGranted = false)

                        harness.controller.requests.shouldBeEmpty()
                    }
                }
            }
        }

        Given("a saved folder list") {
            When("a new folder is added twice") {
                Then("it is stored once and each add requests a scan") {
                    runTest {
                        val harness =
                            createLocalFilesHarness(
                                initialSettings =
                                    TimbreSettings(localMusicFolders = listOf("/music/a")),
                            )

                        harness.viewModel.onAddFolder("  /music/b  ")
                        harness.settle()
                        harness.viewModel.onAddFolder("/music/b")
                        harness.settle()

                        harness.viewModel.uiState.value.folders shouldBe
                            persistentListOf("/music/a", "/music/b")
                        harness.controller.requests.size shouldBe 2
                    }
                }
            }

            When("a blank folder is added") {
                Then("nothing changes") {
                    runTest {
                        val harness = createLocalFilesHarness()

                        harness.viewModel.onAddFolder("   ")
                        harness.settle()

                        harness.controller.requests.shouldBeEmpty()
                    }
                }
            }

            When("a folder is removed") {
                Then("it leaves the list and a scan is requested") {
                    runTest {
                        val harness =
                            createLocalFilesHarness(
                                initialSettings =
                                    TimbreSettings(localMusicFolders = listOf("/music/a", "/b")),
                            )

                        harness.viewModel.onRemoveFolder("/music/a")
                        harness.settle()

                        harness.viewModel.uiState.value.folders shouldBe persistentListOf("/b")
                        harness.controller.requests shouldContainExactly
                            listOf(LocalScanTrigger.MANUAL)
                    }
                }
            }
        }
    })

private class FakeLocalScanController : LocalScanController {
    val requests = mutableListOf<LocalScanTrigger>()

    override val state: MutableStateFlow<LocalScanState> = MutableStateFlow(LocalScanState())
    private val outcomeFlow = MutableSharedFlow<LocalScanOutcome>(extraBufferCapacity = 16)

    override val outcomes: Flow<LocalScanOutcome> = outcomeFlow

    override fun requestScan(trigger: LocalScanTrigger) {
        requests += trigger
    }

    fun emit(outcome: LocalScanOutcome) {
        outcomeFlow.tryEmit(outcome)
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
private class LocalFilesHarness(
    private val testScope: TestScope,
    val viewModel: LocalFilesViewModel,
    val controller: FakeLocalScanController,
    val effects: MutableList<LocalFilesEffect>,
) {
    suspend fun settle() {
        repeat(SETTLE_PASSES) {
            Snapshot.sendApplyNotifications()
            testScope.advanceUntilIdle()
            yield()
        }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
private fun TestScope.createLocalFilesHarness(
    initialSettings: TimbreSettings = TimbreSettings(),
    localTimeProvider: LocalTimeProvider = FakeLocalTimeProvider(),
): LocalFilesHarness {
    val dispatcher = StandardTestDispatcher(testScheduler)
    val dispatchers =
        object : AppDispatchers {
            override val main: CoroutineDispatcher = dispatcher
            override val io: CoroutineDispatcher = dispatcher
            override val default: CoroutineDispatcher = dispatcher
        }
    val controller = FakeLocalScanController()
    val viewModel =
        LocalFilesViewModel(
            scanController = controller,
            settingsRepository =
                TimbreSettingsRepository(InMemorySettingsDataStore(initialSettings)),
            dispatchers = dispatchers,
            localTimeProvider = localTimeProvider,
            scope = backgroundScope,
        )
    val effects = mutableListOf<LocalFilesEffect>()
    backgroundScope.launch(dispatcher) { viewModel.effects.collect { effects += it } }
    return LocalFilesHarness(this, viewModel, controller, effects)
}
