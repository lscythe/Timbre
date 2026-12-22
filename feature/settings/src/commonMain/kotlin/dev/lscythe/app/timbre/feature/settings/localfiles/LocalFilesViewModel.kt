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

import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.lscythe.app.timbre.core.common.AppDispatchers
import dev.lscythe.app.timbre.core.common.LocalTimeProvider
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.settings_message_local_files_removed
import dev.lscythe.app.timbre.core.i18n.settings_message_synced_tracks
import dev.lscythe.app.timbre.core.preferences.TimbreSettingsRepository
import dev.lscythe.app.timbre.core.ui.state.EffectChannel
import dev.lscythe.app.timbre.core.ui.state.launchUiStateTransform
import dev.lscythe.app.timbre.domain.library.LocalScanController
import dev.lscythe.app.timbre.domain.library.LocalScanOutcome
import dev.lscythe.app.timbre.domain.library.LocalScanTrigger
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@ContributesIntoMap(AppScope::class)
@ViewModelKey
class LocalFilesViewModel
internal constructor(
    private val scanController: LocalScanController,
    private val settingsRepository: TimbreSettingsRepository,
    private val dispatchers: AppDispatchers,
    localTimeProvider: LocalTimeProvider,
    scope: CoroutineScope? = null,
) : ViewModel() {
    private val activeScope: CoroutineScope = scope ?: viewModelScope
    private val effectChannel = EffectChannel<LocalFilesEffect>()
    private val accessModeOverride = MutableStateFlow<LocalAccessMode?>(null)

    val effects: Flow<LocalFilesEffect> = effectChannel.effects

    val uiState: State<LocalFilesUiState> =
        launchUiStateTransform(
            initialValue = LocalFilesUiState(),
            scope = activeScope,
            dispatcher = dispatchers.default,
        ) {
            val settings by
                remember(settingsRepository) { settingsRepository.settings }
                    .collectAsState(initial = null)
            val scanState by scanController.state.collectAsState()
            val modeOverride by accessModeOverride.collectAsState()

            remember(settings, scanState, modeOverride) {
                val folders = settings?.localMusicFolders.orEmpty().toImmutableList()
                val accessMode =
                    modeOverride
                        ?: if (folders.isNotEmpty()) {
                            LocalAccessMode.PICKED_FOLDERS
                        } else {
                            LocalAccessMode.ALL_MUSIC
                        }
                LocalFilesUiState(
                    isScanning = scanState.isScanning,
                    isPermissionRequired = scanState.isPermissionRequired,
                    scanError = scanState.lastError?.message,
                    lastScan = settings?.lastLocalScan?.toUi(localTimeProvider),
                    folders = folders,
                    accessMode = accessMode,
                )
            }
        }

    init {
        activeScope.launch(dispatchers.default) {
            scanController.outcomes
                .filter { outcome -> outcome.trigger == LocalScanTrigger.MANUAL }
                .collect(::handleOutcome)
        }
    }

    @Inject
    constructor(
        scanController: LocalScanController,
        settingsRepository: TimbreSettingsRepository,
        dispatchers: AppDispatchers,
        localTimeProvider: LocalTimeProvider,
    ) : this(
        scanController = scanController,
        settingsRepository = settingsRepository,
        dispatchers = dispatchers,
        localTimeProvider = localTimeProvider,
        scope = null,
    )

    fun onScanRequested() {
        scanController.requestScan(LocalScanTrigger.MANUAL)
    }

    fun onAudioPermissionResult(isGranted: Boolean) {
        if (isGranted) {
            onScanRequested()
        }
    }

    fun onAddFolder(path: String) {
        val normalized = path.trim()
        if (normalized.isEmpty()) {
            return
        }
        accessModeOverride.value = LocalAccessMode.PICKED_FOLDERS
        updateFoldersThenScan { folders ->
            if (normalized in folders) folders else folders + normalized
        }
    }

    fun onRemoveFolder(path: String) {
        updateFoldersThenScan { folders -> folders.filterNot { folder -> folder == path } }
    }

    fun onRemoveLocalFiles() {
        activeScope.launch(dispatchers.default) {
            val folders = settingsRepository.settings.first().localMusicFolders
            scanController
                .removeLocalLibrary()
                .fold(
                    ifLeft = { error -> showMessage(UiText.Dynamic(error.message)) },
                    ifRight = {
                        showMessage(
                            UiText.Resource(I18nRes.string.settings_message_local_files_removed),
                        )
                        releaseFolders(folders)
                        effectChannel.send(LocalFilesEffect.NavigateBack)
                    },
                )
        }
    }

    fun onSelectAccessMode(mode: LocalAccessMode) {
        accessModeOverride.value = mode
        if (mode != LocalAccessMode.ALL_MUSIC) {
            return
        }
        activeScope.launch(dispatchers.default) {
            var previousFolders = emptyList<String>()
            settingsRepository
                .update { current ->
                    previousFolders = current.localMusicFolders
                    current.copy(localMusicFolders = emptyList())
                }
                .fold(
                    ifLeft = { error ->
                        accessModeOverride.value = null
                        showMessage(UiText.Dynamic(error.message))
                    },
                    ifRight = {
                        if (previousFolders.isNotEmpty()) {
                            releaseFolders(previousFolders)
                            onScanRequested()
                        }
                    },
                )
        }
    }

    private fun updateFoldersThenScan(transform: (List<String>) -> List<String>) {
        activeScope.launch(dispatchers.default) {
            var released = emptyList<String>()
            settingsRepository
                .update { current ->
                    val updated = transform(current.localMusicFolders)
                    released = current.localMusicFolders - updated.toSet()
                    current.copy(localMusicFolders = updated)
                }
                .fold(
                    ifLeft = { error -> showMessage(UiText.Dynamic(error.message)) },
                    ifRight = {
                        releaseFolders(released)
                        onScanRequested()
                    },
                )
        }
    }

    private fun releaseFolders(folders: List<String>) {
        if (folders.isNotEmpty()) {
            effectChannel.send(LocalFilesEffect.ReleaseFolders(folders))
        }
    }

    private fun handleOutcome(outcome: LocalScanOutcome) {
        when (outcome) {
            is LocalScanOutcome.Completed ->
                showMessage(
                    UiText.Plural(
                        res = I18nRes.plurals.settings_message_synced_tracks,
                        quantity = outcome.summary.scannedCount,
                        outcome.summary.scannedCount,
                    ),
                )
            is LocalScanOutcome.PermissionRequired ->
                effectChannel.send(LocalFilesEffect.RequestAudioPermission)
            is LocalScanOutcome.Failed -> showMessage(UiText.Dynamic(outcome.error.message))
        }
    }

    private fun showMessage(message: UiText) {
        effectChannel.send(LocalFilesEffect.ShowMessage(message))
    }
}
