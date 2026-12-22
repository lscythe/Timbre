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
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.settings_local_files_dialog_select_folder
import javax.swing.JFileChooser
import javax.swing.SwingUtilities
import org.jetbrains.compose.resources.stringResource

@Composable
actual fun rememberPlatformScanActions(
    onPermissionResult: (Boolean) -> Unit,
    onFolderSelect: (String) -> Unit,
): PlatformScanActions {
    val permissionCallbackState = rememberUpdatedState(onPermissionResult)
    val folderCallbackState = rememberUpdatedState(onFolderSelect)
    val dialogTitleState =
        rememberUpdatedState(
            stringResource(I18nRes.string.settings_local_files_dialog_select_folder),
        )
    return remember(permissionCallbackState, folderCallbackState, dialogTitleState) {
        PlatformScanActions(
            requestAudioPermission = { permissionCallbackState.value(true) },
            pickFolder = {
                val chooserTitle = dialogTitleState.value
                SwingUtilities.invokeLater {
                    val chooser =
                        JFileChooser().apply {
                            dialogTitle = chooserTitle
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

@Composable actual fun rememberReleaseFolder(): (String) -> Unit = NoFolderRelease

private val NoFolderRelease: (String) -> Unit = {}
