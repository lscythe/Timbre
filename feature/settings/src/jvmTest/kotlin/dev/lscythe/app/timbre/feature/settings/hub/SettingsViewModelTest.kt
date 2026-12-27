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

import arrow.core.left
import arrow.core.right
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.common.DistributionChannel
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.settings_connection_connected
import dev.lscythe.app.timbre.core.i18n.settings_connection_protocol_with_api
import dev.lscythe.app.timbre.core.i18n.settings_message_server_removed
import dev.lscythe.app.timbre.core.i18n.settings_message_server_saved
import dev.lscythe.app.timbre.core.i18n.settings_message_synced_tracks_from_server
import dev.lscythe.app.timbre.core.model.ArtworkDisplayStyle
import dev.lscythe.app.timbre.core.model.AudioQuality
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.preferences.AppLanguage
import dev.lscythe.app.timbre.core.preferences.LocalScanRecord
import dev.lscythe.app.timbre.core.preferences.ThemeMode
import dev.lscythe.app.timbre.core.preferences.TimbreSettings
import dev.lscythe.app.timbre.domain.library.SyncSummary
import dev.lscythe.app.timbre.domain.radio.RadioCity
import dev.lscythe.app.timbre.domain.server.ServerAccountDraft
import dev.lscythe.app.timbre.domain.server.ServerConnectionInfo
import dev.lscythe.app.timbre.feature.settings.common.FakeLocalTimeProvider
import dev.lscythe.app.timbre.feature.settings.localfiles.LastLocalScanUi
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest

