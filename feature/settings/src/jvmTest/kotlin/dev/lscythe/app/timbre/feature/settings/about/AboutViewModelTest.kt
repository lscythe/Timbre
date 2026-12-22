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

package dev.lscythe.app.timbre.feature.settings.about

import androidx.compose.runtime.snapshots.Snapshot
import arrow.core.Either
import arrow.core.right
import dev.lscythe.app.timbre.core.common.AppDispatchers
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.common.BuildCapabilities
import dev.lscythe.app.timbre.core.common.DistributionChannel
import dev.lscythe.app.timbre.domain.server.AppRelease
import dev.lscythe.app.timbre.domain.server.AppReleaseRepository
import dev.lscythe.app.timbre.domain.server.UpdateCheckResult
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield

private const val SAMPLE_ABOUT_LIBRARIES_JSON =
    """
    {
      "libraries": [
        {
          "uniqueId": "io.coil-kt.coil3:coil-compose",
          "artifactVersion": "3.7.0",
          "name": "Coil",
          "description": "Image loading",
          "website": "https://coil-kt.github.io/coil/",
          "developers": [],
          "licenses": ["Apache-2.0"],
          "funding": []
        }
      ],
      "licenses": {
        "Apache-2.0": {
          "name": "Apache License 2.0",
          "url": "https://www.apache.org/licenses/LICENSE-2.0",
          "content": "Apache License text",
          "internalHash": "Apache-2.0",
          "spdxId": "Apache-2.0",
          "hash": "Apache-2.0"
        }
      }
    }
    """

@OptIn(ExperimentalCoroutinesApi::class)
class AboutViewModelTest :
    BehaviorSpec({
        Given("a FOSS build with bundled library metadata") {
            When("initialized and filtering categories") {
                Then("loads code, font, and icon entries and shows update check") {
                    runTest {
                        val harness = createAboutHarness(DistributionChannel.FOSS)
                        harness.settle { state -> state.allLibraries.size == 5 }

                        val initial = harness.viewModel.uiState.value
                        initial.isUpdateCheckVisible shouldBe true
                        initial.allLibraries shouldHaveSize 5

                        harness.viewModel.onSelectLibraryCategory(LibraryCategory.CODE)
                        harness.settle { state -> state.selectedCategory == LibraryCategory.CODE }
                        harness.viewModel.uiState.value.visibleLibraries shouldHaveSize 1
                        harness.viewModel.uiState.value.visibleLibraries.first().name shouldBe
                            "Coil"

                        harness.viewModel.onSelectLibraryCategory(LibraryCategory.FONTS)
                        harness.settle { state -> state.selectedCategory == LibraryCategory.FONTS }
                        harness.viewModel.uiState.value.visibleLibraries shouldHaveSize 3

                        harness.viewModel.onSelectLibraryCategory(LibraryCategory.ICONS)
                        harness.settle { state -> state.selectedCategory == LibraryCategory.ICONS }
                        harness.viewModel.uiState.value.visibleLibraries shouldHaveSize 1
                    }
                }
            }

            When("checking for updates and loading changelog") {
                Then("exposes update available and releases") {
                    runTest {
                        val release =
                            AppRelease(
                                tagName = "v1.2.0",
                                name = "Timbre 1.2.0",
                                body = "Release notes",
                                htmlUrl = "https://github.com/lscythe/Timbre/releases/tag/v1.2.0",
                                publishedAtIso = "2026-12-22T00:00:00Z",
                                isPrerelease = false,
                            )
                        val harness =
                            createAboutHarness(
                                distribution = DistributionChannel.FOSS,
                                updateResult = UpdateCheckResult.UpdateAvailable(release),
                                releases = listOf(release),
                            )

                        harness.viewModel.onCheckForUpdates()
                        harness.settle { state ->
                            state.updateState is UpdateCheckUiState.UpdateAvailable
                        }
                        harness.viewModel.uiState.value.updateState
                            .shouldBeInstanceOf<UpdateCheckUiState.UpdateAvailable>()
                            .release
                            .tagName shouldBe "v1.2.0"

                        harness.viewModel.onLoadChangelog()
                        harness.settle { state -> state.releases.isNotEmpty() }
                        harness.viewModel.uiState.value.releases shouldHaveSize 1
                    }
                }
            }

            When("tapping translate or support actions") {
                Then("emits snackbar effects") {
                    runTest {
                        val harness = createAboutHarness(DistributionChannel.FOSS)

                        harness.viewModel.onHelpTranslate()
                        harness.viewModel.effects
                            .first()
                            .shouldBeInstanceOf<AboutEffect.ShowMessage>()

                        harness.viewModel.onSupportProject()
                        harness.viewModel.effects
                            .first()
                            .shouldBeInstanceOf<AboutEffect.ShowMessage>()
                    }
                }
            }
        }

        Given("a Playstore build") {
            When("initialized") {
                Then("hides update check and marks crash diagnostics enabled") {
                    runTest {
                        val harness =
                            createAboutHarness(
                                distribution = DistributionChannel.PLAYSTORE,
                                isCrashReportingSupported = true,
                            )
                        harness.settle { state -> !state.isUpdateCheckVisible }

                        harness.viewModel.uiState.value.isUpdateCheckVisible shouldBe false
                        harness.viewModel.uiState.value.isCrashReportingEnabled shouldBe true
                    }
                }
            }
        }

        Given("an iOS App Store build") {
            When("initialized") {
                Then("hides update check") {
                    runTest {
                        val harness = createAboutHarness(DistributionChannel.IOS_APPSTORE)
                        harness.settle { state -> !state.isUpdateCheckVisible }

                        harness.viewModel.uiState.value.isUpdateCheckVisible shouldBe false
                    }
                }
            }
        }
    })

