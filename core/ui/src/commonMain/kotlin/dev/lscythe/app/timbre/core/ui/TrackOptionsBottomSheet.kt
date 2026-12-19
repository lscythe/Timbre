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

package dev.lscythe.app.timbre.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.designsystem.component.PixelIcon
import dev.lscythe.app.timbre.core.designsystem.theme.LocalTimbreDarkTheme
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.asString
import dev.lscythe.app.timbre.core.i18n.common_track_option_add_to_queue
import dev.lscythe.app.timbre.core.i18n.common_track_option_download
import dev.lscythe.app.timbre.core.i18n.common_track_option_go_to_album
import dev.lscythe.app.timbre.core.i18n.common_track_option_go_to_artist
import dev.lscythe.app.timbre.core.i18n.common_track_option_merge
import dev.lscythe.app.timbre.core.i18n.common_track_option_pin_to_speed_dial
import dev.lscythe.app.timbre.core.i18n.common_track_option_pinned_to_speed_dial
import dev.lscythe.app.timbre.core.i18n.common_track_option_play_next
import dev.lscythe.app.timbre.core.i18n.common_track_option_playlist
import dev.lscythe.app.timbre.core.i18n.common_track_option_radio_badge
import dev.lscythe.app.timbre.core.i18n.common_track_option_remove_from_playlist
import dev.lscythe.app.timbre.core.i18n.common_track_option_save_to_library
import dev.lscythe.app.timbre.core.i18n.common_track_option_saved_to_library
import dev.lscythe.app.timbre.core.i18n.common_track_option_share
import dev.lscythe.app.timbre.core.i18n.common_track_option_split
import dev.lscythe.app.timbre.core.i18n.common_track_option_start_mix
import dev.lscythe.app.timbre.core.resources.icons.AddToQueue
import dev.lscythe.app.timbre.core.resources.icons.Album
import dev.lscythe.app.timbre.core.resources.icons.Artist
import dev.lscythe.app.timbre.core.resources.icons.Bookmark
import dev.lscythe.app.timbre.core.resources.icons.BookmarkFilled
import dev.lscythe.app.timbre.core.resources.icons.Download
import dev.lscythe.app.timbre.core.resources.icons.FolderPlus
import dev.lscythe.app.timbre.core.resources.icons.Heart
import dev.lscythe.app.timbre.core.resources.icons.HeartFilled
import dev.lscythe.app.timbre.core.resources.icons.Link
import dev.lscythe.app.timbre.core.resources.icons.MoreVertical
import dev.lscythe.app.timbre.core.resources.icons.PlayNext
import dev.lscythe.app.timbre.core.resources.icons.Radio
import dev.lscythe.app.timbre.core.resources.icons.Share
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import dev.lscythe.app.timbre.core.resources.icons.Trash
import dev.lscythe.app.timbre.core.resources.icons.Undo
import dev.lscythe.app.timbre.core.ui.model.TrackUi
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private const val TRACK_OPTIONS_ARTWORK_DECODE_PX = 160
private val SheetTopCorner = 28.dp
private val HeaderArtSize = 52.dp
private val HeaderArtCorner = 12.dp
private val QuickActionHeight = 70.dp
private val QuickActionCorner = 18.dp
private val RowBadgeSize = 40.dp
private val MoreVertTapSize = 36.dp

enum class TrackOptionAction {
    PLAY_NEXT,
    SAVE_TO_PLAYLIST,
    SHARE,
    START_MIX,
    ADD_TO_QUEUE,
    TOGGLE_SAVE_TO_LIBRARY,
    DOWNLOAD,
    GO_TO_ALBUM,
    GO_TO_ARTIST,
    PIN_TO_SPEED_DIAL,
    REMOVE_FROM_PLAYLIST,
    MERGE_WITH_ANOTHER,
    SPLIT_BY_SOURCE,
}

@Immutable
data class TrackOptionsConfig(
    val isGoToAlbumVisible: Boolean = true,
    val isGoToArtistVisible: Boolean = true,
    val isRemoveFromPlaylistVisible: Boolean = false,
    val isPinnedToSpeedDial: Boolean = false,
    val isMergeVisible: Boolean = false,
    val isSplitVisible: Boolean = false,
)

