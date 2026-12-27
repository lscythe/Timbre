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

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.home_action_see_all
import dev.lscythe.app.timbre.core.i18n.home_albums_empty_revisit
import dev.lscythe.app.timbre.core.i18n.home_albums_empty_saved
import dev.lscythe.app.timbre.core.i18n.home_albums_title
import dev.lscythe.app.timbre.core.i18n.home_cd_play_album
import dev.lscythe.app.timbre.core.navigation.SharedTransitionHost
import dev.lscythe.app.timbre.core.navigation.sharedAlbumArtwork
import dev.lscythe.app.timbre.core.ui.artwork.ArtworkKind
import dev.lscythe.app.timbre.core.ui.artwork.TimbreArtwork
import dev.lscythe.app.timbre.core.ui.artwork.TimbreArtworkDefaults
import dev.lscythe.app.timbre.core.ui.artwork.rememberTimbreArtworkDefaults
import dev.lscythe.app.timbre.core.ui.model.AlbumUi
import dev.lscythe.app.timbre.core.ui.track.AlbumQuickPlayButton
import dev.lscythe.app.timbre.domain.library.curation.HomeAlbumFilter
import dev.lscythe.app.timbre.feature.home.labelRes
import kotlinx.collections.immutable.ImmutableList
import org.jetbrains.compose.resources.stringResource

private const val HOME_ALBUM_COLUMNS = 2
private const val HOME_ALBUM_DECODE_PX = 384
private const val HOME_ALBUM_FILTER_CONTENT_TYPE = "home_album_filter_chip"
private const val HOME_CHIP_COLOR_MS = 180
private const val HOME_SHELF_ENTER_MS = 150
private const val HOME_SHELF_ENTER_DELAY_MS = 50
private const val HOME_SHELF_EXIT_MS = 80
private val AlbumArtworkShape = RoundedCornerShape(22.dp)
private val EmptyHintShape = RoundedCornerShape(20.dp)
private val AlbumColumnGap = 14.dp
private val AlbumRowGap = 18.dp

private data class HomeAlbumsShelfState(
    val filter: HomeAlbumFilter,
    val albums: ImmutableList<AlbumUi>,
)

/** Filterable 2-column Home Albums shelf with `NEW` / `SAVED` / `REVISIT` chips and quick-play. */
@Composable
internal fun HomeAlbumsSection(
    albums: ImmutableList<AlbumUi>,
    selectedFilter: HomeAlbumFilter,
    sharedTransitionHost: SharedTransitionHost?,
    onSelectFilter: (HomeAlbumFilter) -> Unit,
    onAlbumClick: (AlbumUi) -> Unit,
    onPlayAlbum: (AlbumUi) -> Unit,
    onSeeAllClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (albums.isEmpty() && selectedFilter == HomeAlbumFilter.NEW) return
    val albumDefaults = rememberTimbreArtworkDefaults(ArtworkKind.ALBUM)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        HomeSectionHeader(
            title = stringResource(I18nRes.string.home_albums_title),
            modifier = Modifier.padding(horizontal = HomeHorizontalPadding),
            trailingContent = {
                HomeUnderlinedAction(
                    text = stringResource(I18nRes.string.home_action_see_all),
                    onClick = onSeeAllClick,
                )
            },
        )
        HomeAlbumFilterChipsRow(
            selectedFilter = selectedFilter,
            onSelectFilter = onSelectFilter,
        )
        AnimatedContent(
            targetState = HomeAlbumsShelfState(filter = selectedFilter, albums = albums),
            contentKey = { shelf -> shelf.filter },
            transitionSpec = {
                fadeIn(
                    tween(
                        durationMillis = HOME_SHELF_ENTER_MS,
                        delayMillis = HOME_SHELF_ENTER_DELAY_MS,
                        easing = FastOutSlowInEasing,
                    ),
                ) togetherWith
                    fadeOut(
                        tween(durationMillis = HOME_SHELF_EXIT_MS, easing = FastOutSlowInEasing),
                    )
            },
            label = "home_albums_filter",
        ) { shelf ->
            if (shelf.albums.isEmpty()) {
                HomeAlbumsEmptyHint(
                    selectedFilter = shelf.filter,
                    modifier = Modifier.padding(horizontal = HomeHorizontalPadding),
                )
            } else {
                HomeAlbumsShelfGrid(
                    albums = shelf.albums,
                    artworkDefaults = albumDefaults,
                    sharedTransitionHost = sharedTransitionHost,
                    onAlbumClick = onAlbumClick,
                    onPlayAlbum = onPlayAlbum,
                )
            }
        }
    }
}