class SettingsViewModelTest :
    BehaviorSpec({
        Given("a stored local scan and a device day that differs from UTC") {
            When("observing SettingsViewModel") {
                Then("shows the local scan date") {
                    runTest {
                        val harness =
                            createSettingsHarness(
                                initialSettings =
                                    TimbreSettings(
                                        lastLocalScan =
                                            LocalScanRecord(
                                                completedAtEpochMs = 1_700_000_000_000L,
                                                trackCount = 7,
                                            ),
                                    ),
                                localTimeProvider = FakeLocalTimeProvider(20_231_115L),
                            )

                        harness.settleUiState { state -> state.lastLocalScan != null }

                        harness.viewModel.uiState.value.lastLocalScan shouldBe
                            LastLocalScanUi(trackCount = 7, date = "2023-11-15")
                    }
                }
            }
        }

        Given("a radio home outside the curated cities") {
            When("observing SettingsViewModel") {
                Then("shows that place") {
                    runTest {
                        val home =
                            RadioCity(
                                id = "3021372",
                                name = "Déols",
                                country = "France",
                                countryCode = "FR",
                                latitude = 46.83,
                                longitude = 1.70,
                                timeZoneId = "Europe/Paris",
                            )
                        val harness = createSettingsHarness(radioHomeCity = home)

                        harness.settleUiState { state -> state.radioHomeCity != null }

                        harness.viewModel.uiState.value.radioHomeCity shouldBe home
                    }
                }

                Then("offers every place the radio map knows") {
                    runTest {
                        val places =
                            listOf("Medan", "Bandung").map { name ->
                                RadioCity(
                                    id = name,
                                    name = name,
                                    country = "Indonesia",
                                    countryCode = "ID",
                                    latitude = 0.0,
                                    longitude = 0.0,
                                    timeZoneId = "Asia/Jakarta",
                                )
                            }
                        val harness = createSettingsHarness(radioCities = places)

                        harness.settleUiState { state -> state.radioCities.isNotEmpty() }

                        harness.viewModel.uiState.value.radioCities.map(RadioCity::name) shouldBe
                            listOf("Bandung", "Medan")
                    }
                }
            }
        }

        Given("existing servers and preferences") {
            When("observing SettingsViewModel") {
                Then("exposes servers, settings, badge preview, and distribution metadata") {
                    runTest {
                        val harness =
                            createSettingsHarness(
                                initialSettings =
                                    TimbreSettings(
                                        artworkDisplayStyle = ArtworkDisplayStyle.DOTS,
                                        isRemoteAutoSyncEnabled = false,
                                    ),
                            )
                        val existing = harness.seedServer(displayName = "Home Navidrome")
                        harness.settleUiState { state ->
                            state.servers.size == 1 &&
                                state.artworkDisplayStyle == ArtworkDisplayStyle.DOTS
                        }

                        val state = harness.viewModel.uiState.value
                        state.servers.single().id shouldBe existing.id
                        state.servers.single().displayName shouldBe "Home Navidrome"
                        state.isRemoteAutoSyncEnabled.shouldBeFalse()
                        state.streamingQuality shouldBe AudioQuality.LOSSLESS
                        state.effectiveQuality shouldBe AudioQuality.LOSSLESS
                        state.appLanguage shouldBe AppLanguage.SYSTEM
                        state.artworkDisplayStyle shouldBe ArtworkDisplayStyle.DOTS
                        state.formattedStreamBadge shouldContain "FLAC"
                        state.distributionLabel shouldBe DistributionChannel.FOSS.name
                        state.isExternalExtensionsSupported.shouldBeTrue()
                    }
                }
            }

            When("opening add/edit editor and testing connection") {
                Then("displays server info on success and error message on failure") {
                    runTest { verifyConnectionTestSuccessAndFailure(this) }
                }

                Then("pre-fills edit fields and keeps editor open on save failure") {
                    runTest { verifyEditPrefillAndSaveFailure(this) }
                }

                Then("keeps stored password on blank edit and skips sync for disabled server") {
                    runTest { verifyBlankPasswordEditPreservesSecretAndSkipsDisabledSync(this) }
                }

                Then("increments sessionId and cancels in-flight connection test on dismiss") {
                    runTest { verifySessionIdIncrementsAndCancelsInFlightConnectionTest(this) }
                }

                Then("cancels in-flight connection test and resets Testing state when save fails") {
                    runTest { verifySaveFailureResetsCancelledConnectionTest(this) }
                }
            }

            When("saving a new server") {
                Then("persists server, closes editor, emits snackbar, and schedules one sync") {
                    runTest { verifySaveNewServerSchedulesOneSync(this) }
                }
            }

            When("triggering Sync Now on servers") {
                Then("tracks syncing state and emits summary or error snackbar") {
                    runTest { verifySyncNowSuccessAndFailure(this) }
                }

                Then("deduplicates same-account sync and tracks distinct accounts concurrently") {
                    runTest { verifyConcurrentAndDeduplicatedSyncTracking(this) }
                }

                Then("finishes the sync after the screen is closed") {
                    runTest { verifySyncOutlivesClosedScreen(this) }
                }

                Then("shows the running sync again when the screen is reopened") {
                    runTest { verifyReopenedScreenShowsRunningSync(this) }
                }

                Then("tests a saved server with its stored sign-in") {
                    runTest { verifySavedServerConnectionTest(this) }
                }
            }

            When("toggling enabled state, removing a server, and updating preferences") {
                Then("delegates enable/remove use cases and persists settings with sync schedule") {
                    runTest { verifyToggleRemoveAndPreferences(this) }
                }

                Then("finishes removing a server after the screen is closed") {
                    runTest { verifyRemovalOutlivesClosedScreen(this) }
                }

                Then("finishes disabling a server after the screen is closed") {
                    runTest { verifyDisableOutlivesClosedScreen(this) }
                }

                Then("turns auto sync on without scheduling it while every server is off") {
                    runTest { verifyAutoSyncNeedsAnEnabledServer(this) }
                }

                Then(
                    "clears syncing state without error snackbar when sync is cancelled by removal",
                ) {
                    runTest { verifyInFlightSyncCancelledByRemovalClearsStateWithoutError(this) }
                }
            }

            When("selecting an app language") {
                Then("persists AppLanguage.ENGLISH and resets back to AppLanguage.SYSTEM") {
                    runTest { verifyAppLanguageSelection(this) }
                }
            }
        }
    })

