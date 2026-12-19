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

package dev.lscythe.app.timbre.core.ui.trackoptions

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.designsystem.component.PixelIcon
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.asString
import dev.lscythe.app.timbre.core.i18n.common_track_merge_empty
import dev.lscythe.app.timbre.core.i18n.common_track_merge_eyebrow
import dev.lscythe.app.timbre.core.i18n.common_track_merge_search_placeholder
import dev.lscythe.app.timbre.core.i18n.common_track_merge_start_typing
import dev.lscythe.app.timbre.core.i18n.common_track_split_eyebrow
import dev.lscythe.app.timbre.core.i18n.common_track_split_hint
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.resources.icons.Search
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import dev.lscythe.app.timbre.core.ui.PixelSheetDragHandle
import dev.lscythe.app.timbre.core.ui.SheetCloseButton
import dev.lscythe.app.timbre.core.ui.TimbreArtwork
import dev.lscythe.app.timbre.core.ui.model.TrackUi
import kotlinx.collections.immutable.ImmutableList
import org.jetbrains.compose.resources.stringResource

private const val ARTWORK_DECODE_PX = 144
private val SheetTopCorner = 28.dp
private val ArtworkSize = 48.dp
private val SearchBarHeight = 46.dp
private val SearchIconSize = 18.dp
private val MaxListHeight = 360.dp

@Immutable data class SourceChoiceUi(val sourceId: SourceId, val label: UiText)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MergePickSheet(
    track: TrackUi,
    candidates: ImmutableList<TrackUi>,
    query: String,
    onQueryChange: (String) -> Unit,
    onPick: (TrackUi) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberPickSheetState(),
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(topStart = SheetTopCorner, topEnd = SheetTopCorner),
        dragHandle = { PixelSheetDragHandle() },
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            PickSheetHeader(
                eyebrow = stringResource(I18nRes.string.common_track_merge_eyebrow),
                track = track,
                onClose = onDismiss,
                modifier = Modifier.padding(horizontal = 20.dp),
            )
            MergeSearchBar(
                onQueryChange = onQueryChange,
                modifier = Modifier.padding(horizontal = 20.dp),
            )
            MergeCandidateList(candidates = candidates, query = query, onPick = onPick)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SplitPickSheet(
    track: TrackUi,
    sources: ImmutableList<SourceChoiceUi>,
    onPick: (SourceId) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberPickSheetState(),
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(topStart = SheetTopCorner, topEnd = SheetTopCorner),
        dragHandle = { PixelSheetDragHandle() },
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            PickSheetHeader(
                eyebrow = stringResource(I18nRes.string.common_track_split_eyebrow),
                track = track,
                onClose = onDismiss,
                modifier = Modifier.padding(horizontal = 20.dp),
            )
            Text(
                text = stringResource(I18nRes.string.common_track_split_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp),
            )
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = MaxListHeight),
                contentPadding = PaddingValues(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(
                    items = sources,
                    key = { source -> source.sourceId.value },
                    contentType = { "split_source" },
                ) { source ->
                    SplitSourceRow(source = source, onClick = { onPick(source.sourceId) })
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun rememberPickSheetState() =
    rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )

@Composable
private fun PickSheetHeader(
    eyebrow: String,
    track: TrackUi,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TimbreArtwork(
            artworkUri = track.artworkUri,
            contentDescription = track.title,
            decodeSizePx = ARTWORK_DECODE_PX,
            glyphSeed = track.glyphSeed,
            shapeOverride = RoundedCornerShape(14.dp),
            modifier = Modifier.size(52.dp),
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = eyebrow,
                style = MaterialTheme.typography.labelSmall,
                letterSpacing = 1.4.sp,
                color = colorScheme.onSurfaceVariant,
            )
            Text(
                text = track.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = track.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        SheetCloseButton(onClick = onClose)
    }
}

@Composable
private fun MergeSearchBar(onQueryChange: (String) -> Unit, modifier: Modifier = Modifier) {
    val colorScheme = MaterialTheme.colorScheme
    val searchState = rememberTextFieldState()
    val latestOnQueryChange = rememberUpdatedState(onQueryChange)
    LaunchedEffect(searchState) {
        snapshotFlow { searchState.text.toString() }
            .collect { query -> latestOnQueryChange.value(query) }
    }
    Row(
        modifier =
            modifier
                .fillMaxWidth()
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
                                stringResource(
                                    I18nRes.string.common_track_merge_search_placeholder,
                                ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onSurfaceVariant,
                        )
                    }
                    innerTextField()
                }
            },
        )
    }
}

@Composable
private fun MergeCandidateList(
    candidates: ImmutableList<TrackUi>,
    query: String,
    onPick: (TrackUi) -> Unit,
) {
    if (candidates.isEmpty()) {
        val messageRes =
            if (query.isBlank()) {
                I18nRes.string.common_track_merge_start_typing
            } else {
                I18nRes.string.common_track_merge_empty
            }
        Box(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(messageRes),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxWidth().heightIn(max = MaxListHeight),
        contentPadding = PaddingValues(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        items(
            items = candidates,
            key = { candidate -> candidate.id.value },
            contentType = { "merge_candidate" },
        ) { candidate ->
            MergeCandidateRow(track = candidate, onClick = { onPick(candidate) })
        }
    }
}

@Composable
private fun MergeCandidateRow(track: TrackUi, onClick: () -> Unit) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier =
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = 4.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TimbreArtwork(
            artworkUri = track.artworkUri,
            contentDescription = null,
            decodeSizePx = ARTWORK_DECODE_PX,
            glyphSeed = track.glyphSeed,
            modifier = Modifier.size(ArtworkSize),
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = track.title,
                style = MaterialTheme.typography.bodyLarge,
                color = colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = track.subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = track.formattedDuration,
            style = MaterialTheme.typography.labelMedium,
            color = colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SplitSourceRow(source: SourceChoiceUi, onClick: () -> Unit) {
    Row(
        modifier =
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = source.label.asString(),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
