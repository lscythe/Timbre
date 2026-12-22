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

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.lscythe.app.timbre.core.common.AppDispatchers
import dev.lscythe.app.timbre.core.preferences.LocalAudioFileType
import dev.lscythe.app.timbre.core.preferences.LocalCoverArtPreference
import dev.lscythe.app.timbre.core.preferences.LocalLibrarySettings
import dev.lscythe.app.timbre.core.preferences.LocalRescanSchedule
import dev.lscythe.app.timbre.core.preferences.TimbreSettingsRepository
import dev.lscythe.app.timbre.core.ui.state.EffectChannel
import dev.lscythe.app.timbre.core.ui.state.launchUiStateTransform
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableSet
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

@Immutable
data class LocalLibrarySettingsUiState(
    val skippedFolders: ImmutableList<String> = persistentListOf(),
    val rescanSchedule: LocalRescanSchedule = LocalRescanSchedule.ON_CHANGE,
    val enabledFileTypes: ImmutableSet<LocalAudioFileType> = persistentSetOf(),
    val coverArtPreference: LocalCoverArtPreference = LocalCoverArtPreference.EMBEDDED_AND_FOLDER,
    val isImportM3uPlaylistsEnabled: Boolean = true,
)

@Immutable
data class LocalLibrarySettingsActions(
    val onPickSkippedFolder: (() -> Unit)?,
    val onRemoveSkippedFolder: (String) -> Unit,
    val onSelectRescanSchedule: (LocalRescanSchedule) -> Unit,
    val onToggleFileType: (LocalAudioFileType) -> Unit,
    val onSelectCoverArtPreference: (LocalCoverArtPreference) -> Unit,
    val onToggleImportM3uPlaylists: (Boolean) -> Unit,
)

sealed interface LocalLibrarySettingsEffect {
    data class ReleaseFolder(val folder: String) : LocalLibrarySettingsEffect
}

@ContributesIntoMap(AppScope::class)
@ViewModelKey
class LocalLibrarySettingsViewModel
internal constructor(
    private val settingsRepository: TimbreSettingsRepository,
    private val dispatchers: AppDispatchers,
    scope: CoroutineScope? = null,
) : ViewModel() {
    private val activeScope: CoroutineScope = scope ?: viewModelScope
    private val effectChannel = EffectChannel<LocalLibrarySettingsEffect>()

    val effects: Flow<LocalLibrarySettingsEffect> = effectChannel.effects

    val uiState: State<LocalLibrarySettingsUiState> =
        launchUiStateTransform(
            initialValue = LocalLibrarySettingsUiState(),
            scope = activeScope,
            dispatcher = dispatchers.default,
        ) {
            val settings by
                remember(settingsRepository) { settingsRepository.settings }
                    .collectAsState(initial = null)
            remember(settings) {
                val local = settings?.localLibrary ?: LocalLibrarySettings()
                LocalLibrarySettingsUiState(
                    skippedFolders = local.skippedFolders.toImmutableList(),
                    rescanSchedule = local.rescanSchedule,
                    enabledFileTypes = local.enabledFileTypes.toImmutableSet(),
                    coverArtPreference = local.coverArtPreference,
                    isImportM3uPlaylistsEnabled = local.isImportM3uPlaylistsEnabled,
                )
            }
        }

    @Inject
    constructor(
        settingsRepository: TimbreSettingsRepository,
        dispatchers: AppDispatchers,
    ) : this(settingsRepository = settingsRepository, dispatchers = dispatchers, scope = null)

    fun onAddSkippedFolder(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) {
            return
        }
        updateLocal { local -> local.withSkippedFolder(clean) }
    }

    fun onSkippedFolderPicked(folder: String) {
        val label = folderLabel(folder).trim()
        if (label.isEmpty()) {
            return
        }
        activeScope.launch(dispatchers.default) {
            var isMusicFolder = false
            settingsRepository
                .update { current ->
                    isMusicFolder = folder in current.localMusicFolders
                    current.copy(localLibrary = current.localLibrary.withSkippedFolder(label))
                }
                .onRight {
                    if (!isMusicFolder) {
                        effectChannel.send(LocalLibrarySettingsEffect.ReleaseFolder(folder))
                    }
                }
        }
    }

    fun onRemoveSkippedFolder(name: String) {
        updateLocal { local ->
            local.copy(
                skippedFolders =
                    local.skippedFolders.filterNot { folder ->
                        folder.equals(name, ignoreCase = true)
                    },
            )
        }
    }

    fun onSelectRescanSchedule(schedule: LocalRescanSchedule) {
        updateLocal { local -> local.copy(rescanSchedule = schedule) }
    }

    fun onToggleFileType(fileType: LocalAudioFileType) {
        updateLocal { local ->
            val next =
                if (fileType in local.enabledFileTypes) {
                    if (local.enabledFileTypes.size <= 1) {
                        local.enabledFileTypes
                    } else {
                        local.enabledFileTypes - fileType
                    }
                } else {
                    local.enabledFileTypes + fileType
                }
            local.copy(enabledFileTypes = next)
        }
    }

    fun onSelectCoverArtPreference(preference: LocalCoverArtPreference) {
        updateLocal { local -> local.copy(coverArtPreference = preference) }
    }

    fun onToggleImportM3uPlaylists(isEnabled: Boolean) {
        updateLocal { local -> local.copy(isImportM3uPlaylistsEnabled = isEnabled) }
    }

    private fun updateLocal(transform: (LocalLibrarySettings) -> LocalLibrarySettings) {
        activeScope.launch(dispatchers.default) {
            settingsRepository.update { current ->
                current.copy(localLibrary = transform(current.localLibrary))
            }
        }
    }
}

private fun LocalLibrarySettings.withSkippedFolder(name: String): LocalLibrarySettings {
    val isAlreadySkipped = skippedFolders.any { folder -> folder.equals(name, ignoreCase = true) }
    return if (isAlreadySkipped) this else copy(skippedFolders = skippedFolders + name)
}