private suspend fun verifyConnectionTestSuccessAndFailure(testScope: TestScope) {
    var isSuccessExpected = true
    val harness =
        testScope.createSettingsHarness(
            onTestConnection = { draft ->
                if (isSuccessExpected) {
                    ServerConnectionInfo("Navidrome", "0.55.0", "1.16.1", true).right()
                } else {
                    AppError.Source.ProviderFailure(
                            sourceId = "test",
                            message = "Invalid credentials for ${draft.username}",
                        )
                        .left()
                }
            },
        )
    harness.viewModel.onOpenAddServer()
    harness.settleUiState { state -> state.editorState != null }
    harness.viewModel.uiState.value.editorState?.isEditMode shouldBe false

    val input =
        ServerEditorFormInput(
            "Home Navidrome",
            "https://music.example.com",
            "alice",
            "secret",
            false,
        )
    harness.viewModel.onTestConnection(input)
    harness.settleUiState { state ->
        state.editorState?.connectionTest is ConnectionTestState.Success
    }
    val success =
        harness.viewModel.uiState.value.editorState
            ?.connectionTest
            .shouldBeInstanceOf<ConnectionTestState.Success>()
    success.summary shouldBe expectedNavidromeConnectionSummary(version = "0.55.0")

    isSuccessExpected = false
    harness.viewModel.onTestConnection(input)
    harness.settleUiState { state ->
        state.editorState?.connectionTest is ConnectionTestState.Failure
    }
    harness.viewModel.uiState.value.editorState
        ?.connectionTest
        .shouldBeInstanceOf<ConnectionTestState.Failure>()
        .message shouldBe "Invalid credentials for alice"

    harness.viewModel.onDismissEditor()
    harness.settleUiState { state -> state.editorState == null }
    harness.viewModel.uiState.value.editorState.shouldBeNull()
}

private suspend fun verifyEditPrefillAndSaveFailure(testScope: TestScope) {
    val harness = testScope.createSettingsHarness()
    val account = harness.seedServer(isLegacyAuthEnabled = true)
    harness.settleUiState { state -> state.servers.size == 1 }

    harness.viewModel.onOpenEditServer(account.id)
    harness.settleUiState { state -> state.editorState?.editingAccountId == account.id }
    val editor = harness.viewModel.uiState.value.editorState.shouldNotBeNull()
    editor.isEditMode.shouldBeTrue()
    editor.initialDisplayName shouldBe "Navidrome"
    editor.initialBaseUrl shouldBe "https://music.example.com"
    editor.initialUsername shouldBe "alice"
    editor.isInitialLegacyAuthEnabled.shouldBeTrue()

    harness.accountRepository.nextSaveError =
        AppError.Source.ProviderFailure(account.sourceId.value, "Invalid server URL")
    harness.viewModel.onSaveServer(
        ServerEditorFormInput("Navidrome", "not-a-url", "alice", "", true),
    )
    harness.settleUiState { state -> state.editorState?.saveError == "Invalid server URL" }
    harness.viewModel.uiState.value.editorState?.isSaving shouldBe false
}

private suspend fun verifyBlankPasswordEditPreservesSecretAndSkipsDisabledSync(
    testScope: TestScope,
) {
    var syncCalls = 0
    val harness =
        testScope.createSettingsHarness(
            onSyncSource = {
                syncCalls++
                SyncSummary(0, 0, 0).right()
            },
        )
    val existing =
        harness.seedServer(
            displayName = "Original Name",
            baseUrl = "https://old.example.com",
            password = "original-secret",
            isEnabled = false,
        )
    harness.settleUiState { state -> state.servers.size == 1 }

    harness.viewModel.onOpenEditServer(existing.id)
    harness.settleUiState { state -> state.editorState?.editingAccountId == existing.id }
    harness.viewModel.onSaveServer(
        ServerEditorFormInput(
            "Renamed Server",
            "https://renamed.example.com",
            "alice-updated",
            "",
            true,
        ),
    )
    harness.settleUiState { state ->
        state.editorState == null && state.servers.single().displayName == "Renamed Server"
    }

    harness.accountRepository.savedDrafts.last().password.shouldBeNull()
    harness.accountRepository.readPassword(existing.credentialId).getOrNull() shouldBe
        "original-secret"
    val updated = harness.viewModel.uiState.value.servers.single()
    updated.baseUrl shouldBe "https://renamed.example.com"
    updated.username shouldBe "alice-updated"
    updated.isLegacyAuthEnabled.shouldBeTrue()
    syncCalls shouldBe 0
    harness.viewModel.uiState.value.syncingAccountIds.shouldBeEmpty()
}

