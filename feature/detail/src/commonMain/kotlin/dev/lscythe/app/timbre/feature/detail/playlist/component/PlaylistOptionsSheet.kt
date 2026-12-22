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
import dev.lscythe.app.timbre.core.designsystem.component.sheet.TimbreOptionRow
import dev.lscythe.app.timbre.core.designsystem.component.sheet.TimbreOptionsSheet
import dev.lscythe.app.timbre.core.designsystem.component.sheet.TimbreOptionsSheetSummary
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.asString
import dev.lscythe.app.timbre.core.i18n.common_track_option_add_to_queue
import dev.lscythe.app.timbre.core.i18n.common_track_option_start_mix
import dev.lscythe.app.timbre.core.i18n.detail_option_play_next
import dev.lscythe.app.timbre.core.i18n.detail_option_share
import dev.lscythe.app.timbre.core.i18n.detail_option_shuffle_play
import dev.lscythe.app.timbre.core.i18n.detail_playlist_option_delete
import dev.lscythe.app.timbre.core.i18n.detail_playlist_option_mix_badge
import dev.lscythe.app.timbre.core.i18n.detail_playlist_option_sort
import dev.lscythe.app.timbre.core.resources.icons.AddToQueue
import dev.lscythe.app.timbre.core.resources.icons.Filter
import dev.lscythe.app.timbre.core.resources.icons.PlayNext
import dev.lscythe.app.timbre.core.resources.icons.Radio
import dev.lscythe.app.timbre.core.resources.icons.Share
import dev.lscythe.app.timbre.core.resources.icons.Shuffle
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import dev.lscythe.app.timbre.core.resources.icons.Trash
import dev.lscythe.app.timbre.core.ui.artwork.PlaylistCoverArtwork
import dev.lscythe.app.timbre.feature.detail.playlist.PlaylistDetailAction
import dev.lscythe.app.timbre.feature.detail.playlist.PlaylistDetailUiState
import dev.lscythe.app.timbre.feature.detail.playlist.labelRes
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private const val PLAYLIST_SUMMARY_DECODE_PX = 128
private val PlaylistSummaryCoverSize = 48.dp

private data class PlaylistOptionItem(
    val icon: ImageVector,
    val labelRes: StringResource,
    val trailingBadgeRes: StringResource? = null,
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
            sortLabelRes = uiState.sortOrder.labelRes(),
            isEditable = uiState.isEditable,
            onAction = onAction,
        )
    TimbreOptionsSheet(
        title = uiState.name.uppercase(),
        onDismiss = onDismiss,
        summary = {
            TimbreOptionsSheetSummary(
                title = uiState.name,
                subtitle = uiState.collapsedSubtitle.asString(),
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
                label = stringResource(item.labelRes),
                trailingText = item.trailingBadgeRes?.let { stringResource(it) },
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
    sortLabelRes: StringResource,
    isEditable: Boolean,
    onAction: (PlaylistDetailAction) -> Unit,
): List<PlaylistOptionItem> =
    buildPlaylistPlaybackOptions(sortLabelRes, onAction) +
        buildPlaylistManageOptions(isEditable, onAction)

private fun buildPlaylistPlaybackOptions(
    sortLabelRes: StringResource,
    onAction: (PlaylistDetailAction) -> Unit,
): List<PlaylistOptionItem> =
    listOf(
        PlaylistOptionItem(
            icon = TimbreIcons.Shuffle,
            labelRes = I18nRes.string.detail_option_shuffle_play,
            onSelect = { onAction(PlaylistDetailAction.ShuffleAll) },
        ),
        PlaylistOptionItem(
            icon = TimbreIcons.Filter,
            labelRes = I18nRes.string.detail_playlist_option_sort,
            trailingBadgeRes = sortLabelRes,
            onSelect = { onAction(PlaylistDetailAction.CycleSortOrder) },
        ),
        PlaylistOptionItem(
            icon = TimbreIcons.Radio,
            labelRes = I18nRes.string.common_track_option_start_mix,
            trailingBadgeRes = I18nRes.string.detail_playlist_option_mix_badge,
            isAccentIcon = true,
            onSelect = { onAction(PlaylistDetailAction.StartMix) },
        ),
        PlaylistOptionItem(
            icon = TimbreIcons.PlayNext,
            labelRes = I18nRes.string.detail_option_play_next,
            onSelect = { onAction(PlaylistDetailAction.PlayNext) },
        ),
        PlaylistOptionItem(
            icon = TimbreIcons.AddToQueue,
            labelRes = I18nRes.string.common_track_option_add_to_queue,
            onSelect = { onAction(PlaylistDetailAction.AddToQueue) },
        ),
    )

private fun buildPlaylistManageOptions(
    isEditable: Boolean,
    onAction: (PlaylistDetailAction) -> Unit,
): List<PlaylistOptionItem> = buildList {
    add(
        PlaylistOptionItem(
            icon = TimbreIcons.Share,
            labelRes = I18nRes.string.detail_option_share,
            onSelect = { onAction(PlaylistDetailAction.SharePlaylist) },
        ),
    )
    if (isEditable) {
        add(
            PlaylistOptionItem(
                icon = TimbreIcons.Trash,
                labelRes = I18nRes.string.detail_playlist_option_delete,
                isAccentIcon = true,
                onSelect = { onAction(PlaylistDetailAction.DeletePlaylist) },
            ),
        )
    }
}
