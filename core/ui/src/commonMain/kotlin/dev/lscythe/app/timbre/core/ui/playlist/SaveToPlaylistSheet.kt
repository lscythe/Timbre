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

package dev.lscythe.app.timbre.core.ui.playlist

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.designsystem.component.PixelIcon
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.common_cd_already_in_playlist
import dev.lscythe.app.timbre.core.i18n.common_cd_clear_search
import dev.lscythe.app.timbre.core.i18n.common_cd_selected
import dev.lscythe.app.timbre.core.i18n.common_playlist_already_has_song
import dev.lscythe.app.timbre.core.i18n.common_playlist_create_new_subtitle
import dev.lscythe.app.timbre.core.i18n.common_playlist_create_new_title
import dev.lscythe.app.timbre.core.i18n.common_playlist_empty_search
import dev.lscythe.app.timbre.core.i18n.common_playlist_pick_cta
import dev.lscythe.app.timbre.core.i18n.common_playlist_recent_first
import dev.lscythe.app.timbre.core.i18n.common_playlist_save_eyebrow
import dev.lscythe.app.timbre.core.i18n.common_playlist_save_to_count
import dev.lscythe.app.timbre.core.i18n.common_playlist_search_placeholder
import dev.lscythe.app.timbre.core.i18n.common_song_count
import dev.lscythe.app.timbre.core.model.PlaylistId
import dev.lscythe.app.timbre.core.resources.icons.Check
import dev.lscythe.app.timbre.core.resources.icons.Close
import dev.lscythe.app.timbre.core.resources.icons.Plus
import dev.lscythe.app.timbre.core.resources.icons.Search
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import dev.lscythe.app.timbre.core.ui.PixelSheetDragHandle
import dev.lscythe.app.timbre.core.ui.PlaylistCoverArtwork
import dev.lscythe.app.timbre.core.ui.SheetCloseButton
import dev.lscythe.app.timbre.core.ui.TimbreArtwork
import dev.lscythe.app.timbre.core.ui.model.PlaylistUi
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableSet
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private const val HEADER_ARTWORK_DECODE_PX = 144
private const val PLAYLIST_ROW_DECODE_PX = 144
private const val ALREADY_INCLUDED_BADGE_ALPHA = 0.65f
private val SheetTopCorner = 28.dp
private val HeaderArtworkSize = 52.dp
private val HeaderArtworkCorner = 14.dp
private val SearchBarHeight = 46.dp
private val SearchIconSize = 18.dp
private val NewPlaylistCardCorner = 22.dp
private val NewPlaylistBadgeSize = 46.dp
private val NewPlaylistBadgeCorner = 14.dp
private val PlaylistCoverSize = 48.dp
private val AlreadyIncludedCardCorner = 20.dp
private val SelectionBadgeSize = 28.dp
private val AlreadyCheckCorner = 8.dp
private val MaxPlaylistListHeight = 360.dp

@Immutable
data class SaveToPlaylistTargetUi(
    val title: String,
    val subtitle: String,
    val artworkUri: String?,
    val glyphSeed: String,
    val eyebrow: String? = null,
    val alreadyIncludedLabel: String? = null,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SaveToPlaylistSheet(
    target: SaveToPlaylistTargetUi,
    playlists: ImmutableList<PlaylistUi>,
    onDismiss: () -> Unit,
    onCreateNewPlaylist: () -> Unit,
    onSaveToPlaylists: (ImmutableList<PlaylistId>) -> Unit,
    modifier: Modifier = Modifier,
    alreadyContainsPlaylistIds: ImmutableSet<PlaylistId> = persistentSetOf(),
) {
    val searchState = rememberTextFieldState()
    val searchQuery = searchState.text.toString()
    var selectedIds by remember { mutableStateOf<ImmutableSet<PlaylistId>>(persistentSetOf()) }
    val filteredPlaylists =
        remember(playlists, searchQuery) {
            val trimmed = searchQuery.trim()
            if (trimmed.isEmpty()) {
                playlists
            } else {
                playlists
                    .filter { playlist -> playlist.name.contains(trimmed, ignoreCase = true) }
                    .toImmutableList()
            }
        }
    val sheetState =
        rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(topStart = SheetTopCorner, topEnd = SheetTopCorner),
        dragHandle = { PixelSheetDragHandle() },
        modifier = modifier,
    ) {
        SaveToPlaylistSheetBody(
            target = target,
            searchState = searchState,
            playlists = filteredPlaylists,
            alreadyContainsIds = alreadyContainsPlaylistIds,
            selectedIds = selectedIds,
            onCreateNewPlaylist = onCreateNewPlaylist,
            onTogglePlaylist = { id ->
                selectedIds =
                    if (id in selectedIds) {
                        (selectedIds - id).toImmutableSet()
                    } else {
                        (selectedIds + id).toImmutableSet()
                    }
            },
            onCancel = onDismiss,
            onConfirm = { onSaveToPlaylists(selectedIds.toImmutableList()) },
        )
    }
}