@OptIn(ExperimentalCoroutinesApi::class)
private suspend fun verifySessionIdIncrementsAndCancelsInFlightConnectionTest(
    testScope: TestScope,
) {
    val testGate = CompletableDeferred<Unit>()
    var isCancelled = false
    val harness =
        testScope.createSettingsHarness(
            onTestConnection = {
                var isFinished = false
                try {
                    testGate.await()
                    isFinished = true
                    ServerConnectionInfo("Navidrome", "0.55.0", "1.16.1", true).right()
                } finally {
                    isCancelled = !isFinished
                }
            },
        )
    val existing = harness.seedServer()
    harness.settleUiState { state -> state.servers.size == 1 }

    harness.viewModel.onOpenAddServer()
    harness.settleUiState { state -> state.editorState != null }
    val firstSession = harness.viewModel.uiState.value.editorState.shouldNotBeNull().sessionId

    harness.viewModel.onTestConnection(
        ServerEditorFormInput("Tmp", "https://tmp.example.com", "b", "p", false),
    )
    harness.settleUiState { state ->
        state.editorState?.connectionTest is ConnectionTestState.Testing
    }
    harness.viewModel.onDismissEditor()
    harness.settleUiState { state -> state.editorState == null && isCancelled }
    isCancelled.shouldBeTrue()

    harness.viewModel.onOpenEditServer(existing.id)
    harness.settleUiState { state -> state.editorState?.editingAccountId == existing.id }
    val nextSession = harness.viewModel.uiState.value.editorState.shouldNotBeNull().sessionId
    nextSession shouldBe firstSession + 1L

    testGate.complete(Unit)
    testScope.advanceUntilIdle()
    harness.settleUiState { state -> state.editorState?.sessionId == nextSession }
    harness.viewModel.uiState.value.editorState?.connectionTest shouldBe ConnectionTestState.Idle
}

private suspend fun verifySaveFailureResetsCancelledConnectionTest(testScope: TestScope) {
    val testGate = CompletableDeferred<Unit>()
    var isCancelled = false
    val harness =
        testScope.createSettingsHarness(
            onTestConnection = {
                var isFinished = false
                try {
                    testGate.await()
                    isFinished = true
                    ServerConnectionInfo("Navidrome", "0.55.0", "1.16.1", true).right()
                } finally {
                    isCancelled = !isFinished
                }
            },
        )
    val input = ServerEditorFormInput("Home", "https://music.example.com", "alice", "secret", false)

    harness.viewModel.onOpenAddServer()
    harness.settleUiState { state -> state.editorState != null }
    harness.viewModel.onTestConnection(input)
    harness.settleUiState { state ->
        state.editorState?.connectionTest is ConnectionTestState.Testing
    }

    harness.accountRepository.nextSaveError =
        AppError.Source.ProviderFailure("test", "Save rejected")
    harness.viewModel.onSaveServer(input)
    harness.settleUiState { state ->
        state.editorState?.let { it.saveError == "Save rejected" && !it.isSaving } == true
    }

    isCancelled.shouldBeTrue()
    val editor = harness.viewModel.uiState.value.editorState.shouldNotBeNull()
    editor.isSaving.shouldBeFalse()
    editor.saveError shouldBe "Save rejected"
    editor.connectionTest shouldBe ConnectionTestState.Idle
    testGate.complete(Unit)
}

