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

package dev.lscythe.app.timbre.feature.settings.localfiles

import androidx.compose.runtime.snapshots.Snapshot
import dev.lscythe.app.timbre.core.common.AppDispatchers
import dev.lscythe.app.timbre.core.preferences.LocalAudioFileType
import dev.lscythe.app.timbre.core.preferences.LocalCoverArtPreference
import dev.lscythe.app.timbre.core.preferences.LocalLibrarySettings
import dev.lscythe.app.timbre.core.preferences.LocalRescanSchedule
import dev.lscythe.app.timbre.core.preferences.TimbreSettings
import dev.lscythe.app.timbre.core.preferences.TimbreSettingsRepository
import dev.lscythe.app.timbre.feature.settings.hub.InMemorySettingsDataStore
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldNotContain
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield

private const val SETTINGS_SETTLE_PASSES = 20
private const val PICKED_PODCASTS_TREE =
    "content://com.android.externalstorage.documents/tree/primary%3APodcasts"

@OptIn(ExperimentalCoroutinesApi::class)
class LocalLibrarySettingsViewModelTest :
    BehaviorSpec({
        Given("local library settings") {
            When("a skipped folder is added and removed") {
                Then("the list updates without duplicates") {
                    runTest {
                        val harness = createLocalLibrarySettingsHarness()
                        harness.settle()

                        harness.viewModel.onAddSkippedFolder("  Podcasts  ")
                        harness.settle()
                        harness.viewModel.onAddSkippedFolder("podcasts")
                        harness.settle()

                        harness.viewModel.uiState.value.skippedFolders shouldContain "Podcasts"
                        harness.viewModel.uiState.value.skippedFolders.count {
                            it.equals("podcasts", ignoreCase = true)
                        } shouldBe 1

                        harness.viewModel.onRemoveSkippedFolder("Podcasts")
                        harness.settle()

                        harness.viewModel.uiState.value.skippedFolders shouldNotContain "Podcasts"
                    }
                }
            }

            When("a folder is picked to skip that is not a music folder") {
                Then("it is skipped by label and its access is released") {
                    runTest {
                        val harness = createLocalLibrarySettingsHarness()
                        harness.settle()

                        harness.viewModel.onSkippedFolderPicked(PICKED_PODCASTS_TREE)
                        harness.settle()

                        harness.viewModel.uiState.value.skippedFolders shouldContain "Podcasts"
                        harness.effects shouldContainExactly
                            listOf(LocalLibrarySettingsEffect.ReleaseFolder(PICKED_PODCASTS_TREE))
                    }
                }
            }

            When("a folder is picked to skip that is a music folder") {
                Then("it is skipped by label and its access is kept") {
                    runTest {
                        val harness =
                            createLocalLibrarySettingsHarness(
                                initialSettings =
                                    TimbreSettings(
                                        localMusicFolders = listOf(PICKED_PODCASTS_TREE),
                                    ),
                            )
                        harness.settle()

                        harness.viewModel.onSkippedFolderPicked(PICKED_PODCASTS_TREE)
                        harness.settle()

                        harness.viewModel.uiState.value.skippedFolders shouldContain "Podcasts"
                        harness.effects.shouldBeEmpty()
                    }
                }
            }

            When("file types are toggled") {
                Then("at least one file type remains enabled") {
                    runTest {
                        val harness =
                            createLocalLibrarySettingsHarness(
                                initialSettings =
                                    TimbreSettings(
                                        localLibrary =
                                            LocalLibrarySettings(
                                                enabledFileTypes = setOf(LocalAudioFileType.FLAC),
                                            ),
                                    ),
                            )
                        harness.settle()

                        harness.viewModel.onToggleFileType(LocalAudioFileType.FLAC)
                        harness.settle()

                        harness.viewModel.uiState.value.enabledFileTypes shouldBe
                            setOf(LocalAudioFileType.FLAC)

                        harness.viewModel.onToggleFileType(LocalAudioFileType.MP3)
                        harness.settle()

                        harness.viewModel.uiState.value.enabledFileTypes shouldBe
                            setOf(LocalAudioFileType.FLAC, LocalAudioFileType.MP3)
                    }
                }
            }

            When("schedule, cover art, and m3u import are changed") {
                Then("the ui state mirrors the saved preferences") {
                    runTest {
                        val harness = createLocalLibrarySettingsHarness()
                        harness.settle()

                        harness.viewModel.onSelectRescanSchedule(LocalRescanSchedule.MANUAL_ONLY)
                        harness.viewModel.onSelectCoverArtPreference(LocalCoverArtPreference.NONE)
                        harness.viewModel.onToggleImportM3uPlaylists(false)
                        harness.settle()

                        val state = harness.viewModel.uiState.value
                        state.rescanSchedule shouldBe LocalRescanSchedule.MANUAL_ONLY
                        state.coverArtPreference shouldBe LocalCoverArtPreference.NONE
                        state.isImportM3uPlaylistsEnabled shouldBe false
                    }
                }
            }
        }
    })

@OptIn(ExperimentalCoroutinesApi::class)
private class LocalLibrarySettingsHarness(
    private val testScope: TestScope,
    val viewModel: LocalLibrarySettingsViewModel,
    val effects: MutableList<LocalLibrarySettingsEffect>,
) {
    suspend fun settle() {
        repeat(SETTINGS_SETTLE_PASSES) {
            Snapshot.sendApplyNotifications()
            testScope.advanceUntilIdle()
            yield()
        }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
private fun TestScope.createLocalLibrarySettingsHarness(
    initialSettings: TimbreSettings = TimbreSettings(),
): LocalLibrarySettingsHarness {
    val dispatcher = StandardTestDispatcher(testScheduler)
    val dispatchers =
        object : AppDispatchers {
            override val main: CoroutineDispatcher = dispatcher
            override val io: CoroutineDispatcher = dispatcher
            override val default: CoroutineDispatcher = dispatcher
        }
    val viewModel =
        LocalLibrarySettingsViewModel(
            settingsRepository =
                TimbreSettingsRepository(InMemorySettingsDataStore(initialSettings)),
            dispatchers = dispatchers,
            scope = backgroundScope,
        )
    val effects = mutableListOf<LocalLibrarySettingsEffect>()
    backgroundScope.launch(dispatcher) { viewModel.effects.collect { effects += it } }
    return LocalLibrarySettingsHarness(this, viewModel, effects)
}