@Composable
private fun SaveToPlaylistSheetBody(
    target: SaveToPlaylistTargetUi,
    searchState: TextFieldState,
    playlists: ImmutableList<PlaylistUi>,
    alreadyContainsIds: ImmutableSet<PlaylistId>,
    selectedIds: ImmutableSet<PlaylistId>,
    onCreateNewPlaylist: () -> Unit,
    onTogglePlaylist: (PlaylistId) -> Unit,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
) {
    val primaryLabel =
        if (selectedIds.isEmpty()) {
            stringResource(I18nRes.string.common_playlist_pick_cta)
        } else {
            pluralStringResource(
                I18nRes.plurals.common_playlist_save_to_count,
                selectedIds.size,
                selectedIds.size,
            )
        }
    val alreadyIncludedLabel =
        target.alreadyIncludedLabel
            ?: stringResource(I18nRes.string.common_playlist_already_has_song)
    Column(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            SaveToPlaylistHeader(target = target, onClose = onCancel)
            SaveToPlaylistSearchBar(searchState = searchState)
            NewPlaylistDashedCard(onClick = onCreateNewPlaylist)
            Text(
                text = stringResource(I18nRes.string.common_playlist_recent_first),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        SaveToPlaylistList(
            playlists = playlists,
            alreadyContainsIds = alreadyContainsIds,
            selectedIds = selectedIds,
            alreadyIncludedLabel = alreadyIncludedLabel,
            onTogglePlaylist = onTogglePlaylist,
        )
        PlaylistSheetActionFooter(
            primaryLabel = primaryLabel,
            isPrimaryEnabled = selectedIds.isNotEmpty(),
            useAccentPrimaryFill = true,
            onConfirm = onConfirm,
        )
    }
}

@Composable
private fun SaveToPlaylistList(
    playlists: ImmutableList<PlaylistUi>,
    alreadyContainsIds: ImmutableSet<PlaylistId>,
    selectedIds: ImmutableSet<PlaylistId>,
    alreadyIncludedLabel: String,
    onTogglePlaylist: (PlaylistId) -> Unit,
) {
    if (playlists.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(I18nRes.string.common_playlist_empty_search),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxWidth().heightIn(max = MaxPlaylistListHeight),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        items(items = playlists, key = { playlist -> playlist.id.value }) { playlist ->
            SaveToPlaylistRow(
                playlist = playlist,
                isAlreadyIncluded = playlist.id in alreadyContainsIds,
                isSelected = playlist.id in selectedIds,
                alreadyIncludedLabel = alreadyIncludedLabel,
                onToggle = { onTogglePlaylist(playlist.id) },
            )
        }
    }
}

@Composable
private fun SaveToPlaylistHeader(target: SaveToPlaylistTargetUi, onClose: () -> Unit) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TimbreArtwork(
            artworkUri = target.artworkUri,
            contentDescription = target.title,
            decodeSizePx = HEADER_ARTWORK_DECODE_PX,
            glyphSeed = target.glyphSeed,
            shapeOverride = RoundedCornerShape(HeaderArtworkCorner),
            modifier = Modifier.size(HeaderArtworkSize),
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text =
                    target.eyebrow ?: stringResource(I18nRes.string.common_playlist_save_eyebrow),
                style = MaterialTheme.typography.labelSmall,
                letterSpacing = 1.4.sp,
                color = colorScheme.onSurfaceVariant,
            )
            Text(
                text = target.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (target.subtitle.isNotBlank()) {
                Text(
                    text = target.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        SheetCloseButton(onClick = onClose)
    }
}

@Composable
private fun SaveToPlaylistSearchBar(searchState: TextFieldState) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier =
            Modifier.fillMaxWidth()
                .height(SearchBarHeight)
                .clip(CircleShape)
                .background(colorScheme.surfaceContainer)
                .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PixelIcon(
            imageVector = TimbreIcons.Search,
            contentDescription = null,
            tint = colorScheme.onSurfaceVariant,
            modifier = Modifier.size(SearchIconSize),
        )
        BasicTextField(
            state = searchState,
            lineLimits = TextFieldLineLimits.SingleLine,
            textStyle = MaterialTheme.typography.bodyMedium.copy(color = colorScheme.onSurface),
            cursorBrush = SolidColor(colorScheme.primary),
            modifier = Modifier.weight(1f),
            decorator = { innerTextField ->
                Box(modifier = Modifier.fillMaxWidth()) {
                    if (searchState.text.isEmpty()) {
                        Text(
                            text =
                                stringResource(I18nRes.string.common_playlist_search_placeholder),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onSurfaceVariant,
                        )
                    }
                    innerTextField()
                }
            },
        )
        if (searchState.text.isNotEmpty()) {
            PixelIcon(
                imageVector = TimbreIcons.Close,
                contentDescription = stringResource(I18nRes.string.common_cd_clear_search),
                tint = colorScheme.onSurfaceVariant,
                modifier =
                    Modifier.size(SearchIconSize).clip(CircleShape).clickable(role = Role.Button) {
                        searchState.clearText()
                    },
            )
        }
    }
}

