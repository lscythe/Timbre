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

package dev.lscythe.app.timbre.feature.settings.sources

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.settings_message_coming_soon
import dev.lscythe.app.timbre.core.model.ServerAccountId
import dev.lscythe.app.timbre.core.model.plainHttpAvailability
import dev.lscythe.app.timbre.core.ui.i18n.rememberUiTextMessageShower
import dev.lscythe.app.timbre.core.ui.layout.LocalSnackbarBottomPadding
import dev.lscythe.app.timbre.core.ui.state.CollectEffects
import dev.lscythe.app.timbre.feature.settings.hub.ConnectionTestState
import dev.lscythe.app.timbre.feature.settings.hub.SettingsEffect
import dev.lscythe.app.timbre.feature.settings.hub.SettingsPreferenceAction
import dev.lscythe.app.timbre.feature.settings.hub.SettingsUiState
import dev.lscythe.app.timbre.feature.settings.hub.SettingsViewModel
import dev.zacsweers.metrox.viewmodel.metroViewModel
import kotlinx.coroutines.flow.Flow

private val ComingSoonMessage = UiText.Resource(I18nRes.string.settings_message_coming_soon)

@Composable
fun SettingsSourcesRoute(
    onBack: () -> Unit,
    onOpenServer: (ServerAccountId) -> Unit,
    onOpenExtensions: () -> Unit,
    onOpenDuplicates: () -> Unit,
    onOpenLocalFiles: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenRadio: () -> Unit = {},
    viewModel: SettingsViewModel = metroViewModel(),
) {
    val uiState by viewModel.uiState
    val snackbarHostState = remember { SnackbarHostState() }
    val showMessage = rememberUiTextMessageShower(snackbarHostState)
    CollectSettingsMessages(effects = viewModel.effects, showMessage = showMessage)
    val overlayActions =
        remember(viewModel, showMessage) { sourcesOverlayActions(viewModel, showMessage) }
    var isUpdateSheetOpen by rememberSaveable { mutableStateOf(false) }
    val currentOnOpenServer by rememberUpdatedState(onOpenServer)
    val currentOnOpenExtensions by rememberUpdatedState(onOpenExtensions)
    val currentOnOpenDuplicates by rememberUpdatedState(onOpenDuplicates)
    val currentOnOpenLocalFiles by rememberUpdatedState(onOpenLocalFiles)
    val currentOnOpenRadio by rememberUpdatedState(onOpenRadio)
    val actions =
        remember(viewModel, showMessage) {
            SourcesScreenActions(
                onOpenSource = { row ->
                    val serverId = row.serverId
                    if (serverId != null) {
                        currentOnOpenServer(serverId)
                    } else {
                        currentOnOpenLocalFiles()
                    }
                },
                onAddSource = viewModel::onOpenAddServer,
                onMoveSource = { sourceId, offset, serverSourceIds ->
                    viewModel.onPreferenceAction(
                        SettingsPreferenceAction.MoveSource(sourceId, offset, serverSourceIds),
                    )
                },
                onToggleRemoteAutoSync = { enabled ->
                    viewModel.onPreferenceAction(
                        SettingsPreferenceAction.SetRemoteAutoSync(enabled),
                    )
                },
                onReviewConfigUpdate = { isUpdateSheetOpen = true },
                onOpenServiceConfig = { showMessage(ComingSoonMessage) },
                onSelectSongPreference = { preference ->
                    viewModel.onPreferenceAction(
                        SettingsPreferenceAction.SelectSongPreference(preference),
                    )
                },
                onSelectPlainHttpPolicy = { policy ->
                    viewModel.onPreferenceAction(
                        SettingsPreferenceAction.SelectPlainHttpPolicy(policy),
                    )
                },
                onOpenLiveRadio = { currentOnOpenRadio() },
                onOpenExtensions = { currentOnOpenExtensions() },
                onOpenDuplicates = { currentOnOpenDuplicates() },
            )
        }

    Box(modifier = modifier.fillMaxSize()) {
        SettingsSourcesScreen(
            uiState = uiState,
            snackbarHostState = snackbarHostState,
            actions = actions,
            onBack = onBack,
            modifier = Modifier.fillMaxSize(),
        )
        SourcesOverlays(uiState = uiState, actions = overlayActions)
        val pendingUpdate = uiState.upcomingSources.pendingConfigUpdate
        if (isUpdateSheetOpen && pendingUpdate != null) {
            ConfigUpdateSheet(
                update = pendingUpdate,
                onDismiss = { isUpdateSheetOpen = false },
                onInstall = {
                    isUpdateSheetOpen = false
                    showMessage(ComingSoonMessage)
                },
            )
        }
    }
}

