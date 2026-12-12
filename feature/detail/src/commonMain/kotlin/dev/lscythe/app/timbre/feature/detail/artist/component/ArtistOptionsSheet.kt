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

package dev.lscythe.app.timbre.feature.detail.artist.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import dev.lscythe.app.timbre.core.designsystem.component.TimbreOptionRow
import dev.lscythe.app.timbre.core.designsystem.shape.ExpressiveShapeRole
import dev.lscythe.app.timbre.core.resources.icons.Bookmark
import dev.lscythe.app.timbre.core.resources.icons.Map
import dev.lscythe.app.timbre.core.resources.icons.Radio
import dev.lscythe.app.timbre.core.resources.icons.Share
import dev.lscythe.app.timbre.core.resources.icons.Shuffle
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import dev.lscythe.app.timbre.core.resources.icons.UserX
import dev.lscythe.app.timbre.core.ui.TimbreOptionsSheet
import dev.lscythe.app.timbre.core.ui.TimbreOptionsSheetSummary
import dev.lscythe.app.timbre.feature.detail.artist.ArtistDetailAction
import dev.lscythe.app.timbre.feature.detail.artist.ArtistDetailUiState
import dev.lscythe.app.timbre.feature.detail.common.component.ExpressiveSummaryArtwork

private data class ArtistOptionItem(
    val icon: ImageVector,
    val label: String,
    val trailingBadge: String? = null,
    val isAccentIcon: Boolean = false,
    val action: ArtistDetailAction,
)

@Composable
internal fun ArtistOptionsBottomSheet(
    uiState: ArtistDetailUiState,
    onAction: (ArtistDetailAction) -> Unit,
    onDismiss: () -> Unit,
) {
    TimbreOptionsSheet(
        title = "OPTIONS",
        onDismiss = onDismiss,
        summary = {
            TimbreOptionsSheetSummary(
                title = uiState.artistName,
                subtitle = uiState.collapsedSubtitle,
                artwork = {
                    ExpressiveSummaryArtwork(
                        seed = uiState.artistName,
                        role = ExpressiveShapeRole.ARTIST,
                        artworkUri = uiState.artworkUri,
                    )
                },
            )
        },
    ) {
        ArtistOptionItems.forEach { item ->
            TimbreOptionRow(
                icon = item.icon,
                label = item.label,
                trailingText = item.trailingBadge,
                isAccentIcon = item.isAccentIcon,
                onClick = {
                    onDismiss()
                    onAction(item.action)
                },
            )
        }
    }
}

private val ArtistOptionItems: List<ArtistOptionItem> =
    listOf(
        ArtistOptionItem(
            icon = TimbreIcons.Shuffle,
            label = "Shuffle play",
            action = ArtistDetailAction.ShuffleAll,
        ),
        ArtistOptionItem(
            icon = TimbreIcons.Radio,
            label = "Start artist mix",
            trailingBadge = "RADIO",
            isAccentIcon = true,
            action = ArtistDetailAction.StartArtistMix,
        ),
        ArtistOptionItem(
            icon = TimbreIcons.Map,
            label = "View on Genre Map",
            action = ArtistDetailAction.OpenGenreMap,
        ),
        ArtistOptionItem(
            icon = TimbreIcons.Share,
            label = "Share",
            action = ArtistDetailAction.ShareArtist,
        ),
        ArtistOptionItem(
            icon = TimbreIcons.Bookmark,
            label = "Pin to speed dial",
            action = ArtistDetailAction.PinToSpeedDial,
        ),
        ArtistOptionItem(
            icon = TimbreIcons.UserX,
            label = "Don't play this artist",
            isAccentIcon = true,
            action = ArtistDetailAction.DontPlayArtist,
        ),
    )
