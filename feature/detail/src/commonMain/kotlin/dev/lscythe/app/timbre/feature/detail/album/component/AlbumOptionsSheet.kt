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
import dev.lscythe.app.timbre.core.designsystem.component.sheet.TimbreOptionRow
import dev.lscythe.app.timbre.core.designsystem.component.sheet.TimbreOptionsSheet
import dev.lscythe.app.timbre.core.designsystem.component.sheet.TimbreOptionsSheetSummary
import dev.lscythe.app.timbre.core.designsystem.shape.ExpressiveShapeRole
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.common_track_option_add_to_queue
import dev.lscythe.app.timbre.core.i18n.common_track_option_go_to_artist
import dev.lscythe.app.timbre.core.i18n.common_track_option_start_mix
import dev.lscythe.app.timbre.core.i18n.detail_album_option_mix_badge
import dev.lscythe.app.timbre.core.i18n.detail_album_option_view_credits
import dev.lscythe.app.timbre.core.i18n.detail_option_add_to_playlist
import dev.lscythe.app.timbre.core.i18n.detail_option_play_next
import dev.lscythe.app.timbre.core.i18n.detail_option_share
import dev.lscythe.app.timbre.core.i18n.detail_option_shuffle_play
import dev.lscythe.app.timbre.core.resources.icons.AddToQueue
import dev.lscythe.app.timbre.core.resources.icons.Artist
import dev.lscythe.app.timbre.core.resources.icons.FolderPlus
import dev.lscythe.app.timbre.core.resources.icons.InfoBox
import dev.lscythe.app.timbre.core.resources.icons.PlayNext
import dev.lscythe.app.timbre.core.resources.icons.Radio
import dev.lscythe.app.timbre.core.resources.icons.Share
import dev.lscythe.app.timbre.core.resources.icons.Shuffle
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import dev.lscythe.app.timbre.feature.detail.album.AlbumDetailAction
import dev.lscythe.app.timbre.feature.detail.album.AlbumDetailUiState
import dev.lscythe.app.timbre.feature.detail.common.component.ExpressiveSummaryArtwork
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private data class AlbumOptionItem(
    val icon: ImageVector,
    val labelRes: StringResource,
    val trailingBadgeRes: StringResource? = null,
    val trailingBadgeDynamic: String? = null,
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
                label = stringResource(item.labelRes),
                trailingText =
                    item.trailingBadgeRes?.let { stringResource(it) } ?: item.trailingBadgeDynamic,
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
            labelRes = I18nRes.string.detail_option_shuffle_play,
            onSelect = { onAction(AlbumDetailAction.ShuffleAll) },
        ),
        AlbumOptionItem(
            icon = TimbreIcons.Radio,
            labelRes = I18nRes.string.common_track_option_start_mix,
            trailingBadgeRes = I18nRes.string.detail_album_option_mix_badge,
            isAccentIcon = true,
            onSelect = { onAction(AlbumDetailAction.StartAlbumMix) },
        ),
        AlbumOptionItem(
            icon = TimbreIcons.PlayNext,
            labelRes = I18nRes.string.detail_option_play_next,
            onSelect = { onAction(AlbumDetailAction.PlayNext) },
        ),
        AlbumOptionItem(
            icon = TimbreIcons.AddToQueue,
            labelRes = I18nRes.string.common_track_option_add_to_queue,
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
            labelRes = I18nRes.string.detail_option_add_to_playlist,
            onSelect = { onAction(AlbumDetailAction.AddToPlaylist) },
        ),
    )
    add(
        AlbumOptionItem(
            icon = TimbreIcons.Share,
            labelRes = I18nRes.string.detail_option_share,
            onSelect = { onAction(AlbumDetailAction.ShareAlbum) },
        ),
    )
    add(
        AlbumOptionItem(
            icon = TimbreIcons.InfoBox,
            labelRes = I18nRes.string.detail_album_option_view_credits,
            onSelect = { onAction(AlbumDetailAction.ViewCredits) },
        ),
    )
    if (onOpenArtist != null && artistName.isNotBlank()) {
        add(
            AlbumOptionItem(
                icon = TimbreIcons.Artist,
                labelRes = I18nRes.string.common_track_option_go_to_artist,
                trailingBadgeDynamic = artistName.uppercase(),
                onSelect = onOpenArtist,
            ),
        )
    }
}