@Composable
private fun HomeAlbumsShelfGrid(
    albums: ImmutableList<AlbumUi>,
    artworkDefaults: TimbreArtworkDefaults,
    sharedTransitionHost: SharedTransitionHost?,
    onAlbumClick: (AlbumUi) -> Unit,
    onPlayAlbum: (AlbumUi) -> Unit,
) {
    val rows = remember(albums) { albums.chunked(HOME_ALBUM_COLUMNS) }
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = HomeHorizontalPadding),
        verticalArrangement = Arrangement.spacedBy(AlbumRowGap),
    ) {
        rows.forEach { rowAlbums ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AlbumColumnGap),
            ) {
                rowAlbums.forEach { album ->
                    HomeAlbumGridCard(
                        album = album,
                        artworkDefaults = artworkDefaults,
                        sharedTransitionHost = sharedTransitionHost,
                        onClick = { onAlbumClick(album) },
                        onQuickPlay = { onPlayAlbum(album) },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (rowAlbums.size < HOME_ALBUM_COLUMNS) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun HomeAlbumFilterChipsRow(
    selectedFilter: HomeAlbumFilter,
    onSelectFilter: (HomeAlbumFilter) -> Unit,
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = HomeHorizontalPadding),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        items(
            items = HomeAlbumFilter.entries,
            key = HomeAlbumFilter::name,
            contentType = { HOME_ALBUM_FILTER_CONTENT_TYPE },
        ) { filter ->
            HomeAlbumFilterChip(
                label = stringResource(filter.labelRes()),
                isSelected = filter == selectedFilter,
                onClick = { onSelectFilter(filter) },
            )
        }
    }
}

@Composable
private fun HomeAlbumFilterChip(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val containerColor by
        animateColorAsState(
            targetValue = if (isSelected) homeInvertedPillContainerColor() else Color.Transparent,
            animationSpec = tween(HOME_CHIP_COLOR_MS),
            label = "home_album_chip_container",
        )
    val contentColor by
        animateColorAsState(
            targetValue =
                if (isSelected) homeInvertedPillContentColor() else colorScheme.onSurfaceVariant,
            animationSpec = tween(HOME_CHIP_COLOR_MS),
            label = "home_album_chip_content",
        )
    val border = if (isSelected) null else BorderStroke(1.dp, colorScheme.outlineVariant)

    Surface(
        selected = isSelected,
        onClick = onClick,
        shape = CircleShape,
        color = containerColor,
        contentColor = contentColor,
        border = border,
    ) {
        Text(
            text = label,
            style =
                MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    letterSpacing = 1.sp,
                ),
            color = contentColor,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
        )
    }
}

@Composable
private fun HomeAlbumsEmptyHint(
    selectedFilter: HomeAlbumFilter,
    modifier: Modifier = Modifier,
) {
    val messageRes =
        when (selectedFilter) {
            HomeAlbumFilter.SAVED -> I18nRes.string.home_albums_empty_saved
            HomeAlbumFilter.REVISIT -> I18nRes.string.home_albums_empty_revisit
            HomeAlbumFilter.NEW -> null
        } ?: return

    Surface(
        shape = EmptyHintShape,
        color = homeCardSurfaceColor(),
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.fillMaxWidth(),
    ) {
        Text(
            text = stringResource(messageRes),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
        )
    }
}

@Composable
private fun HomeAlbumGridCard(
    album: AlbumUi,
    artworkDefaults: TimbreArtworkDefaults,
    sharedTransitionHost: SharedTransitionHost?,
    onClick: () -> Unit,
    onQuickPlay: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }

    Column(
        modifier =
            modifier.clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
    ) {
        Box(modifier = Modifier.fillMaxWidth().aspectRatio(1f)) {
            TimbreArtwork(
                artworkUri = album.artworkUri,
                contentDescription = album.title,
                decodeSizePx = HOME_ALBUM_DECODE_PX,
                glyphSeed = album.title,
                shapeOverride = AlbumArtworkShape,
                defaults = artworkDefaults,
                modifier =
                    Modifier.matchParentSize()
                        .sharedAlbumArtwork(
                            albumId = album.id.value,
                            host = sharedTransitionHost,
                        )
                        .clip(AlbumArtworkShape)
                        .indication(interactionSource = interactionSource, indication = ripple()),
            )
            AlbumQuickPlayButton(
                contentDescription = stringResource(I18nRes.string.home_cd_play_album, album.title),
                onClick = onQuickPlay,
                modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp),
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = album.title,
            style =
                MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (album.artistName.isNotBlank()) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = album.artistName.uppercase(),
                style =
                    MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        letterSpacing = 0.8.sp,
                    ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
