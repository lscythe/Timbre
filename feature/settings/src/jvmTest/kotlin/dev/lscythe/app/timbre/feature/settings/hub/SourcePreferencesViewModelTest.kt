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

import arrow.core.right
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.model.PlainHttpPolicy
import dev.lscythe.app.timbre.core.model.ServerAccountId
import dev.lscythe.app.timbre.core.model.SongPreference
import dev.lscythe.app.timbre.core.preferences.TimbreSettings
import dev.lscythe.app.timbre.domain.server.ServerAccountDraft
import dev.lscythe.app.timbre.domain.server.ServerConnectionInfo
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

private const val HOME_URL = "http://192.168.1.40:4533"

class SourcePreferencesViewModelTest :
    BehaviorSpec({
        Given("source settings chosen on the screen") {
            When("the view model is created again over the same settings") {
                Then("it shows each of them again") { runTest { verifySettingsSurvive(this) } }
            }
            When("plain http is allowed or the policy changes") {
                Then("no sync is started") { runTest { verifyNoSyncStarts(this) } }
            }
        }

        Given("a server whose plain http switch is off") {
            When("the address is saved with plain http confirmed") {
                Then("the server is unblocked before it is saved") {
                    runTest { verifyConfirmedSaveUnblocksFirst(this) }
                }
            }
            When("it is saved without the address screen being confirmed") {
                Then("the switch stays off") { runTest { verifyUnconfirmedSaveKeepsBlock(this) } }
            }
            When("the connection is tested with plain http confirmed") {
                Then("the tester is told about the consent") {
                    runTest { verifyTestCarriesConsent(this) }
                }
            }
            When("the confirmed save fails") {
                Then("the server is blocked again") {
                    runTest { verifyFailedSaveRestoresBlock(this) }
                }
            }
            When("unblocking it cannot be written") {
                Then("the editor shows the error and nothing is saved") {
                    runTest { verifyFailedUnblockSkipsSave(this) }
                }
            }
        }

        Given("a server that was already allowed to use plain http") {
            When("a confirmed save fails") {
                Then("it stays allowed") { runTest { verifyFailedSaveKeepsAllowed(this) } }
            }
        }

        Given("a synced plain http server") {
            When("its switch is turned off or the policy forbids it") {
                Then("it is shown as blocked") { runTest { verifyBlockedServerIsShown(this) } }
            }
        }
    })

private suspend fun verifySettingsSurvive(testScope: TestScope) {
    val store = InMemorySettingsDataStore()
    val harness = testScope.createSettingsHarness(settingsStore = store)
    val first = harness.seedServer(displayName = "First")
    val second = harness.seedServer(displayName = "Second")
    harness.settleUiState { state -> state.servers.size == 2 }

    harness.viewModel.onPreferenceAction(
        SettingsPreferenceAction.MoveSource(
            sourceId = second.sourceId,
            offset = -1,
            serverSourceIds = listOf(first.sourceId, second.sourceId),
        ),
    )
    harness.viewModel.onPreferenceAction(
        SettingsPreferenceAction.SelectSongPreference(SongPreference.BEST_QUALITY),
    )
    harness.viewModel.onPreferenceAction(
        SettingsPreferenceAction.SelectPlainHttpPolicy(PlainHttpPolicy.NEVER),
    )
    harness.viewModel.onPreferenceAction(
        SettingsPreferenceAction.SetPlainHttpAllowed(first.id, isAllowed = false),
    )
    harness.settleUiState { state -> !state.sourcePreferences.isPlainHttpAllowed(first.id) }

    val reopened = testScope.createSettingsHarness(settingsStore = store)
    reopened.settleUiState { state ->
        state.sourcePreferences.songPreference == SongPreference.BEST_QUALITY
    }

    val shown = reopened.viewModel.uiState.value.sourcePreferences
    shown.sourceOrder.shouldContainExactly(second.sourceId, first.sourceId)
    shown.songPreference shouldBe SongPreference.BEST_QUALITY
    shown.plainHttpPolicy shouldBe PlainHttpPolicy.NEVER
    shown.isPlainHttpAllowed(first.id) shouldBe false
    shown.isPlainHttpAllowed(second.id) shouldBe true
}

private suspend fun verifyNoSyncStarts(testScope: TestScope) {
    val id = ServerAccountId("srv-1")
    val harness =
        testScope.createSettingsHarness(TimbreSettings(plainHttpBlockedServerIds = setOf(id)))

    harness.viewModel.onPreferenceAction(
        SettingsPreferenceAction.SetPlainHttpAllowed(id, isAllowed = true),
    )
    harness.viewModel.onPreferenceAction(
        SettingsPreferenceAction.SelectPlainHttpPolicy(PlainHttpPolicy.ANY_SERVER),
    )
    harness.settleUiState { state ->
        state.sourcePreferences.plainHttpPolicy == PlainHttpPolicy.ANY_SERVER &&
            state.sourcePreferences.isPlainHttpAllowed(id)
    }

    harness.syncScheduler.immediateRequests shouldBe emptyList()
    harness.syncScheduler.periodicConfigs shouldBe emptyList()
}

private suspend fun SettingsTestHarness.openBlockedServer(): ServerAccountId {
    val account = seedServer(baseUrl = HOME_URL)
    settleUiState { state -> state.servers.size == 1 }
    viewModel.onPreferenceAction(
        SettingsPreferenceAction.SetPlainHttpAllowed(account.id, isAllowed = false),
    )
    settleUiState { state -> !state.sourcePreferences.isPlainHttpAllowed(account.id) }
    viewModel.onOpenEditServer(account.id)
    settleUiState { state -> state.editorState != null }
    return account.id
}

