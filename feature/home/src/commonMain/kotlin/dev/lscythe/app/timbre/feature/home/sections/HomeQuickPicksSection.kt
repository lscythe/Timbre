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

package dev.lscythe.app.timbre.feature.home.sections

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.designsystem.component.PixelIcon
import dev.lscythe.app.timbre.core.designsystem.shape.expressiveGlyphTileColorsFor
import dev.lscythe.app.timbre.core.designsystem.theme.LocalTimbreDarkTheme
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.asString
import dev.lscythe.app.timbre.core.i18n.home_quick_picks_eyebrow
import dev.lscythe.app.timbre.core.i18n.home_quick_picks_play_all
import dev.lscythe.app.timbre.core.i18n.home_quick_picks_title
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.resources.icons.PlayFilled
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import dev.lscythe.app.timbre.core.ui.artwork.ArtworkKind
import dev.lscythe.app.timbre.core.ui.artwork.GlyphPalette
import dev.lscythe.app.timbre.core.ui.artwork.TimbreArtwork
import dev.lscythe.app.timbre.core.ui.artwork.TimbreArtworkDefaults
import dev.lscythe.app.timbre.core.ui.artwork.rememberTimbreArtworkDefaults
import dev.lscythe.app.timbre.core.ui.performance.TrackScrollJank
import dev.lscythe.app.timbre.core.ui.track.PlayingArtworkOverlay
import dev.lscythe.app.timbre.core.ui.track.TrackPlaybackState
import dev.lscythe.app.timbre.feature.home.HomeScreenActions
import dev.lscythe.app.timbre.feature.home.QuickPickRowUi
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import org.jetbrains.compose.resources.stringResource

private const val QUICK_PICKS_ROWS_PER_COLUMN = 4
private const val QUICK_PICKS_CONTENT_TYPE = "quick_picks_column"
private val QuickPickColumnWidth = 312.dp
private val QuickPickColumnGap = 12.dp
private val QuickPickRowGap = 8.dp
private val QuickPickArtworkSize = 48.dp
private val QuickPickRowShape = RoundedCornerShape(12.dp)
private val QuickPickArtworkShape = RoundedCornerShape(12.dp)
private val PlayAllIconSize = 12.dp
private val QuickPickBadgeMaxWidth = 112.dp

/** Horizontal 4-row column shelf of Quick Picks tracks with a `PLAY ALL` pill action. */
@Composable
internal fun HomeQuickPicksSection(
    entries: ImmutableList<QuickPickRowUi>,
    activeTrackId: TrackId?,
    isPlaying: Boolean,
    actions: HomeScreenActions,
    modifier: Modifier = Modifier,
) {
    if (entries.isEmpty()) return
    val columns =
        remember(entries) {
            entries
                .chunked(QUICK_PICKS_ROWS_PER_COLUMN)
                .map { group -> group.toImmutableList() }
                .toImmutableList()
        }
    val listState = rememberLazyListState()
    val trackArtworkDefaults = rememberTimbreArtworkDefaults(ArtworkKind.TRACK)
    TrackScrollJank(scrollableState = listState, stateName = "home:quick_picks")

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        HomeSectionHeader(
            title = stringResource(I18nRes.string.home_quick_picks_title),
            subtitle = stringResource(I18nRes.string.home_quick_picks_eyebrow),
            modifier = Modifier.padding(horizontal = HomeHorizontalPadding),
            trailingContent = { QuickPicksPlayAllPill(onClick = actions.onPlayAllQuickPicks) },
        )
        LazyRow(
            state = listState,
            contentPadding = PaddingValues(horizontal = HomeHorizontalPadding),
            horizontalArrangement = Arrangement.spacedBy(QuickPickColumnGap),
            modifier = Modifier.fillMaxWidth(),
        ) {
            items(
                items = columns,
                key = { column -> column.first().track.id.value },
                contentType = { QUICK_PICKS_CONTENT_TYPE },
            ) { columnEntries ->
                QuickPicksColumn(
                    entries = columnEntries,
                    activeTrackId = activeTrackId,
                    isPlaying = isPlaying,
                    artworkDefaults = trackArtworkDefaults,
                    actions = actions,
                )
            }
        }
    }
}