@OptIn(ExperimentalCoroutinesApi::class)
private fun TestScope.createAboutHarness(
    distribution: DistributionChannel,
    isCrashReportingSupported: Boolean = false,
    updateResult: UpdateCheckResult = UpdateCheckResult.UpToDate,
    releases: List<AppRelease> = emptyList(),
): AboutHarness {
    val dispatcher = StandardTestDispatcher(testScheduler)
    val dispatchers = AboutTestDispatchers(dispatcher)
    val capabilities =
        BuildCapabilities(
            distribution = distribution,
            isFoss = distribution == DistributionChannel.FOSS,
            isExternalExtensionsSupported = distribution == DistributionChannel.FOSS,
            isGoogleCastSupported = distribution == DistributionChannel.PLAYSTORE,
            isDlnaCastSupported = true,
            isCrashReportingSupported = isCrashReportingSupported,
            appVersion = "1.0.0",
            appBuild = "10",
        )
    val viewModel =
        AboutViewModel(
            buildCapabilities = capabilities,
            appReleaseRepository = FakeAppReleaseRepository(updateResult, releases),
            dispatchers = dispatchers,
            librariesJsonLoader = { SAMPLE_ABOUT_LIBRARIES_JSON },
            licenseTextLoader = { "GPLv3 text" },
            scope = backgroundScope,
        )
    return AboutHarness(this, viewModel)
}

@OptIn(ExperimentalCoroutinesApi::class)
private class AboutHarness(
    private val testScope: TestScope,
    val viewModel: AboutViewModel,
) {
    suspend fun settle(predicate: (AboutUiState) -> Boolean) {
        repeat(40) {
            testScope.advanceUntilIdle()
            Snapshot.sendApplyNotifications()
            yield()
            if (predicate(viewModel.uiState.value)) return
        }
    }
}

private class AboutTestDispatchers(dispatcher: CoroutineDispatcher) : AppDispatchers {
    override val main: CoroutineDispatcher = dispatcher
    override val io: CoroutineDispatcher = dispatcher
    override val default: CoroutineDispatcher = dispatcher
}

private class FakeAppReleaseRepository(
    private val updateResult: UpdateCheckResult,
    private val releases: List<AppRelease>,
) : AppReleaseRepository {
    override suspend fun fetchReleases(limit: Int): Either<AppError, List<AppRelease>> =
        releases.right()

    override suspend fun checkForUpdate(
        currentVersion: String,
    ): Either<AppError, UpdateCheckResult> = updateResult.right()
}
