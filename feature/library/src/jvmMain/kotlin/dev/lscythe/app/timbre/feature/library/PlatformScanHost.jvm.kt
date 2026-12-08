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

package dev.lscythe.app.timbre.feature.library

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import javax.swing.JFileChooser
import javax.swing.SwingUtilities

@Composable
actual fun rememberPlatformScanActions(
    onPermissionResult: (Boolean) -> Unit,
    onFolderSelect: (String) -> Unit,
): PlatformScanActions {
    val permissionCallbackState = rememberUpdatedState(onPermissionResult)
    val folderCallbackState = rememberUpdatedState(onFolderSelect)
    return remember(permissionCallbackState, folderCallbackState) {
        PlatformScanActions(
            requestAudioPermission = { permissionCallbackState.value(true) },
            pickFolder = {
                SwingUtilities.invokeLater {
                    val chooser =
                        JFileChooser().apply {
                            dialogTitle = "Select Music Folder"
                            fileSelectionMode = JFileChooser.DIRECTORIES_ONLY
                            isAcceptAllFileFilterUsed = false
                        }
                    val result = chooser.showOpenDialog(null)
                    if (result == JFileChooser.APPROVE_OPTION) {
                        val selectedPath = chooser.selectedFile?.absolutePath
                        if (!selectedPath.isNullOrBlank()) {
                            folderCallbackState.value(selectedPath)
                        }
                    }
                }
            },
        )
    }
}
