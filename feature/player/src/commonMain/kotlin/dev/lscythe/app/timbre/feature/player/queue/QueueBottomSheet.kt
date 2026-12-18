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

package dev.lscythe.app.timbre.feature.player.queue

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.asString
import dev.lscythe.app.timbre.core.i18n.player_queue_empty
import dev.lscythe.app.timbre.core.i18n.player_queue_now_playing
import dev.lscythe.app.timbre.core.i18n.player_queue_previously_played
import dev.lscythe.app.timbre.core.i18n.player_queue_title
import dev.lscythe.app.timbre.core.ui.PixelSheetDragHandle
import dev.lscythe.app.timbre.core.ui.TrackScrollJank
import dev.lscythe.app.timbre.core.ui.model.TrackUi
import dev.lscythe.app.timbre.feature.player.QueueTrackUi
import dev.lscythe.app.timbre.feature.player.audiodetails.AudioSectionCaption
import dev.lscythe.app.timbre.feature.player.nowplaying.SheetTitleHeader
import kotlinx.collections.immutable.ImmutableList
import org.jetbrains.compose.resources.stringResource

private const val SECTION_HEADER_CONTENT_TYPE = "queue_section_header"
private const val NOW_PLAYING_CONTENT_TYPE = "queue_now_playing"
private const val UPCOMING_ITEM_CONTENT_TYPE = "queue_upcoming_item"
private const val PLAYED_ITEM_CONTENT_TYPE = "queue_played_item"
private const val AUTOPLAY_ITEM_CONTENT_TYPE = "queue_autoplay_item"

private fun playedQueueItemKey(entryKey: String): String = "played_$entryKey"