@Immutable
private data class TrackOptionRowModel(
    val action: TrackOptionAction,
    val labelRes: StringResource,
    val icon: ImageVector,
    val trailing: UiText? = null,
    val isAccent: Boolean = false,
    val isDestructive: Boolean = false,
)

@Composable
fun TrackMoreVertButton(
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier =
            modifier
                .size(MoreVertTapSize)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        PixelIcon(
            imageVector = TimbreIcons.MoreVertical,
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackOptionsBottomSheet(
    track: TrackUi,
    onSelectAction: (TrackOptionAction) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    config: TrackOptionsConfig = TrackOptionsConfig(),
) {
    val sheetState =
        rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        )
    val sheetContainerColor =
        if (LocalTimbreDarkTheme.current) {
            MaterialTheme.colorScheme.surfaceContainerLow
        } else {
            MaterialTheme.colorScheme.background
        }
    val rows = remember(track, config) { buildTrackOptionRows(track, config) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = SheetTopCorner, topEnd = SheetTopCorner),
        containerColor = sheetContainerColor,
        dragHandle = { PixelSheetDragHandle() },
        modifier = modifier,
    ) {
        Column(
            modifier =
                Modifier.fillMaxWidth()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            TrackOptionsHeader(track = track)

            TrackOptionsSpeedDialRow(onSelectAction = onSelectAction)

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                thickness = 0.75.dp,
            )

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                rows.forEach { row ->
                    TrackOptionItemRow(
                        row = row,
                        onClick = { onSelectAction(row.action) },
                    )
                }
            }
        }
    }
}