@OptIn(ExperimentalCoroutinesApi::class)
private suspend fun verifySaveNewServerSchedulesOneSync(testScope: TestScope) {
    var syncCount = 0
    val harness =
        testScope.createSettingsHarness(
            onSyncSource = {
                syncCount += 1
                SyncSummary(42, 42, 0).right()
            },
        )
    val effects = mutableListOf<SettingsEffect>()
    val collector =
        testScope.backgroundScope.launch {
            harness.viewModel.effects.collect { effect -> effects += effect }
        }
    testScope.advanceUntilIdle()

    harness.viewModel.onOpenAddServer()
    harness.settleUiState { state -> state.editorState != null }
    harness.viewModel.onSaveServer(
        ServerEditorFormInput("Studio Server", "https://studio.example.com", "bob", "pw", false),
    )
    harness.settleUiState { state -> state.editorState == null && state.servers.size == 1 }
    val savedId = harness.viewModel.uiState.value.servers.single().id

    harness.syncScheduler.immediateRequests.shouldContainExactly(savedId)
    syncCount shouldBe 0
    effects.single().shouldBeInstanceOf<SettingsEffect.ShowMessage>().message shouldBe
        UiText.Resource(I18nRes.string.settings_message_server_saved, "Studio Server")
    collector.cancel()
}

private suspend fun verifyReopenedScreenShowsRunningSync(testScope: TestScope) {
    val releaseSync = CompletableDeferred<Unit>()
    val harness =
        testScope.createSettingsHarness(
            onSyncSource = {
                releaseSync.await()
                SyncSummary(scannedCount = 7, addedCount = 7, removedCount = 0).right()
            },
        )
    val account = harness.seedServer()
    harness.settleUiState { state -> state.servers.size == 1 }
    harness.viewModel.onSyncServer(account.id)
    harness.settleUiState { state -> state.servers.single().isSyncing }
    harness.closeScreen()

    val reopened = harness.openNewScreen()
    harness.settleUntil { reopened.uiState.value.servers.singleOrNull()?.isSyncing == true }

    reopened.uiState.value.syncingAccountIds shouldContain account.id
    reopened.uiState.value.servers.single().isSyncing.shouldBeTrue()

    releaseSync.complete(Unit)
    harness.settleUntil { reopened.uiState.value.syncingAccountIds.isEmpty() }
    reopened.uiState.value.servers.single().trackCount shouldBe 7
}

private suspend fun verifyRemovalOutlivesClosedScreen(testScope: TestScope) {
    val removalStarted = CompletableDeferred<Unit>()
    val releaseRemoval = CompletableDeferred<Unit>()
    val harness =
        testScope.createSettingsHarness(
            onRemoveSource = {
                removalStarted.complete(Unit)
                releaseRemoval.await()
            },
        )
    val account = harness.seedServer(displayName = "Leaving Soon")
    harness.settleUiState { state -> state.servers.size == 1 }

    harness.viewModel.onRequestRemoveServer(account.id)
    harness.settleUiState { state -> state.pendingRemovalServer?.id == account.id }
    harness.viewModel.onConfirmRemoveServer()
    removalStarted.await()
    harness.closeScreen()
    releaseRemoval.complete(Unit)
    harness.settleUntil { harness.accountRepository.getAccount(account.id).getOrNull() == null }

    harness.accountRepository.getAccount(account.id).getOrNull().shouldBeNull()
    harness.libraryRepository.removedSources.shouldContainExactly(account.sourceId)
}

private suspend fun verifyDisableOutlivesClosedScreen(testScope: TestScope) {
    val harness = testScope.createSettingsHarness()
    val account = harness.seedServer()
    harness.settleUiState { state -> state.servers.size == 1 }

    harness.viewModel.onToggleServerEnabled(account.id, isEnabled = false)
    harness.closeScreen()
    harness.settleUntil {
        harness.accountRepository.getAccount(account.id).getOrNull()?.isEnabled == false
    }

    harness.accountRepository
        .getAccount(account.id)
        .getOrNull()
        .shouldNotBeNull()
        .isEnabled
        .shouldBeFalse()
}

