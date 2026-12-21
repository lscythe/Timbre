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

package dev.lscythe.app.timbre.feature.library

import dev.lscythe.app.timbre.domain.library.LocalScanState
import dev.lscythe.app.timbre.domain.library.LocalScanTrigger
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryRefreshViewModelTest :
    BehaviorSpec({
        Given("a library screen backed by local scan state") {
            When("pulling to refresh") {
                Then("mirrors scan state and requests a refresh scan") {
                    runTest {
                        val harness = createHarness()
                        val viewModel =
                            harness.newViewModel(FakeLibraryCollectionRepository(savedCollection()))

                        harness.settle(viewModel) { state -> state.items.isNotEmpty() }
                        viewModel.uiState.value.isRefreshing shouldBe false

                        harness.localScanController.mutableState.value =
                            LocalScanState(isScanning = true)
                        harness.settle(viewModel) { state -> state.isRefreshing }
                        viewModel.uiState.value.isRefreshing shouldBe true

                        viewModel.onRefresh()
                        harness.localScanController.requestedTriggers shouldContainExactly
                            listOf(LocalScanTrigger.REFRESH)
                    }
                }
            }
        }
    })