@Composable
private fun QuickPicksPlayAllPill(onClick: () -> Unit) {
    val containerColor = homeInvertedPillContainerColor()
    val contentColor = homeInvertedPillContentColor()
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = containerColor,
        contentColor = contentColor,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PixelIcon(
                imageVector = TimbreIcons.PlayFilled,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(PlayAllIconSize),
            )
            Text(
                text = stringResource(I18nRes.string.home_quick_picks_play_all),
                style =
                    MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                    ),
                color = contentColor,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun QuickPicksColumn(
    entries: ImmutableList<QuickPickRowUi>,
    activeTrackId: TrackId?,
    isPlaying: Boolean,
    artworkDefaults: TimbreArtworkDefaults,
    actions: HomeScreenActions,
) {
    Column(
        modifier = Modifier.width(QuickPickColumnWidth),
        verticalArrangement = Arrangement.spacedBy(QuickPickRowGap),
    ) {
        entries.forEach { entry ->
            val playbackState =
                TrackPlaybackState.of(
                    isCurrent = entry.track.id == activeTrackId,
                    isPlaybackActive = isPlaying,
                )
            QuickPickTrackRow(
                entry = entry,
                playbackState = playbackState,
                artworkDefaults = artworkDefaults,
                onClick = { actions.onPlayQuickPick(entry.track.id) },
                onLongClick = { actions.onTrackMoreClick(entry.track) },
            )
        }
    }
}

@Composable
private fun QuickPickTrackRow(
    entry: QuickPickRowUi,
    playbackState: TrackPlaybackState,
    artworkDefaults: TimbreArtworkDefaults,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val track = entry.track
    val isDarkTheme = LocalTimbreDarkTheme.current
    val tileColors =
        remember(track.glyphSeed, isDarkTheme) {
            expressiveGlyphTileColorsFor(seed = track.glyphSeed, isDarkTheme = isDarkTheme)
        }
    val colorScheme = MaterialTheme.colorScheme
    val titleColor =
        if (playbackState == TrackPlaybackState.INACTIVE) {
            colorScheme.onSurface
        } else {
            colorScheme.primary
        }
    val badgeText = entry.badgeText?.asString()

    Row(
        modifier =
            Modifier.fillMaxWidth()
                .clip(QuickPickRowShape)
                .combinedClickable(
                    role = Role.Button,
                    onClick = onClick,
                    onLongClick = onLongClick,
                )
                .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(modifier = Modifier.size(QuickPickArtworkSize), contentAlignment = Alignment.Center) {
            TimbreArtwork(
                artworkUri = track.artworkUri,
                contentDescription = null,
                glyphSeed = track.glyphSeed,
                shapeOverride = QuickPickArtworkShape,
                containerColorOverride = tileColors.containerColor,
                glyphPaletteOverride =
                    GlyphPalette(
                        dotColor = tileColors.dotColor,
                        accentColor = tileColors.accentColor,
                    ),
                defaults = artworkDefaults,
                modifier = Modifier.matchParentSize(),
            )
            if (playbackState != TrackPlaybackState.INACTIVE) {
                PlayingArtworkOverlay(
                    isPlaying = playbackState == TrackPlaybackState.PLAYING,
                    shape = QuickPickArtworkShape,
                    modifier = Modifier.matchParentSize(),
                )
            }
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            BasicText(
                text = track.title,
                style =
                    MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = titleColor,
                    ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            BasicText(
                text = track.artistDisplayName,
                style =
                    MaterialTheme.typography.bodySmall.copy(
                        color = colorScheme.onSurfaceVariant,
                    ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (!badgeText.isNullOrBlank()) {
            BasicText(
                text = badgeText,
                style =
                    MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        letterSpacing = 0.8.sp,
                        color = colorScheme.onSurfaceVariant,
                    ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = QuickPickBadgeMaxWidth),
            )
        }
    }
}