@Composable
fun SettingsServerDetailRoute(
    accountId: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = metroViewModel(),
) {
    val uiState by viewModel.uiState
    val snackbarHostState = remember { SnackbarHostState() }
    val showMessage = rememberUiTextMessageShower(snackbarHostState)
    CollectSettingsMessages(effects = viewModel.effects, showMessage = showMessage)
    val overlayActions =
        remember(viewModel, showMessage) { sourcesOverlayActions(viewModel, showMessage) }
    val serverId = remember(accountId) { ServerAccountId(accountId) }
    val server = uiState.servers.firstOrNull { candidate -> candidate.id == serverId }
    LeaveWhenRemoved(isPresent = server != null, onBack = onBack)
    val actions =
        remember(viewModel, serverId, showMessage) {
            serverDetailActions(viewModel, serverId, showMessage)
        }

    Box(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        if (server != null) {
            val preferences = uiState.sourcePreferences
            ServerDetailScreen(
                uiState =
                    ServerDetailUiState(
                        server = server,
                        connectionTest =
                            uiState.savedServerTests[serverId] ?: ConnectionTestState.Idle,
                        plainHttp =
                            plainHttpAvailability(server.baseUrl, preferences.plainHttpPolicy),
                        isPlainHttpAllowed = preferences.isPlainHttpAllowed(serverId),
                    ),
                snackbarHostState = snackbarHostState,
                actions = actions,
                onBack = onBack,
                modifier = Modifier.fillMaxSize(),
            )
        }
        SourcesOverlays(uiState = uiState, actions = overlayActions)
    }
}

@Composable
fun SettingsExtensionsRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val showMessage = rememberUiTextMessageShower(snackbarHostState)
    Box(modifier = modifier.fillMaxSize()) {
        ExtensionsScreen(
            onBack = onBack,
            onAddRepo = { showMessage(ComingSoonMessage) },
            modifier = Modifier.fillMaxSize(),
        )
        SnackbarHost(
            hostState = snackbarHostState,
            modifier =
                Modifier.align(Alignment.BottomCenter)
                    .padding(bottom = LocalSnackbarBottomPadding.current),
        )
    }
}

private fun serverDetailActions(
    viewModel: SettingsViewModel,
    serverId: ServerAccountId,
    showMessage: (UiText) -> Unit,
): ServerDetailActions =
    ServerDetailActions(
        onTest = { viewModel.onTestSavedServer(serverId) },
        onEditAddress = { viewModel.onOpenEditServer(serverId, AddSourceStep.ADDRESS) },
        onSetPlainHttpAllowed = { isAllowed ->
            viewModel.onPreferenceAction(
                SettingsPreferenceAction.SetPlainHttpAllowed(serverId, isAllowed),
            )
        },
        onSignInAgain = { viewModel.onOpenEditServer(serverId, AddSourceStep.SIGN_IN) },
        onSignOut = { showMessage(ComingSoonMessage) },
        onSetPaused = { isPaused -> viewModel.onToggleServerEnabled(serverId, !isPaused) },
        onSync = { viewModel.onSyncServer(serverId) },
        onRemove = { viewModel.onRequestRemoveServer(serverId) },
    )

@Immutable
private data class SourcesOverlayActions(
    val sheet: AddSourceSheetActions,
    val onDismissRemoval: () -> Unit,
    val onConfirmRemoval: () -> Unit,
)

private fun sourcesOverlayActions(
    viewModel: SettingsViewModel,
    showMessage: (UiText) -> Unit,
): SourcesOverlayActions =
    SourcesOverlayActions(
        sheet =
            AddSourceSheetActions(
                onDismiss = viewModel::onDismissEditor,
                onTestConnection = viewModel::onTestConnection,
                onSave = viewModel::onSaveServer,
                onCheckConfigLink = viewModel.upcomingSources::checkConfigLink,
                onAddUpcomingSource = { _, _ ->
                    viewModel.onDismissEditor()
                    showMessage(ComingSoonMessage)
                },
                onStartBrowserSignIn = { showMessage(ComingSoonMessage) },
            ),
        onDismissRemoval = viewModel::onDismissRemoveServer,
        onConfirmRemoval = viewModel::onConfirmRemoveServer,
    )

@Composable
private fun SourcesOverlays(uiState: SettingsUiState, actions: SourcesOverlayActions) {
    uiState.editorState?.let { editorState ->
        AddSourceSheet(
            editorState = editorState,
            upcoming = uiState.upcomingSources,
            plainHttpPolicy = uiState.sourcePreferences.plainHttpPolicy,
            actions = actions.sheet,
        )
    }
    uiState.pendingRemovalServer?.let { server ->
        RemoveServerDialog(
            server = server,
            onDismiss = actions.onDismissRemoval,
            onConfirm = actions.onConfirmRemoval,
        )
    }
}

private class PresenceWatch {
    var hasBeenPresent = false
    var hasLeft = false

    fun shouldLeave(isPresent: Boolean): Boolean {
        if (isPresent) {
            hasBeenPresent = true
            return false
        }
        if (!hasBeenPresent || hasLeft) return false
        hasLeft = true
        return true
    }
}

@Composable
private fun LeaveWhenRemoved(isPresent: Boolean, onBack: () -> Unit) {
    val watch = remember { PresenceWatch() }
    SideEffect { if (watch.shouldLeave(isPresent)) onBack() }
}

@Composable
private fun CollectSettingsMessages(
    effects: Flow<SettingsEffect>,
    showMessage: (UiText) -> Unit,
) {
    CollectEffects(effects) { effect ->
        when (effect) {
            is SettingsEffect.ShowMessage -> showMessage(effect.message)
        }
    }
}
