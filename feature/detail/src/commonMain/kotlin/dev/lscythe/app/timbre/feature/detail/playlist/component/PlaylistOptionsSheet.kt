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

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import dev.lscythe.app.timbre.core.designsystem.component.TimbreOptionRow
import dev.lscythe.app.timbre.core.resources.icons.AddToQueue
import dev.lscythe.app.timbre.core.resources.icons.Filter
import dev.lscythe.app.timbre.core.resources.icons.PlayNext
import dev.lscythe.app.timbre.core.resources.icons.Radio
import dev.lscythe.app.timbre.core.resources.icons.Share
import dev.lscythe.app.timbre.core.resources.icons.Shuffle
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import dev.lscythe.app.timbre.core.resources.icons.Trash
import dev.lscythe.app.timbre.core.ui.PlaylistCoverArtwork
import dev.lscythe.app.timbre.core.ui.TimbreOptionsSheet
import dev.lscythe.app.timbre.core.ui.TimbreOptionsSheetSummary
import dev.lscythe.app.timbre.feature.detail.playlist.PlaylistDetailAction
import dev.lscythe.app.timbre.feature.detail.playlist.PlaylistDetailUiState

private const val PLAYLIST_SUMMARY_DECODE_PX = 128
private val PlaylistSummaryCoverSize = 48.dp

private data class PlaylistOptionItem(
    val icon: ImageVector,
    val label: String,
    val trailingBadge: String? = null,
    val isAccentIcon: Boolean = false,
    val onSelect: () -> Unit,
)

@Composable
internal fun PlaylistOptionsBottomSheet(
    uiState: PlaylistDetailUiState,
    onAction: (PlaylistDetailAction) -> Unit,
    onDismiss: () -> Unit,
) {
    val options =
        buildPlaylistOptionItems(
            sortLabel = uiState.sortOrder.label,
            onAction = onAction,
        )
    TimbreOptionsSheet(
        title = uiState.name.uppercase(),
        onDismiss = onDismiss,
        summary = {
            TimbreOptionsSheetSummary(
                title = uiState.name,
                subtitle = uiState.collapsedSubtitle,
                artwork = {
                    PlaylistCoverArtwork(
                        playlistName = uiState.name,
                        artworkUri = uiState.artworkUri,
                        decodeSizePx = PLAYLIST_SUMMARY_DECODE_PX,
                        modifier = Modifier.size(PlaylistSummaryCoverSize),
                    )
                },
            )
        },
    ) {
        options.forEach { item ->
            TimbreOptionRow(
                icon = item.icon,
                label = item.label,
                trailingText = item.trailingBadge,
                isAccentIcon = item.isAccentIcon,
                onClick = {
                    onDismiss()
                    item.onSelect()
                },
            )
        }
    }
}

private fun buildPlaylistOptionItems(
    sortLabel: String,
    onAction: (PlaylistDetailAction) -> Unit,
): List<PlaylistOptionItem> =
    buildPlaylistPlaybackOptions(sortLabel, onAction) + buildPlaylistManageOptions(onAction)

private fun buildPlaylistPlaybackOptions(
    sortLabel: String,
    onAction: (PlaylistDetailAction) -> Unit,
): List<PlaylistOptionItem> =
    listOf(
        PlaylistOptionItem(
            icon = TimbreIcons.Shuffle,
            label = "Shuffle play",
            onSelect = { onAction(PlaylistDetailAction.ShuffleAll) },
        ),
        PlaylistOptionItem(
            icon = TimbreIcons.Filter,
            label = "Sort",
            trailingBadge = sortLabel,
            onSelect = { onAction(PlaylistDetailAction.CycleSortOrder) },
        ),
        PlaylistOptionItem(
            icon = TimbreIcons.Radio,
            label = "Start mix",
            trailingBadge = "FROM THESE SONGS",
            isAccentIcon = true,
            onSelect = { onAction(PlaylistDetailAction.StartMix) },
        ),
        PlaylistOptionItem(
            icon = TimbreIcons.PlayNext,
            label = "Play next",
            onSelect = { onAction(PlaylistDetailAction.PlayNext) },
        ),
        PlaylistOptionItem(
            icon = TimbreIcons.AddToQueue,
            label = "Add to queue",
            onSelect = { onAction(PlaylistDetailAction.AddToQueue) },
        ),
    )

private fun buildPlaylistManageOptions(
    onAction: (PlaylistDetailAction) -> Unit,
): List<PlaylistOptionItem> =
    listOf(
        PlaylistOptionItem(
            icon = TimbreIcons.Share,
            label = "Share",
            onSelect = { onAction(PlaylistDetailAction.SharePlaylist) },
        ),
        PlaylistOptionItem(
            icon = TimbreIcons.Trash,
            label = "Delete playlist",
            isAccentIcon = true,
            onSelect = { onAction(PlaylistDetailAction.DeletePlaylist) },
        ),
    )