private suspend fun verifySyncNowSuccessAndFailure(testScope: TestScope) {
    var isFailureExpected = false
    val syncGate = CompletableDeferred<Unit>()
    val harness =
        testScope.createSettingsHarness(
            onSyncSource = { sourceId ->
                if (!isFailureExpected) {
                    syncGate.await()
                    SyncSummary(15, 5, 1).right()
                } else {
                    AppError.Source.ProviderFailure(sourceId.value, "Server unreachable").left()
                }
            },
        )
    val account = harness.seedServer(displayName = "Gonic")
    val effects = mutableListOf<SettingsEffect>()
    val collector =
        testScope.backgroundScope.launch {
            harness.viewModel.effects.collect { effect -> effects += effect }
        }
    harness.settleUiState { state -> state.servers.size == 1 }

    harness.viewModel.onSyncServer(account.id)
    harness.settleUiState { state -> account.id in state.syncingAccountIds }
    syncGate.complete(Unit)
    harness.settleUiState { state -> account.id !in state.syncingAccountIds }
    harness.viewModel.uiState.value.servers.single().trackCount shouldBe 15
    effects.last().shouldBeInstanceOf<SettingsEffect.ShowMessage>().message shouldBe
        UiText.Plural(
            I18nRes.plurals.settings_message_synced_tracks_from_server,
            15,
            15,
            "Gonic",
        )

    isFailureExpected = true
    harness.viewModel.onSyncServer(account.id)
    harness.settleUiState { state ->
        account.id !in state.syncingAccountIds &&
            state.servers.single().lastSyncError == "Server unreachable"
    }
    effects.last().shouldBeInstanceOf<SettingsEffect.ShowMessage>().message shouldBe
        UiText.Dynamic("Server unreachable")
    collector.cancel()
}

private suspend fun verifyConcurrentAndDeduplicatedSyncTracking(testScope: TestScope) {
    val gates = LinkedHashMap<SourceId, CompletableDeferred<Unit>>()
    val counts = LinkedHashMap<SourceId, Int>()
    val harness =
        testScope.createSettingsHarness(
            onSyncSource = { sourceId ->
                counts[sourceId] = (counts[sourceId] ?: 0) + 1
                gates.getValue(sourceId).await()
                SyncSummary(5, 5, 0).right()
            },
        )
    val first = harness.seedServer(displayName = "Alpha")
    val second = harness.seedServer(displayName = "Beta")
    gates[first.sourceId] = CompletableDeferred()
    gates[second.sourceId] = CompletableDeferred()
    harness.settleUiState { state -> state.servers.size == 2 }

    harness.viewModel.onSyncServer(first.id)
    harness.viewModel.onSyncServer(first.id)
    harness.settleUiState { state -> first.id in state.syncingAccountIds }
    counts[first.sourceId] shouldBe 1
    harness.viewModel.uiState.value.syncingAccountIds shouldBe setOf(first.id)

    harness.viewModel.onSyncServer(second.id)
    harness.settleUiState { state -> state.syncingAccountIds == setOf(first.id, second.id) }
    gates.getValue(first.sourceId).complete(Unit)
    harness.settleUiState { state -> state.syncingAccountIds == setOf(second.id) }
    gates.getValue(second.sourceId).complete(Unit)
    harness.settleUiState { state -> state.syncingAccountIds.isEmpty() }
    counts[first.sourceId] shouldBe 1
    counts[second.sourceId] shouldBe 1
}

private suspend fun verifySyncOutlivesClosedScreen(testScope: TestScope) {
    val releaseSync = CompletableDeferred<Unit>()
    val harness =
        testScope.createSettingsHarness(
            onSyncSource = {
                releaseSync.await()
                SyncSummary(scannedCount = 7, addedCount = 7, removedCount = 0).right()
            },
        )
    val account = harness.seedServer()
    harness.settleUiState { state -> state.servers.size == 1 }

    harness.viewModel.onSyncServer(account.id)
    harness.settleUiState { state -> state.servers.single().isSyncing }
    harness.closeScreen()
    releaseSync.complete(Unit)

    val syncedTrackCount = suspend {
        harness.accountRepository.getAccount(account.id).getOrNull()?.trackCount
    }
    harness.settleUntil { syncedTrackCount() == 7 }
    syncedTrackCount() shouldBe 7
}

