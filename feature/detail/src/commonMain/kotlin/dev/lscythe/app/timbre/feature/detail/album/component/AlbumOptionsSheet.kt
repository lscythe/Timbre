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

package dev.lscythe.app.timbre.feature.detail.album.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import dev.lscythe.app.timbre.core.designsystem.component.TimbreOptionRow
import dev.lscythe.app.timbre.core.designsystem.shape.ExpressiveShapeRole
import dev.lscythe.app.timbre.core.resources.icons.AddToQueue
import dev.lscythe.app.timbre.core.resources.icons.Artist
import dev.lscythe.app.timbre.core.resources.icons.FolderPlus
import dev.lscythe.app.timbre.core.resources.icons.InfoBox
import dev.lscythe.app.timbre.core.resources.icons.PlayNext
import dev.lscythe.app.timbre.core.resources.icons.Radio
import dev.lscythe.app.timbre.core.resources.icons.Share
import dev.lscythe.app.timbre.core.resources.icons.Shuffle
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import dev.lscythe.app.timbre.core.ui.TimbreOptionsSheet
import dev.lscythe.app.timbre.core.ui.TimbreOptionsSheetSummary
import dev.lscythe.app.timbre.feature.detail.album.AlbumDetailAction
import dev.lscythe.app.timbre.feature.detail.album.AlbumDetailUiState
import dev.lscythe.app.timbre.feature.detail.common.component.ExpressiveSummaryArtwork

private data class AlbumOptionItem(
    val icon: ImageVector,
    val label: String,
    val trailingBadge: String? = null,
    val isAccentIcon: Boolean = false,
    val onSelect: () -> Unit,
)

@Composable
internal fun AlbumOptionsBottomSheet(
    uiState: AlbumDetailUiState,
    onAction: (AlbumDetailAction) -> Unit,
    onOpenArtist: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    val options =
        buildAlbumOptionItems(
            artistName = uiState.artistName,
            onAction = onAction,
            onOpenArtist = onOpenArtist,
        )
    TimbreOptionsSheet(
        title = uiState.title.uppercase(),
        onDismiss = onDismiss,
        summary = {
            TimbreOptionsSheetSummary(
                title = uiState.title,
                subtitle = uiState.collapsedSubtitle,
                artwork = {
                    ExpressiveSummaryArtwork(
                        seed = uiState.title,
                        role = ExpressiveShapeRole.ALBUM,
                        artworkUri = uiState.artworkUri,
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

private fun buildAlbumOptionItems(
    artistName: String,
    onAction: (AlbumDetailAction) -> Unit,
    onOpenArtist: (() -> Unit)?,
): List<AlbumOptionItem> =
    buildAlbumPlaybackOptionItems(onAction) +
        buildAlbumLibraryOptionItems(artistName, onAction, onOpenArtist)

private fun buildAlbumPlaybackOptionItems(
    onAction: (AlbumDetailAction) -> Unit,
): List<AlbumOptionItem> =
    listOf(
        AlbumOptionItem(
            icon = TimbreIcons.Shuffle,
            label = "Shuffle play",
            onSelect = { onAction(AlbumDetailAction.ShuffleAll) },
        ),
        AlbumOptionItem(
            icon = TimbreIcons.Radio,
            label = "Start mix",
            trailingBadge = "FROM THIS ALBUM",
            isAccentIcon = true,
            onSelect = { onAction(AlbumDetailAction.StartAlbumMix) },
        ),
        AlbumOptionItem(
            icon = TimbreIcons.PlayNext,
            label = "Play next",
            onSelect = { onAction(AlbumDetailAction.PlayNext) },
        ),
        AlbumOptionItem(
            icon = TimbreIcons.AddToQueue,
            label = "Add to queue",
            onSelect = { onAction(AlbumDetailAction.AddToQueue) },
        ),
    )

private fun buildAlbumLibraryOptionItems(
    artistName: String,
    onAction: (AlbumDetailAction) -> Unit,
    onOpenArtist: (() -> Unit)?,
): List<AlbumOptionItem> = buildList {
    add(
        AlbumOptionItem(
            icon = TimbreIcons.FolderPlus,
            label = "Add to playlist",
            onSelect = { onAction(AlbumDetailAction.AddToPlaylist) },
        ),
    )
    add(
        AlbumOptionItem(
            icon = TimbreIcons.Share,
            label = "Share",
            onSelect = { onAction(AlbumDetailAction.ShareAlbum) },
        ),
    )
    add(
        AlbumOptionItem(
            icon = TimbreIcons.InfoBox,
            label = "View credits",
            onSelect = { onAction(AlbumDetailAction.ViewCredits) },
        ),
    )
    if (onOpenArtist != null && artistName.isNotBlank()) {
        add(
            AlbumOptionItem(
                icon = TimbreIcons.Artist,
                label = "Go to artist",
                trailingBadge = artistName.uppercase(),
                onSelect = onOpenArtist,
            ),
        )
    }
}
