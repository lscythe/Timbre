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

import arrow.core.left
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.preferences.TimbreSettings
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest

class LocalFilesFolderReleaseViewModelTest :
    BehaviorSpec({
        Given("folder access that must be released") {
            val savedFolders = TimbreSettings(localMusicFolders = listOf("/music/a", "/music/b"))

            When("all music mode is selected and saving succeeds") {
                Then("every saved folder is released") {
                    runTest {
                        val harness = createLocalFilesHarness(initialSettings = savedFolders)
                        harness.settle()

                        harness.viewModel.onSelectAccessMode(LocalAccessMode.ALL_MUSIC)
                        harness.settle()

                        harness.effects shouldContainExactly
                            listOf(LocalFilesEffect.ReleaseFolders(listOf("/music/a", "/music/b")))
                    }
                }
            }

            When("all music mode is selected and saving fails") {
                Then("no folder is released and picked folders stay selected") {
                    runTest {
                        val harness =
                            createLocalFilesHarness(
                                initialSettings = savedFolders,
                                isSettingsWriteFailing = true,
                            )
                        harness.settle()

                        harness.viewModel.onSelectAccessMode(LocalAccessMode.ALL_MUSIC)
                        harness.settle()

                        harness.effects.none { it is LocalFilesEffect.ReleaseFolders } shouldBe true
                        harness.viewModel.uiState.value.accessMode shouldBe
                            LocalAccessMode.PICKED_FOLDERS
                    }
                }
            }

            When("a folder is removed and saving succeeds") {
                Then("only that folder is released") {
                    runTest {
                        val harness = createLocalFilesHarness(initialSettings = savedFolders)
                        harness.settle()

                        harness.viewModel.onRemoveFolder("/music/a")
                        harness.settle()

                        harness.effects shouldContainExactly
                            listOf(LocalFilesEffect.ReleaseFolders(listOf("/music/a")))
                    }
                }
            }

            When("a folder is removed and saving fails") {
                Then("the folder is not released") {
                    runTest {
                        val harness =
                            createLocalFilesHarness(
                                initialSettings = savedFolders,
                                isSettingsWriteFailing = true,
                            )
                        harness.settle()

                        harness.viewModel.onRemoveFolder("/music/a")
                        harness.settle()

                        harness.effects.none { it is LocalFilesEffect.ReleaseFolders } shouldBe true
                    }
                }
            }

            When("local files are removed successfully") {
                Then("saved folders are released before navigating back") {
                    runTest {
                        val harness = createLocalFilesHarness(initialSettings = savedFolders)
                        harness.settle()

                        harness.viewModel.onRemoveLocalFiles()
                        harness.settle()

                        harness.effects.filterNot { it is LocalFilesEffect.ShowMessage } shouldBe
                            listOf(
                                LocalFilesEffect.ReleaseFolders(listOf("/music/a", "/music/b")),
                                LocalFilesEffect.NavigateBack,
                            )
                    }
                }
            }

            When("removing local files fails") {
                Then("saved folders are not released") {
                    runTest {
                        val harness = createLocalFilesHarness(initialSettings = savedFolders)
                        harness.controller.removeResult =
                            AppError.Storage.DatabaseFailure("locked").left()
                        harness.settle()

                        harness.viewModel.onRemoveLocalFiles()
                        harness.settle()

                        harness.effects.none { it is LocalFilesEffect.ReleaseFolders } shouldBe true
                    }
                }
            }
        }
    })