private suspend fun verifySavedServerConnectionTest(testScope: TestScope) {
    val testedDrafts = mutableListOf<ServerAccountDraft>()
    val harness =
        testScope.createSettingsHarness(
            onTestConnection = { draft ->
                testedDrafts += draft
                ServerConnectionInfo("Navidrome", "0.65.0", "1.16.1", true).right()
            },
        )
    val account = harness.seedServer(displayName = "Demo")
    harness.settleUiState { state -> state.servers.size == 1 }

    harness.viewModel.onTestSavedServer(account.id)
    harness.settleUiState { state ->
        state.savedServerTests[account.id] is ConnectionTestState.Success
    }

    harness.viewModel.uiState.value.savedServerTests[account.id]
        .shouldBeInstanceOf<ConnectionTestState.Success>()
        .summary shouldBe expectedNavidromeConnectionSummary(version = "0.65.0")
    testedDrafts.single().id shouldBe account.id
    testedDrafts.single().password shouldBe null
}

private suspend fun verifyAutoSyncNeedsAnEnabledServer(testScope: TestScope) {
    val harness = testScope.createSettingsHarness(TimbreSettings(isRemoteAutoSyncEnabled = false))
    harness.seedServer(isEnabled = false)
    harness.settleUiState { state -> state.servers.size == 1 }

    harness.viewModel.onPreferenceAction(SettingsPreferenceAction.SetRemoteAutoSync(true))
    harness.settleUiState { state -> state.isRemoteAutoSyncEnabled }
    harness.syncScheduler.periodicConfigs.shouldContainExactly(false)

    harness.seedServer(displayName = "Second")
    harness.settleUiState { state -> state.servers.size == 2 }
    harness.viewModel.onPreferenceAction(SettingsPreferenceAction.SetRemoteAutoSync(true))
    harness.settleUntil { harness.syncScheduler.periodicConfigs.size == 2 }
    harness.syncScheduler.periodicConfigs.shouldContainExactly(false, true)
}

private suspend fun verifyToggleRemoveAndPreferences(testScope: TestScope) {
    val harness = testScope.createSettingsHarness()
    val account = harness.seedServer(displayName = "Old Server")
    val effects = mutableListOf<SettingsEffect>()
    val collector =
        testScope.backgroundScope.launch {
            harness.viewModel.effects.collect { effect -> effects += effect }
        }
    harness.settleUiState { state -> state.servers.size == 1 }

    harness.viewModel.onToggleServerEnabled(account.id, isEnabled = false)
    harness.settleUiState { state -> !state.servers.single().isEnabled }
    harness.libraryRepository.removedSources.shouldBeEmpty()
    harness.syncScheduler.periodicConfigs.last() shouldBe false

    harness.viewModel.onRequestRemoveServer(account.id)
    harness.settleUiState { state -> state.pendingRemovalServer?.id == account.id }
    harness.viewModel.onConfirmRemoveServer()
    harness.settleUiState { state -> state.servers.isEmpty() && state.pendingRemovalServer == null }
    harness.libraryRepository.removedSources.shouldContainExactly(account.sourceId)
    harness.syncScheduler.cancelAllCount shouldBe 1
    effects.single().shouldBeInstanceOf<SettingsEffect.ShowMessage>().message shouldBe
        UiText.Resource(I18nRes.string.settings_message_server_removed, "Old Server")

    harness.viewModel.onPreferenceAction(SettingsPreferenceAction.SetRemoteAutoSync(false))
    harness.viewModel.onPreferenceAction(
        SettingsPreferenceAction.SetStreamingQuality(AudioQuality.HI_RES_LOSSLESS),
    )
    harness.viewModel.onPreferenceAction(SettingsPreferenceAction.SetDataSaver(true))
    harness.viewModel.onPreferenceAction(
        SettingsPreferenceAction.SetThemeMode(ThemeMode.DARK),
    )
    harness.viewModel.onPreferenceAction(
        SettingsPreferenceAction.SetArtworkDisplayStyle(ArtworkDisplayStyle.DOTS),
    )
    harness.settleUiState { state ->
        !state.isRemoteAutoSyncEnabled &&
            state.streamingQuality == AudioQuality.HI_RES_LOSSLESS &&
            state.isDataSaverEnabled &&
            state.themeMode == ThemeMode.DARK &&
            state.artworkDisplayStyle == ArtworkDisplayStyle.DOTS
    }
    val stored = harness.settingsRepository.settings.first()
    stored.isRemoteAutoSyncEnabled.shouldBeFalse()
    stored.audioQuality.streamingQuality shouldBe AudioQuality.HI_RES_LOSSLESS
    stored.audioQuality.isDataSaverEnabled.shouldBeTrue()
    stored.artworkDisplayStyle shouldBe ArtworkDisplayStyle.DOTS
    harness.viewModel.uiState.value.effectiveQuality shouldBe AudioQuality.HIGH
    harness.syncScheduler.periodicConfigs.last() shouldBe false
    collector.cancel()
}

