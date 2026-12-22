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

import android.Manifest
import android.content.ContentResolver
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext

private const val CONTENT_SCHEME_PREFIX = "content://"

@Composable
actual fun rememberPlatformScanActions(
    onPermissionResult: (Boolean) -> Unit,
    onFolderSelect: (String) -> Unit,
): PlatformScanActions {
    val context = LocalContext.current
    val contentResolver = context.contentResolver
    val latestOnPermissionResult by rememberUpdatedState(onPermissionResult)
    val latestOnFolderSelect by rememberUpdatedState(onFolderSelect)
    val permissionLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestPermission(),
        ) { isGranted ->
            latestOnPermissionResult(isGranted)
        }
    val folderLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocumentTree(),
        ) { treeUri ->
            if (treeUri != null && contentResolver.keepReadAccess(treeUri)) {
                latestOnFolderSelect(treeUri.toString())
            }
        }
    return remember(context, permissionLauncher, folderLauncher) {
        PlatformScanActions(
            requestAudioPermission = {
                val permission =
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        Manifest.permission.READ_MEDIA_AUDIO
                    } else {
                        Manifest.permission.READ_EXTERNAL_STORAGE
                    }
                permissionLauncher.launch(permission)
            },
            pickFolder = { folderLauncher.launch(null) },
            openAppSettings = {
                val intent =
                    Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.fromParts("package", context.packageName, null),
                        )
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
            },
        )
    }
}

@Composable
actual fun rememberReleaseFolder(): (String) -> Unit {
    val contentResolver = LocalContext.current.contentResolver
    return remember(contentResolver) { { folder -> contentResolver.releaseReadAccess(folder) } }
}

private fun ContentResolver.keepReadAccess(treeUri: Uri): Boolean =
    try {
        takePersistableUriPermission(treeUri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        true
    } catch (_: SecurityException) {
        false
    }

private fun ContentResolver.releaseReadAccess(folder: String) {
    if (!folder.startsWith(CONTENT_SCHEME_PREFIX)) return
    persistedUriPermissions
        .firstOrNull { permission -> permission.uri.toString() == folder }
        ?.let { permission ->
            releasePersistableUriPermission(permission.uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
}
