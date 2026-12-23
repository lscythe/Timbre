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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.lscythe.app.timbre.core.designsystem.component.PixelIcon
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.library_empty_add_source
import dev.lscythe.app.timbre.core.i18n.library_empty_no_device_files
import dev.lscythe.app.timbre.core.i18n.library_empty_no_device_playlists
import dev.lscythe.app.timbre.core.i18n.library_empty_no_downloads
import dev.lscythe.app.timbre.core.i18n.library_empty_no_matches
import dev.lscythe.app.timbre.core.i18n.library_empty_nothing_from_source
import dev.lscythe.app.timbre.core.i18n.library_empty_nothing_saved_body
import dev.lscythe.app.timbre.core.i18n.library_empty_nothing_saved_title
import dev.lscythe.app.timbre.core.i18n.library_empty_podcasts
import dev.lscythe.app.timbre.core.i18n.library_empty_scan_device
import dev.lscythe.app.timbre.core.resources.icons.Mic
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import dev.lscythe.app.timbre.feature.library.LibraryEmptyState
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun LibraryEmptyContent(
    emptyState: LibraryEmptyState,
    hasTracksInAnySource: Boolean,
    onAddSource: () -> Unit,
    onScanDevice: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
    ) {
        if (emptyState == LibraryEmptyState.PODCASTS) {
            PixelIcon(
                imageVector = TimbreIcons.Mic,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(32.dp),
            )
        }
        Text(
            text = stringResource(emptyState.titleRes()),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        if (emptyState == LibraryEmptyState.NOTHING_SAVED) {
            Text(
                text = stringResource(I18nRes.string.library_empty_nothing_saved_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        if (emptyState == LibraryEmptyState.NOTHING_SAVED && !hasTracksInAnySource) {
            EmptyActionButton(
                label = stringResource(I18nRes.string.library_empty_add_source),
                onClick = onAddSource,
            )
        }
        if (emptyState == LibraryEmptyState.NO_DEVICE_FILES) {
            EmptyActionButton(
                label = stringResource(I18nRes.string.library_empty_scan_device),
                onClick = onScanDevice,
            )
        }
    }
}

@Composable
private fun EmptyActionButton(label: String, onClick: () -> Unit) {
    Button(onClick = onClick, shape = CircleShape) { Text(label) }
}

private fun LibraryEmptyState.titleRes(): StringResource =
    when (this) {
        LibraryEmptyState.NOTHING_SAVED -> I18nRes.string.library_empty_nothing_saved_title
        LibraryEmptyState.NO_MATCHES -> I18nRes.string.library_empty_no_matches
        LibraryEmptyState.NOTHING_FROM_SOURCE -> I18nRes.string.library_empty_nothing_from_source
        LibraryEmptyState.PODCASTS -> I18nRes.string.library_empty_podcasts
        LibraryEmptyState.NO_DOWNLOADS -> I18nRes.string.library_empty_no_downloads
        LibraryEmptyState.NO_DEVICE_FILES -> I18nRes.string.library_empty_no_device_files
        LibraryEmptyState.NO_DEVICE_PLAYLISTS -> I18nRes.string.library_empty_no_device_playlists
    }
