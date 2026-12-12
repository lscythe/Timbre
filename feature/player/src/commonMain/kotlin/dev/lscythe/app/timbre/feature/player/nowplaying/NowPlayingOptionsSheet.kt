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

package dev.lscythe.app.timbre.feature.player.nowplaying

import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.lscythe.app.timbre.core.designsystem.component.TimbreOptionRow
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
import dev.lscythe.app.timbre.core.ui.TimbreOptionsSheet
import dev.lscythe.app.timbre.core.ui.TimbreOptionsSheetSummary
import dev.lscythe.app.timbre.core.ui.model.AudioStreamUi
import dev.lscythe.app.timbre.core.ui.model.TrackUi

private val TrackSummaryArtworkSize = 48.dp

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

@Composable
internal fun NowPlayingOptionsSheet(
    track: TrackUi,
    activeStream: AudioStreamUi?,
    onAction: (NowPlayingOptionAction) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val streamSummary = activeStream?.compactLabel?.takeIf(String::isNotBlank)
    val isLocalTrack =
        track.primarySourceId == null || track.primarySourceId?.value == "builtin.local"
    val options =
        remember(track.albumTitle, track.artistDisplayName, streamSummary, isLocalTrack) {
            buildOptionItems(
                albumTitle = track.albumTitle,
                artistDisplayName = track.artistDisplayName,
                streamSummary = streamSummary,
                isDownloadVisible = !isLocalTrack,
            )
        }
    TimbreOptionsSheet(
        title = "OPTIONS",
        onDismiss = onDismiss,
        modifier = modifier,
        summary = {
            TimbreOptionsSheetSummary(
                title = track.title,
                subtitle = track.artistDisplayName.uppercase(),
                artwork = {
                    TimbreArtwork(
                        artworkUri = track.artworkUri,
                        contentDescription = track.title,
                        glyphSeed = track.glyphSeed,
                        modifier = Modifier.size(TrackSummaryArtworkSize),
                    )
                },
            )
        },
    ) {
        options.forEach { item ->
            TimbreOptionRow(
                icon = item.icon,
                label = item.label,
                trailingText = item.trailingText,
                onClick = { onAction(item.action) },
            )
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
    isDownloadVisible: Boolean,
): List<OptionRowItem> =
    listOfNotNull(
        OptionRowItem(
            NowPlayingOptionAction.SAVE_TO_PLAYLIST,
            "Save to playlist",
            TimbreIcons.FolderPlus,
        ),
        OptionRowItem(NowPlayingOptionAction.SHARE, "Share", TimbreIcons.Share),
        if (isDownloadVisible) {
            OptionRowItem(NowPlayingOptionAction.DOWNLOAD, "Download", TimbreIcons.Download)
        } else {
            null
        },
        OptionRowItem(
            NowPlayingOptionAction.GO_TO_ALBUM,
            "Go to album",
            TimbreIcons.Album,
            albumTitle?.uppercase(),
        ),
        OptionRowItem(
            NowPlayingOptionAction.GO_TO_ARTIST,
            "Go to artist",
            TimbreIcons.Artist,
            artistDisplayName.uppercase(),
        ),
        OptionRowItem(
            NowPlayingOptionAction.VIEW_SONG_CREDITS,
            "View song credits",
            TimbreIcons.InfoBox,
        ),
        OptionRowItem(
            NowPlayingOptionAction.AUDIO_DETAILS,
            "Audio details",
            TimbreIcons.AudioWaveform,
            streamSummary?.uppercase(),
        ),
        OptionRowItem(
            NowPlayingOptionAction.PIN_TO_SPEED_DIAL,
            "Pin to speed dial",
            TimbreIcons.Bookmark,
        ),
    )
