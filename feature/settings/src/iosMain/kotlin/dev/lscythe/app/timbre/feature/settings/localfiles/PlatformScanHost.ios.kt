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

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState

@Composable
actual fun rememberPlatformScanActions(
    onPermissionResult: (Boolean) -> Unit,
    onFolderSelect: (String) -> Unit,
): PlatformScanActions {
    val permissionCallbackState = rememberUpdatedState(onPermissionResult)
    return remember(permissionCallbackState) {
        PlatformScanActions(
            requestAudioPermission = { permissionCallbackState.value(true) },
            pickFolder = null,
        )
    }
}

@Composable actual fun rememberReleaseFolder(): (String) -> Unit = NoFolderRelease

private val NoFolderRelease: (String) -> Unit = {}
