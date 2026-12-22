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
import dev.lscythe.app.timbre.core.i18n.UiText
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

@Immutable data class LastLocalScanUi(val trackCount: Int, val date: String)

enum class LocalAccessMode {
    ALL_MUSIC,
    PICKED_FOLDERS,
}

@Immutable
data class LocalFilesUiState(
    val isScanning: Boolean = false,
    val isPermissionRequired: Boolean = false,
    val scanError: String? = null,
    val lastScan: LastLocalScanUi? = null,
    val folders: ImmutableList<String> = persistentListOf(),
    val accessMode: LocalAccessMode = LocalAccessMode.ALL_MUSIC,
)

sealed interface LocalFilesEffect {
    data object RequestAudioPermission : LocalFilesEffect

    data object NavigateBack : LocalFilesEffect

    data class ReleaseFolders(val folders: List<String>) : LocalFilesEffect

    data class ShowMessage(val message: UiText) : LocalFilesEffect
}

@Immutable
data class LocalFilesScreenActions(
    val onScan: () -> Unit,
    val onGrantAccess: () -> Unit,
    val onOpenAppSettings: (() -> Unit)?,
    val onSelectAccessMode: (LocalAccessMode) -> Unit,
    val onAddFolder: (() -> Unit)?,
    val onRemoveFolder: (String) -> Unit,
    val onOpenLocalLibrary: () -> Unit,
    val onRemoveLocalFiles: () -> Unit,
)

@Immutable
data class PlatformScanActions(
    val requestAudioPermission: () -> Unit,
    val pickFolder: (() -> Unit)?,
    val openAppSettings: (() -> Unit)? = null,
)