@Composable
private fun NewPlaylistDashedCard(onClick: () -> Unit) {
    val colorScheme = MaterialTheme.colorScheme
    val dashColor = colorScheme.outline
    Row(
        modifier =
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(NewPlaylistCardCorner))
                .drawBehind {
                    val strokePx = 1.2.dp.toPx()
                    val radiusPx = NewPlaylistCardCorner.toPx()
                    drawRoundRect(
                        color = dashColor,
                        cornerRadius = CornerRadius(radiusPx, radiusPx),
                        style =
                            Stroke(
                                width = strokePx,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f),
                            ),
                    )
                }
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier =
                Modifier.size(NewPlaylistBadgeSize)
                    .clip(RoundedCornerShape(NewPlaylistBadgeCorner))
                    .background(colorScheme.primary),
            contentAlignment = Alignment.Center,
        ) {
            PixelIcon(
                imageVector = TimbreIcons.Plus,
                contentDescription = null,
                tint = colorScheme.onPrimary,
                modifier = Modifier.size(20.dp),
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = stringResource(I18nRes.string.common_playlist_create_new_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = colorScheme.onSurface,
            )
            Text(
                text = stringResource(I18nRes.string.common_playlist_create_new_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SaveToPlaylistRow(
    playlist: PlaylistUi,
    isAlreadyIncluded: Boolean,
    isSelected: Boolean,
    alreadyIncludedLabel: String,
    onToggle: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val rowBackground = if (isAlreadyIncluded) playlistFormCardColor() else Color.Transparent
    val subtitleText =
        if (isAlreadyIncluded) {
            alreadyIncludedLabel
        } else {
            pluralStringResource(
                I18nRes.plurals.common_song_count,
                playlist.songCount,
                playlist.songCount,
            )
        }
    val subtitleColor = if (isAlreadyIncluded) colorScheme.primary else colorScheme.onSurfaceVariant

    Row(
        modifier =
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(AlreadyIncludedCardCorner))
                .background(rowBackground)
                .clickable(enabled = !isAlreadyIncluded, role = Role.Checkbox, onClick = onToggle)
                .padding(horizontal = 10.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PlaylistCoverArtwork(
            playlistName = playlist.name,
            artworkUri = playlist.artworkUri,
            decodeSizePx = PLAYLIST_ROW_DECODE_PX,
            modifier = Modifier.size(PlaylistCoverSize),
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = playlist.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitleText,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = if (isAlreadyIncluded) FontWeight.Medium else FontWeight.Normal,
                color = subtitleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        SaveToPlaylistSelectionBadge(
            isAlreadyIncluded = isAlreadyIncluded,
            isSelected = isSelected,
        )
    }
}

@Composable
private fun SaveToPlaylistSelectionBadge(
    isAlreadyIncluded: Boolean,
    isSelected: Boolean,
) {
    val colorScheme = MaterialTheme.colorScheme
    when {
        isAlreadyIncluded -> {
            Box(
                modifier =
                    Modifier.size(SelectionBadgeSize)
                        .clip(RoundedCornerShape(AlreadyCheckCorner))
                        .background(
                            colorScheme.onSurfaceVariant.copy(alpha = ALREADY_INCLUDED_BADGE_ALPHA),
                        ),
                contentAlignment = Alignment.Center,
            ) {
                PixelIcon(
                    imageVector = TimbreIcons.Check,
                    contentDescription =
                        stringResource(I18nRes.string.common_cd_already_in_playlist),
                    tint = Color.White,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        isSelected -> {
            Box(
                modifier =
                    Modifier.size(SelectionBadgeSize)
                        .clip(CircleShape)
                        .background(colorScheme.primary),
                contentAlignment = Alignment.Center,
            ) {
                PixelIcon(
                    imageVector = TimbreIcons.Check,
                    contentDescription = stringResource(I18nRes.string.common_cd_selected),
                    tint = colorScheme.onPrimary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        else -> {
            Box(
                modifier =
                    Modifier.size(SelectionBadgeSize)
                        .clip(CircleShape)
                        .border(1.5.dp, colorScheme.outline, CircleShape),
            )
        }
    }
}