@OptIn(ExperimentalCoroutinesApi::class)
private suspend fun verifyInFlightSyncCancelledByRemovalClearsStateWithoutError(
    testScope: TestScope,
) {
    val scanStarted = CompletableDeferred<Unit>()
    val releaseScan = CompletableDeferred<Unit>()
    val harness =
        testScope.createSettingsHarness(
            onSyncSource = {
                scanStarted.complete(Unit)
                releaseScan.await()
                SyncSummary(10, 10, 0).right()
            },
        )
    val account = harness.seedServer(displayName = "Cancelable Server")
    val effects = mutableListOf<SettingsEffect>()
    val collector =
        testScope.backgroundScope.launch {
            harness.viewModel.effects.collect { effect -> effects += effect }
        }
    harness.settleUiState { state -> state.servers.size == 1 }

    harness.viewModel.onSyncServer(account.id)
    scanStarted.await()
    harness.settleUiState { state -> account.id in state.syncingAccountIds }

    harness.viewModel.onRequestRemoveServer(account.id)
    harness.settleUiState { state -> state.pendingRemovalServer?.id == account.id }
    harness.viewModel.onConfirmRemoveServer()
    harness.settleUiState { state ->
        state.servers.isEmpty() && state.syncingAccountIds.isEmpty()
    }
    releaseScan.complete(Unit)
    testScope.advanceUntilIdle()

    harness.viewModel.uiState.value.syncingAccountIds.shouldBeEmpty()
    effects.shouldHaveSize(1)
    effects.single().shouldBeInstanceOf<SettingsEffect.ShowMessage>().message shouldBe
        UiText.Resource(I18nRes.string.settings_message_server_removed, "Cancelable Server")
    collector.cancel()
}

private suspend fun verifyAppLanguageSelection(testScope: TestScope) {
    val harness = testScope.createSettingsHarness()
    harness.settleUiState { state -> state.appLanguage == AppLanguage.SYSTEM }
    harness.viewModel.uiState.value.appLanguage shouldBe AppLanguage.SYSTEM
    harness.settingsRepository.settings.first().appLanguage shouldBe AppLanguage.SYSTEM

    harness.viewModel.onSelectAppLanguage(AppLanguage.ENGLISH)
    harness.settleUiState { state -> state.appLanguage == AppLanguage.ENGLISH }
    harness.viewModel.uiState.value.appLanguage shouldBe AppLanguage.ENGLISH
    harness.settingsRepository.settings.first().appLanguage shouldBe AppLanguage.ENGLISH

    harness.viewModel.onSelectAppLanguage(AppLanguage.SYSTEM)
    harness.settleUiState { state -> state.appLanguage == AppLanguage.SYSTEM }
    harness.viewModel.uiState.value.appLanguage shouldBe AppLanguage.SYSTEM
    harness.settingsRepository.settings.first().appLanguage shouldBe AppLanguage.SYSTEM
}

private fun expectedNavidromeConnectionSummary(version: String): UiText =
    UiText.Resource(
        I18nRes.string.settings_connection_connected,
        UiText.Joined(
            UiText.Dynamic("Navidrome $version"),
            UiText.Resource(
                I18nRes.string.settings_connection_protocol_with_api,
                "OpenSubsonic",
                "1.16.1",
            ),
        ),
    )
