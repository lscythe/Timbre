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

package dev.lscythe.app.timbre.feature.detail.playlist.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.lscythe.app.timbre.core.designsystem.component.PixelIcon
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.detail_playlist_action_add_songs
import dev.lscythe.app.timbre.core.i18n.detail_playlist_add_songs_count
import dev.lscythe.app.timbre.core.i18n.detail_playlist_add_songs_empty
import dev.lscythe.app.timbre.core.i18n.detail_playlist_add_songs_search_placeholder
import dev.lscythe.app.timbre.core.i18n.detail_playlist_already_in_playlist_subtitle
import dev.lscythe.app.timbre.core.i18n.detail_playlist_select_songs_to_add
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.resources.icons.Check
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import dev.lscythe.app.timbre.core.ui.PixelSheetDragHandle
import dev.lscythe.app.timbre.core.ui.model.TrackUi
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.collections.immutable.toImmutableList
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private val EditSheetCornerRadius = 28.dp
private val PickerListMaxHeight = 360.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AddSongsToPlaylistSheet(
    libraryTracks: ImmutableList<TrackUi>,
    existingTrackIds: ImmutableSet<TrackId>,
    onConfirmAdd: (List<TrackId>) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState =
        rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        )
    var query by rememberSaveable { mutableStateOf("") }
    var selectedIds by remember { mutableStateOf(persistentSetOf<TrackId>()) }
    val filteredTracks =
        remember(libraryTracks, query) {
            val trimmed = query.trim()
            if (trimmed.isEmpty()) {
                libraryTracks
            } else {
                libraryTracks
                    .filter { track ->
                        track.title.contains(trimmed, ignoreCase = true) ||
                            track.artistDisplayName.contains(trimmed, ignoreCase = true)
                    }
                    .toImmutableList()
            }
        }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape =
            RoundedCornerShape(topStart = EditSheetCornerRadius, topEnd = EditSheetCornerRadius),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        dragHandle = { PixelSheetDragHandle() },
    ) {
        Column(
            modifier =
                Modifier.fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(I18nRes.string.detail_playlist_action_add_songs),
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                placeholder = {
                    Text(
                        stringResource(I18nRes.string.detail_playlist_add_songs_search_placeholder),
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            )
            AddSongsPickerList(
                tracks = filteredTracks,
                existingTrackIds = existingTrackIds,
                selectedIds = selectedIds,
                onToggleSelect = { id ->
                    selectedIds =
                        if (id in selectedIds) selectedIds.removing(id) else selectedIds.adding(id)
                },
            )
            AddSongsConfirmButton(
                selectedCount = selectedIds.size,
                onClick = {
                    onConfirmAdd(selectedIds.toList())
                    onDismiss()
                },
            )
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun AddSongsPickerList(
    tracks: ImmutableList<TrackUi>,
    existingTrackIds: ImmutableSet<TrackId>,
    selectedIds: ImmutableSet<TrackId>,
    onToggleSelect: (TrackId) -> Unit,
) {
    if (tracks.isEmpty()) {
        Text(
            text = stringResource(I18nRes.string.detail_playlist_add_songs_empty),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 16.dp),
        )
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxWidth().heightIn(max = PickerListMaxHeight),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        items(items = tracks, key = { track -> track.id.value }) { track ->
            val isAlreadyAdded = track.id in existingTrackIds
            val isSelected = isAlreadyAdded || track.id in selectedIds
            AddSongPickerRow(
                track = track,
                isAlreadyAdded = isAlreadyAdded,
                isSelected = isSelected,
                onClick = { if (!isAlreadyAdded) onToggleSelect(track.id) },
            )
        }
    }
}

@Composable
private fun AddSongPickerRow(
    track: TrackUi,
    isAlreadyAdded: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val subtitle =
        if (isAlreadyAdded) {
            stringResource(
                I18nRes.string.detail_playlist_already_in_playlist_subtitle,
                track.artistDisplayName,
            )
        } else {
            track.artistDisplayName
        }

    Row(
        modifier =
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable(enabled = !isAlreadyAdded, role = Role.Checkbox, onClick = onClick)
                .padding(horizontal = 6.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        AddSongSelectionBadge(isAlreadyAdded = isAlreadyAdded, isSelected = isSelected)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = track.title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = track.formattedDuration,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun AddSongSelectionBadge(
    isAlreadyAdded: Boolean,
    isSelected: Boolean,
) {
    val containerColor =
        when {
            isAlreadyAdded -> MaterialTheme.colorScheme.surfaceContainerHigh
            isSelected -> MaterialTheme.colorScheme.primary
            else -> Color.Transparent
        }
    val checkTint = if (isAlreadyAdded) MaterialTheme.colorScheme.onSurfaceVariant else Color.White

    Surface(
        shape = CircleShape,
        color = containerColor,
        border = if (isSelected) null else BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.size(24.dp),
    ) {
        if (isSelected) {
            Box(contentAlignment = Alignment.Center) {
                PixelIcon(
                    imageVector = TimbreIcons.Check,
                    contentDescription = null,
                    tint = checkTint,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}

@Composable
private fun AddSongsConfirmButton(
    selectedCount: Int,
    onClick: () -> Unit,
) {
    val label =
        if (selectedCount == 0) {
            stringResource(I18nRes.string.detail_playlist_select_songs_to_add)
        } else {
            pluralStringResource(
                I18nRes.plurals.detail_playlist_add_songs_count,
                selectedCount,
                selectedCount,
            )
        }
    Button(
        onClick = onClick,
        enabled = selectedCount > 0,
        shape = CircleShape,
        colors =
            ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.onSurface,
                contentColor = MaterialTheme.colorScheme.surface,
            ),
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
        )
    }
}
