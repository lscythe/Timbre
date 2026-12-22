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

package dev.lscythe.app.timbre.feature.settings.hub

import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.domain.library.PossibleDuplicate
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest

class SettingsDuplicatesViewModelTest :
    BehaviorSpec({
        Given("no possible duplicates") {
            When("observing SettingsViewModel") {
                Then("the possible duplicate count stays at zero") {
                    runTest {
                        val harness = createSettingsHarness()
                        harness.settleUiState { true }

                        harness.viewModel.uiState.value.possibleDuplicateCount shouldBe 0
                    }
                }
            }
        }

        Given("two possible duplicate pairs") {
            When("observing SettingsViewModel") {
                Then("it exposes the pair count and follows dismissals") {
                    runTest {
                        val harness =
                            createSettingsHarness(
                                possibleDuplicates = listOf(pairOf("a", "b"), pairOf("c", "d")),
                            )
                        harness.settleUiState { state -> state.possibleDuplicateCount == 2 }

                        harness.trackMergeRepository.dismissPossibleDuplicate(
                            TrackId("a"),
                            TrackId("b"),
                        )
                        harness.settleUiState { state -> state.possibleDuplicateCount == 1 }

                        harness.viewModel.uiState.value.possibleDuplicateCount shouldBe 1
                    }
                }
            }
        }
    })

private fun pairOf(first: String, second: String): PossibleDuplicate =
    PossibleDuplicate(first = trackNamed(first), second = trackNamed(second), confidence = 0.9)

private fun trackNamed(id: String): Track =
    Track(
        id = TrackId(id),
        title = "Track $id",
        artistDisplayName = "Artist",
        durationMs = 1_000L,
    )
