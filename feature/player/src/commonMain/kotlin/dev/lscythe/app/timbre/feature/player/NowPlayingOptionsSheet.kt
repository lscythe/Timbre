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

package dev.lscythe.app.timbre.feature.player

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.lscythe.app.timbre.core.resources.icons.Album
import dev.lscythe.app.timbre.core.resources.icons.Artist
import dev.lscythe.app.timbre.core.resources.icons.AudioWaveform
import dev.lscythe.app.timbre.core.resources.icons.Bookmark
import dev.lscythe.app.timbre.core.resources.icons.Download
import dev.lscythe.app.timbre.core.resources.icons.FolderPlus
import dev.lscythe.app.timbre.core.resources.icons.InfoBox
import dev.lscythe.app.timbre.core.resources.icons.Share
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import dev.lscythe.app.timbre.core.ui.TimbreArtwork
import dev.lscythe.app.timbre.core.ui.model.AudioStreamUi
import dev.lscythe.app.timbre.core.ui.model.TrackUi

private val SheetCornerRadius = 28.dp
private val SheetHorizontalPadding = 20.dp
private val SheetBottomPadding = 28.dp
private val HeaderBottomSpacing = 16.dp
private val TrackSummaryArtworkSize = 48.dp
private val TrackSummarySpacing = 14.dp
private val TrackSummaryBottomSpacing = 16.dp
private val OptionRowMinHeight = 56.dp
private val OptionRowHorizontalSpacing = 16.dp
private val OptionRowVerticalPadding = 6.dp
private val OptionIconBadgeSize = 40.dp
private val OptionIconBadgeRadius = 14.dp
private val OptionIconSize = 20.dp
private val OptionTrailingMaxSpacing = 12.dp

/** Action identifiers emitted by [NowPlayingOptionsSheet]. */
internal enum class NowPlayingOptionAction {
    SAVE_TO_PLAYLIST,
    SHARE,
    DOWNLOAD,
    GO_TO_ALBUM,
    GO_TO_ARTIST,
    VIEW_SONG_CREDITS,
    AUDIO_DETAILS,
    PIN_TO_SPEED_DIAL,
}

/** Modal bottom sheet displaying track actions and launching Audio Details from Now Playing. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NowPlayingOptionsSheet(
    track: TrackUi,
    activeStream: AudioStreamUi?,
    onAction: (NowPlayingOptionAction) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val sheetState =
        rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        )
    val streamSummary = activeStream?.compactLabel?.takeIf(String::isNotBlank)
    val options =
        remember(track.albumTitle, track.artistDisplayName, streamSummary) {
            buildOptionItems(
                albumTitle = track.albumTitle,
                artistDisplayName = track.artistDisplayName,
                streamSummary = streamSummary,
            )
        }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = SheetCornerRadius, topEnd = SheetCornerRadius),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        dragHandle = { PixelSheetDragHandle() },
        modifier = modifier,
    ) {
        Column(
            modifier =
                Modifier.fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(
                        start = SheetHorizontalPadding,
                        end = SheetHorizontalPadding,
                        bottom = SheetBottomPadding,
                    ),
        ) {
            SheetTitleHeader(
                title = "OPTIONS",
                modifier = Modifier.fillMaxWidth().padding(bottom = HeaderBottomSpacing),
            )

            OptionsTrackSummaryRow(
                track = track,
                modifier = Modifier.fillMaxWidth().padding(bottom = TrackSummaryBottomSpacing),
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Column(modifier = Modifier.fillMaxWidth().padding(top = OptionRowVerticalPadding)) {
                options.forEach { item ->
                    OptionActionRow(
                        item = item,
                        onClick = { onAction(item.action) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
internal fun SheetTitleHeader(
    title: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = title,
        style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

@Composable
private fun OptionsTrackSummaryRow(
    track: TrackUi,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(TrackSummarySpacing),
    ) {
        TimbreArtwork(
            artworkUri = track.artworkUri,
            contentDescription = track.title,
            glyphSeed = track.glyphSeed,
            modifier = Modifier.size(TrackSummaryArtworkSize),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (track.artistDisplayName.isNotBlank()) {
                Text(
                    text = track.artistDisplayName.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun OptionActionRow(
    item: OptionRowItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .heightIn(min = OptionRowMinHeight)
                .clickable(role = Role.Button, onClick = onClick)
                .padding(vertical = OptionRowVerticalPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(OptionRowHorizontalSpacing),
    ) {
        Surface(
            shape = RoundedCornerShape(OptionIconBadgeRadius),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(OptionIconBadgeSize),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = null,
                    modifier = Modifier.size(OptionIconSize),
                )
            }
        }

        val trailingText = item.trailingText?.takeIf(String::isNotBlank)
        Text(
            text = item.label,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = if (trailingText == null) Modifier.weight(1f) else Modifier,
        )

        if (trailingText != null) {
            Text(
                text = trailingText.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.End,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(start = OptionTrailingMaxSpacing),
            )
        }
    }
}

private data class OptionRowItem(
    val action: NowPlayingOptionAction,
    val label: String,
    val icon: ImageVector,
    val trailingText: String? = null,
)

private fun buildOptionItems(
    albumTitle: String?,
    artistDisplayName: String,
    streamSummary: String?,
): List<OptionRowItem> =
    listOf(
        OptionRowItem(
            action = NowPlayingOptionAction.SAVE_TO_PLAYLIST,
            label = "Save to playlist",
            icon = TimbreIcons.FolderPlus,
        ),
        OptionRowItem(
            action = NowPlayingOptionAction.SHARE,
            label = "Share",
            icon = TimbreIcons.Share,
        ),
        OptionRowItem(
            action = NowPlayingOptionAction.DOWNLOAD,
            label = "Download",
            icon = TimbreIcons.Download,
        ),
        OptionRowItem(
            action = NowPlayingOptionAction.GO_TO_ALBUM,
            label = "Go to album",
            icon = TimbreIcons.Album,
            trailingText = albumTitle?.takeIf(String::isNotBlank),
        ),
        OptionRowItem(
            action = NowPlayingOptionAction.GO_TO_ARTIST,
            label = "Go to artist",
            icon = TimbreIcons.Artist,
            trailingText = artistDisplayName.takeIf(String::isNotBlank),
        ),
        OptionRowItem(
            action = NowPlayingOptionAction.VIEW_SONG_CREDITS,
            label = "View song credits",
            icon = TimbreIcons.InfoBox,
        ),
        OptionRowItem(
            action = NowPlayingOptionAction.AUDIO_DETAILS,
            label = "Audio details",
            icon = TimbreIcons.AudioWaveform,
            trailingText = streamSummary,
        ),
        OptionRowItem(
            action = NowPlayingOptionAction.PIN_TO_SPEED_DIAL,
            label = "Pin to speed dial",
            icon = TimbreIcons.Bookmark,
        ),
    )
