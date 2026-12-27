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

import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.lscythe.app.timbre.core.common.AppDispatchers
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.settings_message_server_removed
import dev.lscythe.app.timbre.core.i18n.settings_message_server_removed_generic
import dev.lscythe.app.timbre.core.i18n.settings_message_server_saved
import dev.lscythe.app.timbre.core.model.ServerAccountId
import dev.lscythe.app.timbre.core.preferences.TimbreSettings
import dev.lscythe.app.timbre.core.preferences.TimbreSettingsRepository
import dev.lscythe.app.timbre.core.ui.state.EffectChannel
import dev.lscythe.app.timbre.core.ui.state.launchUiStateTransform
import dev.lscythe.app.timbre.domain.library.TrackMergeRepository
import dev.lscythe.app.timbre.domain.radio.RadioCity
import dev.lscythe.app.timbre.domain.server.ServerAccount
import dev.lscythe.app.timbre.domain.server.ServerAccountRepository
import dev.lscythe.app.timbre.feature.settings.sources.AddSourceStep
import dev.lscythe.app.timbre.feature.settings.sources.UpcomingSourceFeatures
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@ContributesIntoMap(AppScope::class)
@ViewModelKey
class SettingsViewModel
internal constructor(
    private val serverDependencies: SettingsServerDependencies,
    val upcomingSources: UpcomingSourceFeatures,
    private val settingsRepository: TimbreSettingsRepository,
    trackMergeRepository: TrackMergeRepository,
    environment: SettingsEnvironment,
    private val dispatchers: AppDispatchers,
    scope: CoroutineScope? = null,
) : ViewModel() {
    private val activeScope: CoroutineScope = scope ?: viewModelScope
    private val effectChannel = EffectChannel<SettingsEffect>()
    private val syncingAccountIdsState = MutableStateFlow<Set<ServerAccountId>>(emptySet())
    private val editorState = MutableStateFlow<ServerEditorUiState?>(null)
    private val pendingRemovalAccountIdState = MutableStateFlow<ServerAccountId?>(null)
    private val latestAccounts = MutableStateFlow<List<ServerAccount>>(emptyList())
    private val savedServerTestsState =
        MutableStateFlow<Map<ServerAccountId, ConnectionTestState>>(emptyMap())
    private var nextEditorSessionId: Long = 1L
    private var connectionTestJob: Job? = null

    val effects: Flow<SettingsEffect> = effectChannel.effects

    val uiState: State<SettingsUiState> =
        launchUiStateTransform(
            initialValue = SettingsUiState(),
            scope = activeScope,
            dispatchers = dispatchers,
        ) {
            val accountRepository = serverDependencies.accountRepository
            val accounts by
                remember(accountRepository) { accountRepository.observeAccounts() }
                    .collectAsState(initial = emptyList())
            val settings by
                remember(settingsRepository) { settingsRepository.settings }
                    .collectAsState(initial = TimbreSettings())
            val requestedSyncIds by syncingAccountIdsState.collectAsState()
            val runningSyncIds by
                remember(serverDependencies) {
                        serverDependencies.syncCoordinator.syncingAccountIds
                    }
                    .collectAsState()
            val syncingAccountIds = requestedSyncIds + runningSyncIds
            val activeEditor by editorState.collectAsState()
            val pendingRemovalId by pendingRemovalAccountIdState.collectAsState()
            val upcomingSources by upcomingSources.state.collectAsState()
            val savedServerTests by savedServerTestsState.collectAsState()
            val possibleDuplicates by
                remember(trackMergeRepository) { trackMergeRepository.observePossibleDuplicates() }
                    .collectAsState(initial = emptyList())
            val radioHomeCity by
                remember(environment) { environment.radioRepository.observeHomeCity() }
                    .collectAsState(initial = null)
            val radioCities by
                produceState(persistentListOf<RadioCity>(), environment) {
                    value =
                        withContext(dispatchers.default) {
                            environment.radioRepository.cities().inPickerOrder().toPersistentList()
                        }
                }

            latestAccounts.value = accounts
            buildSettingsUiState(
                SettingsUiSnapshot(
                    accounts = accounts,
                    syncingAccountIds = syncingAccountIds,
                    settings = settings,
                    buildCapabilities = environment.buildCapabilities,
                    localTimeProvider = environment.localTimeProvider,
                    editorState = activeEditor,
                    pendingRemovalAccountId = pendingRemovalId,
                    upcomingSources = upcomingSources,
                    savedServerTests = savedServerTests,
                    possibleDuplicateCount = possibleDuplicates.size,
                    radioHomeCity = radioHomeCity,
                    radioCities = radioCities,
                ),
            )
        }

    @Inject
    constructor(
        serverDependencies: SettingsServerDependencies,
        upcomingSources: UpcomingSourceFeatures,
        settingsRepository: TimbreSettingsRepository,
        trackMergeRepository: TrackMergeRepository,
        environment: SettingsEnvironment,
        dispatchers: AppDispatchers,
    ) : this(
        serverDependencies = serverDependencies,
        upcomingSources = upcomingSources,
        settingsRepository = settingsRepository,
        trackMergeRepository = trackMergeRepository,
        environment = environment,
        dispatchers = dispatchers,
        scope = null,
    )

    fun onOpenAddServer() {
        connectionTestJob?.cancel()
        connectionTestJob = null
        editorState.value = ServerEditorUiState(sessionId = nextEditorSessionId++)
    }

    fun onOpenEditServer(
        accountId: ServerAccountId,
        startStep: AddSourceStep = AddSourceStep.SIGN_IN,
    ) {
        val account =
            latestAccounts.value.firstOrNull { candidate -> candidate.id == accountId } ?: return
        connectionTestJob?.cancel()
        connectionTestJob = null
        editorState.value =
            ServerEditorUiState(
                sessionId = nextEditorSessionId++,
                editingAccountId = account.id,
                serverType = account.serverType,
                initialDisplayName = account.displayName,
                initialBaseUrl = account.baseUrl,
                initialUsername = account.username,
                isInitialLegacyAuthEnabled = account.isLegacyAuthEnabled,
                isEnabled = account.isEnabled,
                startStep = startStep,
            )
    }

    fun onDismissEditor() {
        connectionTestJob?.cancel()
        connectionTestJob = null
        editorState.value = null
    }

    fun onTestConnection(input: ServerEditorFormInput) {
        val currentEditor = editorState.value ?: return
        val sessionId = currentEditor.sessionId
        val draft = buildServerAccountDraft(currentEditor, input)
        connectionTestJob?.cancel()
        updateEditorSession(editorState, sessionId) { state ->
            state.copy(connectionTest = ConnectionTestState.Testing, saveError = null)
        }
        connectionTestJob =
            activeScope.launch(dispatchers.default) {
                val resultState =
                    serverDependencies.connectionTester
                        .testConnection(draft)
                        .fold(
                            ifLeft = { error -> ConnectionTestState.Failure(error.message) },
                            ifRight = { info ->
                                ConnectionTestState.Success(formatConnectionSuccess(info))
                            },
                        )
                updateEditorSession(editorState, sessionId) { state ->
                    state.copy(connectionTest = resultState)
                }
            }
    }

    fun onSaveServer(input: ServerEditorFormInput) {
        val currentEditor = editorState.value ?: return
        if (currentEditor.isSaving) {
            return
        }
        connectionTestJob?.cancel()
        connectionTestJob = null
        val sessionId = currentEditor.sessionId
        val draft = buildServerAccountDraft(currentEditor, input)
        updateEditorSession(editorState, sessionId) { state ->
            state.copy(
                isSaving = true,
                saveError = null,
                connectionTest = state.connectionTest.resetIfTesting(),
            )
        }
        serverDependencies.appScope.launch(dispatchers.default) {
            settingsRepository
                .saveWithConfirmedPlainHttp(draft) {
                    serverDependencies.useCases.saveServerAccount(it)
                }
                .fold(
                    ifLeft = { error ->
                        updateEditorSession(editorState, sessionId) { state ->
                            state.copy(isSaving = false, saveError = error.message)
                        }
                    },
                    ifRight = { saved ->
                        updateEditorSession(editorState, sessionId) { null }
                        effectChannel.send(
                            SettingsEffect.ShowMessage(
                                UiText.Resource(
                                    I18nRes.string.settings_message_server_saved,
                                    saved.displayName,
                                ),
                            ),
                        )
                    },
                )
        }
    }

    fun onTestSavedServer(accountId: ServerAccountId) {
        val account = latestAccounts.value.firstOrNull { candidate -> candidate.id == accountId }
        if (account == null) return
        savedServerTestsState.update { current ->
            current + (accountId to ConnectionTestState.Testing)
        }
        activeScope.launch(dispatchers.default) {
            val result =
                serverDependencies.connectionTester
                    .testConnection(account.toConnectionDraft())
                    .fold(
                        ifLeft = { error -> ConnectionTestState.Failure(error.message) },
                        ifRight = { info ->
                            ConnectionTestState.Success(formatConnectionSuccess(info))
                        },
                    )
            savedServerTestsState.update { current -> current + (accountId to result) }
        }
    }

    fun onSyncServer(
        accountId: ServerAccountId,
        knownDisplayName: String? = null,
    ) {
        if (accountId in serverDependencies.syncCoordinator.syncingAccountIds.value) {
            return
        }
        val previous = syncingAccountIdsState.getAndUpdate { current -> current + accountId }
        if (accountId in previous) {
            return
        }
        serverDependencies.appScope.launch(dispatchers.default) {
            try {
                serverDependencies.useCases
                    .syncServerAccount(accountId)
                    .fold(
                        ifLeft = { error ->
                            if (error !is AppError.Source.NotFound) {
                                effectChannel.send(
                                    SettingsEffect.ShowMessage(UiText.Dynamic(error.message)),
                                )
                            }
                        },
                        ifRight = { summary ->
                            val accountName =
                                knownDisplayName
                                    ?: latestAccounts.value
                                        .firstOrNull { candidate -> candidate.id == accountId }
                                        ?.displayName
                            effectChannel.send(
                                SettingsEffect.ShowMessage(
                                    formatSyncSummaryMessage(accountName, summary),
                                ),
                            )
                        },
                    )
            } finally {
                syncingAccountIdsState.update { current -> current - accountId }
            }
        }
    }

    fun onToggleServerEnabled(
        accountId: ServerAccountId,
        isEnabled: Boolean,
    ) {
        serverDependencies.appScope.launch(dispatchers.default) {
            serverDependencies.useCases.toggleServerAccount(accountId, isEnabled).onLeft { error ->
                effectChannel.send(SettingsEffect.ShowMessage(UiText.Dynamic(error.message)))
            }
        }
    }

    fun onRequestRemoveServer(accountId: ServerAccountId) {
        pendingRemovalAccountIdState.value = accountId
    }

    fun onDismissRemoveServer() {
        pendingRemovalAccountIdState.value = null
    }

    fun onConfirmRemoveServer() {
        val targetId = pendingRemovalAccountIdState.getAndUpdate { null } ?: return
        val targetName =
            latestAccounts.value.firstOrNull { account -> account.id == targetId }?.displayName
        serverDependencies.appScope.launch(dispatchers.default) {
            serverDependencies.useCases
                .removeServerAccount(targetId)
                .fold(
                    ifLeft = { error ->
                        effectChannel.send(
                            SettingsEffect.ShowMessage(UiText.Dynamic(error.message)),
                        )
                    },
                    ifRight = {
                        val message =
                            if (targetName != null) {
                                UiText.Resource(
                                    I18nRes.string.settings_message_server_removed,
                                    targetName,
                                )
                            } else {
                                UiText.Resource(
                                    I18nRes.string.settings_message_server_removed_generic,
                                )
                            }
                        effectChannel.send(SettingsEffect.ShowMessage(message))
                    },
                )
        }
    }

    fun onPreferenceAction(action: SettingsPreferenceAction) {
        activeScope.launch(dispatchers.default) {
            settingsRepository
                .update { current -> applyPreferenceAction(current, action) }
                .fold(
                    ifLeft = { error ->
                        effectChannel.send(
                            SettingsEffect.ShowMessage(UiText.Dynamic(error.message)),
                        )
                    },
                    ifRight = {
                        if (action is SettingsPreferenceAction.SetRemoteAutoSync) {
                            serverDependencies.remoteSyncScheduler.configurePeriodicSync(
                                action.isEnabled &&
                                    serverDependencies.accountRepository.hasEnabledServer(),
                            )
                        }
                    },
                )
        }
    }
}

private suspend fun ServerAccountRepository.hasEnabledServer(): Boolean =
    listAccounts()
        .fold(
            ifLeft = { false },
            ifRight = { accounts -> accounts.any(ServerAccount::isEnabled) },
        )
