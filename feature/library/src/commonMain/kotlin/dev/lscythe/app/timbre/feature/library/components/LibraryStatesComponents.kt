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

package dev.lscythe.app.timbre.feature.library.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.ImmutableList

private const val FOLDER_CONTENT_TYPE = "folder"
internal const val ADD_FOLDER_LABEL = "Add folder"
internal const val SCAN_LIBRARY_LABEL = "Scan library"
internal const val SCANNING_LABEL = "Scanning"
private val FoldersHorizontalPadding = 16.dp

@Composable
internal fun LibraryFoldersRow(
    folders: ImmutableList<String>,
    onRemoveFolder: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = FoldersHorizontalPadding, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(
            items = folders,
            key = { path -> path },
            contentType = { FOLDER_CONTENT_TYPE },
        ) { path ->
            InputChip(
                selected = false,
                onClick = { onRemoveFolder(path) },
                label = { Text(text = "${folderDisplayName(path)} ×", maxLines = 1) },
            )
        }
    }
}

@Composable
internal fun LibraryPermissionState(
    onGrantPermission: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
    ) {
        Text(
            text = "Audio access needed",
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        Text(
            text = "Allow Timbre to read audio files on this device so it can index your library.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Button(onClick = onGrantPermission, shape = CircleShape) {
            Text("Grant permission")
        }
    }
}

@Composable
internal fun LibraryEmptyState(
    isScanning: Boolean,
    scanError: String?,
    onRequestScan: () -> Unit,
    onPickFolder: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
    ) {
        Text(
            text = "Your library is empty",
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        Text(
            text =
                scanError
                    ?: if (onPickFolder != null) {
                        "Choose a music folder or scan your default Music directory."
                    } else {
                        "Scan your device to index local audio files into Timbre."
                    },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (onPickFolder != null) {
                OutlinedButton(onClick = onPickFolder, shape = CircleShape) {
                    Text(ADD_FOLDER_LABEL)
                }
            }
            Button(
                onClick = onRequestScan,
                enabled = !isScanning,
                shape = CircleShape,
            ) {
                Text(if (isScanning) SCANNING_LABEL else SCAN_LIBRARY_LABEL)
            }
        }
    }
}

private fun folderDisplayName(path: String): String =
    path.trimEnd('/', '\\').substringAfterLast('/').substringAfterLast('\\').ifBlank { path }