@Composable
private fun TrackOptionsHeader(track: TrackUi) {
    val subtitle =
        remember(track.artistDisplayName, track.albumTitle) {
            buildList {
                    add(track.artistDisplayName)
                    track.albumTitle?.takeIf(String::isNotBlank)?.let(::add)
                }
                .joinToString(separator = " · ")
        }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        TimbreArtwork(
            artworkUri = track.artworkUri,
            contentDescription = track.title,
            decodeSizePx = TRACK_OPTIONS_ARTWORK_DECODE_PX,
            glyphSeed = track.glyphSeed,
            shapeOverride = RoundedCornerShape(HeaderArtCorner),
            modifier = Modifier.size(HeaderArtSize),
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = track.title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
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
private fun TrackOptionsSpeedDialRow(onSelectAction: (TrackOptionAction) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        TrackSpeedDialCard(
            icon = TimbreIcons.PlayNext,
            label = stringResource(I18nRes.string.common_track_option_play_next),
            onClick = { onSelectAction(TrackOptionAction.PLAY_NEXT) },
            modifier = Modifier.weight(1f),
        )
        TrackSpeedDialCard(
            icon = TimbreIcons.FolderPlus,
            label = stringResource(I18nRes.string.common_track_option_playlist),
            onClick = { onSelectAction(TrackOptionAction.SAVE_TO_PLAYLIST) },
            modifier = Modifier.weight(1f),
        )
        TrackSpeedDialCard(
            icon = TimbreIcons.Share,
            label = stringResource(I18nRes.string.common_track_option_share),
            onClick = { onSelectAction(TrackOptionAction.SHARE) },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun TrackSpeedDialCard(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(QuickActionCorner),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = modifier.height(QuickActionHeight),
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            PixelIcon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = label,
                style =
                    MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 0.6.sp,
                    ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun TrackOptionItemRow(
    row: TrackOptionRowModel,
    onClick: () -> Unit,
) {
    val iconTint =
        when {
            row.isDestructive -> MaterialTheme.colorScheme.primary
            row.isAccent -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.onSurface
        }
    val titleColor =
        if (row.isDestructive) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurface
        }

    Row(
        modifier =
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable(role = Role.Button, onClick = onClick)
                .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier =
                Modifier.size(RowBadgeSize)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center,
        ) {
            PixelIcon(
                imageVector = row.icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(19.dp),
            )
        }
        val trailingText = row.trailing?.asString()?.takeIf(String::isNotBlank)
        Text(
            text = stringResource(row.labelRes),
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
            color = titleColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = if (trailingText == null) Modifier.weight(1f) else Modifier,
        )
        if (trailingText != null) {
            Text(
                text = trailingText,
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.6.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.End,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

private fun buildTrackOptionRows(
    track: TrackUi,
    config: TrackOptionsConfig,
): List<TrackOptionRowModel> = buildList {
    addAll(buildPlaybackAndLibraryRows(track))
    addAll(buildNavigationAndExtraRows(track, config))
}

private fun buildPlaybackAndLibraryRows(track: TrackUi): List<TrackOptionRowModel> {
    val isLocalTrack =
        track.primarySourceId == null || track.primarySourceId.value == LOCAL_SOURCE_ID_VALUE
    return buildList {
        add(
            TrackOptionRowModel(
                action = TrackOptionAction.START_MIX,
                labelRes = I18nRes.string.common_track_option_start_mix,
                icon = TimbreIcons.Radio,
                trailing = UiText.Resource(I18nRes.string.common_track_option_radio_badge),
                isAccent = true,
            ),
        )
        add(
            TrackOptionRowModel(
                action = TrackOptionAction.ADD_TO_QUEUE,
                labelRes = I18nRes.string.common_track_option_add_to_queue,
                icon = TimbreIcons.AddToQueue,
            ),
        )
        add(
            TrackOptionRowModel(
                action = TrackOptionAction.TOGGLE_SAVE_TO_LIBRARY,
                labelRes =
                    if (track.isFavorite) {
                        I18nRes.string.common_track_option_saved_to_library
                    } else {
                        I18nRes.string.common_track_option_save_to_library
                    },
                icon = if (track.isFavorite) TimbreIcons.HeartFilled else TimbreIcons.Heart,
                isAccent = track.isFavorite,
            ),
        )
        if (!isLocalTrack) {
            add(
                TrackOptionRowModel(
                    action = TrackOptionAction.DOWNLOAD,
                    labelRes = I18nRes.string.common_track_option_download,
                    icon = TimbreIcons.Download,
                ),
            )
        }
    }
}

private fun buildNavigationAndExtraRows(
    track: TrackUi,
    config: TrackOptionsConfig,
): List<TrackOptionRowModel> = buildList {
    if (config.isGoToAlbumVisible && track.albumId != null) {
        add(
            TrackOptionRowModel(
                action = TrackOptionAction.GO_TO_ALBUM,
                labelRes = I18nRes.string.common_track_option_go_to_album,
                icon = TimbreIcons.Album,
                trailing = track.albumTitle?.uppercase()?.let(UiText::Dynamic),
            ),
        )
    }
    if (config.isGoToArtistVisible && track.primaryArtistId != null) {
        add(
            TrackOptionRowModel(
                action = TrackOptionAction.GO_TO_ARTIST,
                labelRes = I18nRes.string.common_track_option_go_to_artist,
                icon = TimbreIcons.Artist,
                trailing = UiText.Dynamic(track.artistDisplayName.uppercase()),
            ),
        )
    }
    val pinIcon =
        if (config.isPinnedToSpeedDial) TimbreIcons.BookmarkFilled else TimbreIcons.Bookmark
    val pinLabelRes =
        if (config.isPinnedToSpeedDial) {
            I18nRes.string.common_track_option_pinned_to_speed_dial
        } else {
            I18nRes.string.common_track_option_pin_to_speed_dial
        }
    add(
        TrackOptionRowModel(
            action = TrackOptionAction.PIN_TO_SPEED_DIAL,
            labelRes = pinLabelRes,
            icon = pinIcon,
            isAccent = config.isPinnedToSpeedDial,
        ),
    )
    addAll(buildMergeRows(config))
    if (config.isRemoveFromPlaylistVisible) {
        add(
            TrackOptionRowModel(
                action = TrackOptionAction.REMOVE_FROM_PLAYLIST,
                labelRes = I18nRes.string.common_track_option_remove_from_playlist,
                icon = TimbreIcons.Trash,
                isDestructive = true,
            ),
        )
    }
}

private fun buildMergeRows(config: TrackOptionsConfig): List<TrackOptionRowModel> = buildList {
    if (config.isMergeVisible) {
        add(
            TrackOptionRowModel(
                action = TrackOptionAction.MERGE_WITH_ANOTHER,
                labelRes = I18nRes.string.common_track_option_merge,
                icon = TimbreIcons.Link,
            ),
        )
    }
    if (config.isSplitVisible) {
        add(
            TrackOptionRowModel(
                action = TrackOptionAction.SPLIT_BY_SOURCE,
                labelRes = I18nRes.string.common_track_option_split,
                icon = TimbreIcons.Undo,
            ),
        )
    }
}