private fun formInput(isPlainHttpConfirmed: Boolean): ServerEditorFormInput =
    ServerEditorFormInput(
        displayName = "Home",
        baseUrl = HOME_URL,
        username = "alice",
        password = "",
        isLegacyAuthEnabled = false,
        isPlainHttpConfirmed = isPlainHttpConfirmed,
    )

private suspend fun SettingsTestHarness.blockedIds(): Set<ServerAccountId> =
    settingsRepository.settings.first().plainHttpBlockedServerIds

private suspend fun verifyConfirmedSaveUnblocksFirst(testScope: TestScope) {
    val harness = testScope.createSettingsHarness()
    val id = harness.openBlockedServer()
    var blockedAtSave: Set<ServerAccountId>? = null
    harness.accountRepository.onSaveAccount = { blockedAtSave = harness.blockedIds() }

    harness.viewModel.onSaveServer(formInput(isPlainHttpConfirmed = true))
    harness.settleUiState { state -> state.editorState == null }

    blockedAtSave shouldBe emptySet()
    harness.blockedIds() shouldBe emptySet()
    harness.accountRepository.savedDrafts.last().isPlainHttpConfirmed shouldBe true
    harness.accountRepository.savedDrafts.last().id shouldBe id
}

private suspend fun verifyUnconfirmedSaveKeepsBlock(testScope: TestScope) {
    val harness = testScope.createSettingsHarness()
    val id = harness.openBlockedServer()

    harness.viewModel.onSaveServer(formInput(isPlainHttpConfirmed = false))
    harness.settleUiState { state -> state.editorState == null }

    harness.blockedIds() shouldBe setOf(id)
}

private suspend fun verifyTestCarriesConsent(testScope: TestScope) {
    val testedDrafts = mutableListOf<ServerAccountDraft>()
    val harness =
        testScope.createSettingsHarness(
            onTestConnection = { draft ->
                testedDrafts += draft
                ServerConnectionInfo(
                        serverType = "Navidrome",
                        serverVersion = "0.55.0",
                        apiVersion = "1.16.1",
                        isOpenSubsonic = true,
                    )
                    .right()
            },
        )
    val id = harness.openBlockedServer()

    harness.viewModel.onTestConnection(formInput(isPlainHttpConfirmed = true))
    harness.settleUntil { testedDrafts.size == 1 }

    testedDrafts.single().isPlainHttpConfirmed shouldBe true
    harness.blockedIds() shouldBe setOf(id)
}

private suspend fun verifyFailedSaveRestoresBlock(testScope: TestScope) {
    val harness = testScope.createSettingsHarness()
    val id = harness.openBlockedServer()
    harness.accountRepository.nextSaveError = AppError.Storage.PreferencesCorrupted("disk full")

    harness.viewModel.onSaveServer(formInput(isPlainHttpConfirmed = true))
    harness.settleUiState { state -> state.editorState?.saveError != null }

    harness.blockedIds() shouldBe setOf(id)
}

private suspend fun verifyFailedSaveKeepsAllowed(testScope: TestScope) {
    val harness = testScope.createSettingsHarness()
    val account = harness.seedServer(baseUrl = HOME_URL)
    harness.settleUiState { state -> state.servers.size == 1 }
    harness.viewModel.onOpenEditServer(account.id)
    harness.settleUiState { state -> state.editorState != null }
    harness.accountRepository.nextSaveError = AppError.Storage.PreferencesCorrupted("disk full")

    harness.viewModel.onSaveServer(formInput(isPlainHttpConfirmed = true))
    harness.settleUiState { state -> state.editorState?.saveError != null }

    harness.blockedIds() shouldBe emptySet()
}

private suspend fun verifyBlockedServerIsShown(testScope: TestScope) {
    val harness = testScope.createSettingsHarness()
    val account = harness.seedServer(baseUrl = HOME_URL)
    harness.settleUiState { state -> state.servers.size == 1 }
    fun isShownBlocked() = harness.viewModel.uiState.value.servers.single().isPlainHttpBlocked
    isShownBlocked() shouldBe false

    harness.viewModel.onPreferenceAction(
        SettingsPreferenceAction.SetPlainHttpAllowed(account.id, isAllowed = false),
    )
    harness.settleUiState { state -> !state.sourcePreferences.isPlainHttpAllowed(account.id) }
    isShownBlocked() shouldBe true

    harness.viewModel.onPreferenceAction(
        SettingsPreferenceAction.SetPlainHttpAllowed(account.id, isAllowed = true),
    )
    harness.settleUiState { state -> state.sourcePreferences.isPlainHttpAllowed(account.id) }
    isShownBlocked() shouldBe false

    harness.viewModel.onPreferenceAction(
        SettingsPreferenceAction.SelectPlainHttpPolicy(PlainHttpPolicy.NEVER),
    )
    harness.settleUiState { state ->
        state.sourcePreferences.plainHttpPolicy == PlainHttpPolicy.NEVER
    }
    isShownBlocked() shouldBe true
}

private suspend fun verifyFailedUnblockSkipsSave(testScope: TestScope) {
    val store = FailOnDemandSettingsDataStore()
    val harness = testScope.createSettingsHarness(settingsStore = store)
    harness.openBlockedServer()
    val savesBefore = harness.accountRepository.savedDrafts.size
    store.isFailing = true

    harness.viewModel.onSaveServer(formInput(isPlainHttpConfirmed = true))
    harness.settleUiState { state -> state.editorState?.saveError != null }

    val editor = harness.viewModel.uiState.value.editorState.shouldNotBeNull()
    editor.isSaving shouldBe false
    harness.accountRepository.savedDrafts.size shouldBe savesBefore
}
