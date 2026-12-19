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

package dev.lscythe.app.timbre.feature.settings

import androidx.compose.runtime.Immutable
import dev.lscythe.app.timbre.core.i18n.UiText
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

@Immutable data class LastLocalScanUi(val trackCount: Int, val date: String)

@Immutable
data class LocalFilesUiState(
    val isScanning: Boolean = false,
    val isPermissionRequired: Boolean = false,
    val scanError: String? = null,
    val lastScan: LastLocalScanUi? = null,
    val folders: ImmutableList<String> = persistentListOf(),
)

sealed interface LocalFilesEffect {
    data object RequestAudioPermission : LocalFilesEffect

    data class ShowMessage(val message: UiText) : LocalFilesEffect
}

@Immutable
data class PlatformScanActions(
    val requestAudioPermission: () -> Unit,
    val pickFolder: (() -> Unit)?,
)