private val QueueSheetCornerRadius = 28.dp
private val QueueHorizontalPadding = 20.dp
private val QueueTitleBottomPadding = 14.dp
private val QueueChipsBottomPadding = 16.dp
private val QueueSectionTopPadding = 18.dp
private val QueueSectionBottomPadding = 10.dp
private val QueueEmptyPadding = 28.dp
private val QueueBottomPadding = 28.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QueueBottomSheet(
    currentTrack: TrackUi?,
    isPlaying: Boolean,
    nextFromHeaderLabel: UiText,
    playedQueueItems: ImmutableList<QueueTrackUi>,
    upcomingQueueItems: ImmutableList<QueueTrackUi>,
    isAutoplayEnabled: Boolean,
    selectedAutoplayMood: AutoplayMood,
    autoplayTracks: ImmutableList<AutoplayTrackUi>,
    onQueueAction: (QueueSheetAction) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val sheetState =
        rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape =
            RoundedCornerShape(
                topStart = QueueSheetCornerRadius,
                topEnd = QueueSheetCornerRadius,
            ),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        dragHandle = { PixelSheetDragHandle() },
        modifier = modifier,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            SheetTitleHeader(
                title = stringResource(I18nRes.string.player_queue_title),
                modifier =
                    Modifier.fillMaxWidth()
                        .padding(
                            start = QueueHorizontalPadding,
                            end = QueueHorizontalPadding,
                            bottom = QueueTitleBottomPadding,
                        ),
            )

            AutoplayToggleRow(
                isEnabled = isAutoplayEnabled,
                onEnabledChange = { isEnabled ->
                    onQueueAction(QueueSheetAction.SetAutoplayEnabled(isEnabled))
                },
                modifier = Modifier.fillMaxWidth().padding(bottom = QueueChipsBottomPadding),
            )

            if (isAutoplayEnabled) {
                AutoplayMoodChipsRow(
                    selectedMood = selectedAutoplayMood,
                    onSelectMood = { mood -> onQueueAction(QueueSheetAction.SelectMood(mood)) },
                    modifier = Modifier.fillMaxWidth().padding(bottom = QueueChipsBottomPadding),
                )
            }

            if (currentTrack == null && upcomingQueueItems.isEmpty() && autoplayTracks.isEmpty()) {
                QueueEmptyPlaceholder(modifier = Modifier.fillMaxWidth())
            } else {
                QueueSectionsList(
                    currentTrack = currentTrack,
                    isPlaying = isPlaying,
                    nextFromHeaderLabel = nextFromHeaderLabel,
                    playedQueueItems = playedQueueItems,
                    upcomingQueueItems = upcomingQueueItems,
                    selectedAutoplayMood = selectedAutoplayMood,
                    autoplayTracks = autoplayTracks,
                    onQueueAction = onQueueAction,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun QueueSectionsList(
    currentTrack: TrackUi?,
    isPlaying: Boolean,
    nextFromHeaderLabel: UiText,
    playedQueueItems: ImmutableList<QueueTrackUi>,
    upcomingQueueItems: ImmutableList<QueueTrackUi>,
    selectedAutoplayMood: AutoplayMood,
    autoplayTracks: ImmutableList<AutoplayTrackUi>,
    onQueueAction: (QueueSheetAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val reorderState =
        rememberQueueDragReorderState(
            listState = listState,
            upcomingItems = upcomingQueueItems,
            onCommitMove = { from, to -> onQueueAction(QueueSheetAction.Move(from, to)) },
        )
    val displayedUpcoming = reorderState.displayedItems(upcomingQueueItems)
    TrackScrollJank(scrollableState = listState, stateName = "player_queue")

    LazyColumn(
        state = listState,
        userScrollEnabled = !reorderState.isDragging,
        modifier = modifier,
        contentPadding = PaddingValues(bottom = QueueBottomPadding),
    ) {
        playedQueueSection(items = playedQueueItems, onQueueAction = onQueueAction)
        if (currentTrack != null) {
            nowPlayingSection(currentTrack = currentTrack, isPlaying = isPlaying)
        }
        upcomingQueueSection(
            headerLabel = nextFromHeaderLabel,
            items = displayedUpcoming,
            reorderState = reorderState,
            onQueueAction = onQueueAction,
        )
        autoplaySuggestionsSection(
            mood = selectedAutoplayMood,
            tracks = autoplayTracks,
            onQueueAction = onQueueAction,
        )
    }
}

private fun LazyListScope.playedQueueSection(
    items: List<QueueTrackUi>,
    onQueueAction: (QueueSheetAction) -> Unit,
) {
    if (items.isEmpty()) return
    item(key = "played_header", contentType = SECTION_HEADER_CONTENT_TYPE) {
        AudioSectionCaption(
            text = stringResource(I18nRes.string.player_queue_previously_played),
            modifier =
                Modifier.fillMaxWidth()
                    .padding(
                        start = QueueHorizontalPadding,
                        end = QueueHorizontalPadding,
                        bottom = QueueSectionBottomPadding,
                    ),
        )
    }
    items(
        items = items,
        key = { item -> playedQueueItemKey(item.entryKey) },
        contentType = { PLAYED_ITEM_CONTENT_TYPE },
    ) { item ->
        PlayedQueueTrackRow(
            item = item,
            onSelect = { onQueueAction(QueueSheetAction.Select(item.index)) },
            modifier = Modifier.animateItem(),
        )
    }
    item(key = "played_spacer", contentType = SECTION_HEADER_CONTENT_TYPE) {
        Spacer(modifier = Modifier.height(QueueSectionTopPadding))
    }
}

private fun LazyListScope.nowPlayingSection(
    currentTrack: TrackUi,
    isPlaying: Boolean,
) {
    item(key = "now_playing_header", contentType = SECTION_HEADER_CONTENT_TYPE) {
        AudioSectionCaption(
            text = stringResource(I18nRes.string.player_queue_now_playing),
            modifier =
                Modifier.fillMaxWidth()
                    .padding(
                        start = QueueHorizontalPadding,
                        end = QueueHorizontalPadding,
                        bottom = QueueSectionBottomPadding,
                    ),
        )
    }
    item(key = "now_playing_card", contentType = NOW_PLAYING_CONTENT_TYPE) {
        NowPlayingQueueCard(
            track = currentTrack,
            isPlaying = isPlaying,
            modifier = Modifier.fillMaxWidth().padding(horizontal = QueueHorizontalPadding),
        )
    }
}

private fun LazyListScope.upcomingQueueSection(
    headerLabel: UiText,
    items: List<QueueTrackUi>,
    reorderState: QueueDragReorderState,
    onQueueAction: (QueueSheetAction) -> Unit,
) {
    if (items.isEmpty()) return
    item(key = "upcoming_header", contentType = SECTION_HEADER_CONTENT_TYPE) {
        AudioSectionCaption(
            text = headerLabel.asString(),
            modifier =
                Modifier.fillMaxWidth()
                    .padding(
                        start = QueueHorizontalPadding,
                        end = QueueHorizontalPadding,
                        top = QueueSectionTopPadding,
                        bottom = QueueSectionBottomPadding,
                    ),
        )
    }
    items(
        items = items,
        key = { item -> upcomingQueueItemKey(item.entryKey) },
        contentType = { UPCOMING_ITEM_CONTENT_TYPE },
    ) { item ->
        val isDragged = reorderState.draggedEntryKey == item.entryKey
        val itemModifier = if (isDragged) Modifier.zIndex(1f) else Modifier.animateItem()
        UpcomingQueueTrackRow(
            item = item,
            reorderState = reorderState,
            onSelect = { onQueueAction(QueueSheetAction.Select(item.index)) },
            onRemove = { onQueueAction(QueueSheetAction.Remove(item.index)) },
            modifier = itemModifier,
        )
    }
}

private fun LazyListScope.autoplaySuggestionsSection(
    mood: AutoplayMood,
    tracks: ImmutableList<AutoplayTrackUi>,
    onQueueAction: (QueueSheetAction) -> Unit,
) {
    if (tracks.isEmpty()) return
    item(key = "autoplay_header", contentType = SECTION_HEADER_CONTENT_TYPE) {
        AutoplaySectionHeader(
            mood = mood,
            modifier =
                Modifier.fillMaxWidth()
                    .padding(
                        start = QueueHorizontalPadding,
                        end = QueueHorizontalPadding,
                        top = QueueSectionTopPadding,
                        bottom = QueueSectionBottomPadding,
                    ),
        )
    }
    items(
        items = tracks,
        key = { track -> "autoplay_${track.trackId.value}" },
        contentType = { AUTOPLAY_ITEM_CONTENT_TYPE },
    ) { track ->
        AutoplaySuggestionRow(
            track = track,
            onPlay = { onQueueAction(QueueSheetAction.PlayAutoplay(track.trackId)) },
            onAddToQueue = { onQueueAction(QueueSheetAction.AddAutoplay(track.trackId)) },
        )
    }
}

@Composable
private fun QueueEmptyPlaceholder(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.padding(QueueEmptyPadding),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(I18nRes.string.player_queue_empty),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
