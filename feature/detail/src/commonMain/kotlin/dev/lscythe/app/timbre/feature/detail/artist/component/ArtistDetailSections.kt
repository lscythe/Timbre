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

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.designsystem.shape.ExpressiveShapeRole
import dev.lscythe.app.timbre.core.designsystem.shape.rememberExpressiveGlyphTileColors
import dev.lscythe.app.timbre.core.designsystem.shape.rememberExpressiveShape
import dev.lscythe.app.timbre.core.designsystem.theme.LocalTimbreDarkTheme
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.asString
import dev.lscythe.app.timbre.core.i18n.detail_action_see_all_chevron
import dev.lscythe.app.timbre.core.i18n.detail_artist_empty_discography
import dev.lscythe.app.timbre.core.i18n.detail_artist_empty_popular
import dev.lscythe.app.timbre.core.i18n.detail_artist_latest_release
import dev.lscythe.app.timbre.core.i18n.detail_artist_section_discography
import dev.lscythe.app.timbre.core.i18n.detail_artist_section_popular
import dev.lscythe.app.timbre.core.i18n.detail_cd_more_options_for_track
import dev.lscythe.app.timbre.core.i18n.detail_cd_play_item
import dev.lscythe.app.timbre.core.model.AlbumId
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.navigation.SharedTransitionHost
import dev.lscythe.app.timbre.core.navigation.sharedAlbumArtwork
import dev.lscythe.app.timbre.core.ui.artwork.GlyphPalette
import dev.lscythe.app.timbre.core.ui.artwork.TimbreArtwork
import dev.lscythe.app.timbre.core.ui.model.TrackUi
import dev.lscythe.app.timbre.core.ui.track.AlbumQuickPlayButton
import dev.lscythe.app.timbre.core.ui.trackoptions.TrackMoreVertButton
import dev.lscythe.app.timbre.feature.detail.artist.ArtistPopularTrackUi
import dev.lscythe.app.timbre.feature.detail.artist.DiscographyFilter
import dev.lscythe.app.timbre.feature.detail.artist.labelRes
import dev.lscythe.app.timbre.feature.detail.common.ArtistReleaseUi
import kotlinx.collections.immutable.ImmutableList
import org.jetbrains.compose.resources.stringResource

private const val LATEST_RELEASE_DECODE_PX = 256
private const val DISCOGRAPHY_DECODE_PX = 384
private val DarkCardLightMode = Color(0xFF151518)
private val DarkCardDarkMode = Color(0xFF16161A)
private val DarkCardArtContainer = Color(0xFF232327)
private val DarkCardMutedText = Color(0x99FFFFFF)
private val LatestReleaseCardRadius = 24.dp
private val LatestReleaseArtSize = 84.dp
private val DiscographyTileSize = 156.dp

@Composable
internal fun ArtistPopularSection(
    tracks: ImmutableList<ArtistPopularTrackUi>,
    showSeeAll: Boolean,
    currentlyPlayingTrackId: TrackId?,
    onTrackClick: (TrackId) -> Unit,
    onTrackMoreClick: (TrackUi) -> Unit,
    onSeeAllSongs: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
        ArtistSectionHeaderRow(
            title = stringResource(I18nRes.string.detail_artist_section_popular),
            showSeeAll = showSeeAll,
            onSeeAll = onSeeAllSongs,
        )
        Spacer(modifier = Modifier.height(10.dp))

        if (tracks.isEmpty()) {
            Text(
                text = stringResource(I18nRes.string.detail_artist_empty_popular),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            return
        }

        tracks.forEachIndexed { index, item ->
            val isCurrent = item.track.id == currentlyPlayingTrackId
            PopularTrackRow(
                item = item,
                isCurrent = isCurrent,
                onClick = { onTrackClick(item.track.id) },
                onMoreClick = { onTrackMoreClick(item.track) },
            )
            if (index < tracks.lastIndex) {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                    thickness = 0.75.dp,
                )
            }
        }
    }
}

@Composable
private fun ArtistSectionHeaderRow(
    title: String,
    showSeeAll: Boolean,
    onSeeAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (showSeeAll) {
            Text(
                text = stringResource(I18nRes.string.detail_action_see_all_chevron),
                style =
                    MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        textDecoration = TextDecoration.Underline,
                    ),
                color = MaterialTheme.colorScheme.onSurface,
                modifier =
                    Modifier.clip(RoundedCornerShape(6.dp))
                        .clickable(role = Role.Button, onClick = onSeeAll)
                        .padding(horizontal = 4.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
private fun PopularTrackRow(
    item: ArtistPopularTrackUi,
    isCurrent: Boolean,
    onClick: () -> Unit,
    onMoreClick: () -> Unit,
) {
    Row(
        modifier =
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable(role = Role.Button, onClick = onClick)
                .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = item.rank.toString(),
            style = MaterialTheme.typography.labelMedium,
            color =
                if (isCurrent) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            textAlign = TextAlign.Center,
            modifier = Modifier.width(28.dp),
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = item.track.title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                color =
                    if (isCurrent) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = item.albumSubtitle.asString(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (item.formattedPlayCount != null) {
                Text(
                    text = item.formattedPlayCount,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "·",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.outlineVariant,
                )
            }
            Text(
                text = item.track.formattedDuration,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TrackMoreVertButton(
                contentDescription =
                    stringResource(
                        I18nRes.string.detail_cd_more_options_for_track,
                        item.track.title,
                    ),
                onClick = onMoreClick,
            )
        }
    }
}

@Composable
internal fun ArtistLatestReleaseCard(
    release: ArtistReleaseUi,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalTimbreDarkTheme.current
    val cardColor = if (isDark) DarkCardDarkMode else DarkCardLightMode
    val cardBorder = if (isDark) BorderStroke(1.dp, Color(0x1AFFFFFF)) else null

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(LatestReleaseCardRadius),
        color = cardColor,
        border = cardBorder,
        modifier = modifier.fillMaxWidth().padding(horizontal = 20.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            TimbreArtwork(
                artworkUri = release.artworkUri,
                contentDescription = release.title,
                decodeSizePx = LATEST_RELEASE_DECODE_PX,
                glyphSeed = release.title,
                shapeOverride = RoundedCornerShape(16.dp),
                containerColorOverride = DarkCardArtContainer,
                glyphPaletteOverride =
                    GlyphPalette(
                        dotColor = Color.White,
                        accentColor = MaterialTheme.colorScheme.primary,
                    ),
                modifier = Modifier.size(LatestReleaseArtSize),
            )
            LatestReleaseMetaColumn(release = release, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun LatestReleaseMetaColumn(
    release: ArtistReleaseUi,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier =
                    Modifier.size(6.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
            )
            Text(
                text = stringResource(I18nRes.string.detail_artist_latest_release),
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                color = DarkCardMutedText,
            )
        }
        Text(
            text = release.title.uppercase(),
            style = MaterialTheme.typography.displaySmall.copy(fontSize = 22.sp),
            color = Color.White,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = release.metaLine.asString(),
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
            color = DarkCardMutedText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun ArtistDiscographySection(
    releases: ImmutableList<ArtistReleaseUi>,
    showSeeAll: Boolean,
    selectedFilter: DiscographyFilter,
    onSelectFilter: (DiscographyFilter) -> Unit,
    onReleaseClick: (AlbumId) -> Unit,
    onQuickPlayRelease: (AlbumId) -> Unit,
    onSeeAllAlbums: () -> Unit,
    sharedTransitionHost: SharedTransitionHost?,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        ArtistSectionHeaderRow(
            title = stringResource(I18nRes.string.detail_artist_section_discography),
            showSeeAll = showSeeAll,
            onSeeAll = onSeeAllAlbums,
            modifier = Modifier.padding(horizontal = 20.dp),
        )
        Spacer(modifier = Modifier.height(12.dp))

        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(items = DiscographyFilter.entries, key = { filter -> filter.name }) { filter ->
                DiscographyFilterPill(
                    label = stringResource(filter.labelRes()),
                    isSelected = filter == selectedFilter,
                    onClick = { onSelectFilter(filter) },
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (releases.isEmpty()) {
            Text(
                text = stringResource(I18nRes.string.detail_artist_empty_discography),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp),
            )
        } else {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                items(items = releases, key = { release -> release.id.value }) { release ->
                    DiscographyReleaseCard(
                        release = release,
                        sharedTransitionHost = sharedTransitionHost,
                        onClick = { onReleaseClick(release.id) },
                        onQuickPlay = { onQuickPlayRelease(release.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun DiscographyFilterPill(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val containerColor = if (isSelected) MaterialTheme.colorScheme.onSurface else Color.Transparent
    val contentColor =
        if (isSelected) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.onSurface
    val dotColor =
        if (isSelected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
        }

    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = containerColor,
        contentColor = contentColor,
        border = if (isSelected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(dotColor))
            Text(
                text = label,
                style =
                    MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                    ),
            )
        }
    }
}

@Composable
private fun DiscographyReleaseCard(
    release: ArtistReleaseUi,
    sharedTransitionHost: SharedTransitionHost?,
    onClick: () -> Unit,
    onQuickPlay: () -> Unit,
) {
    val shape = rememberExpressiveShape(seed = release.title, role = ExpressiveShapeRole.ALBUM)
    val tileColors = rememberExpressiveGlyphTileColors(release.title)

    val interactionSource = remember { MutableInteractionSource() }

    Column(
        modifier =
            Modifier.width(DiscographyTileSize)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClick = onClick,
                ),
    ) {
        Box(modifier = Modifier.size(DiscographyTileSize)) {
            TimbreArtwork(
                artworkUri = release.artworkUri,
                contentDescription = release.title,
                decodeSizePx = DISCOGRAPHY_DECODE_PX,
                glyphSeed = release.title,
                shapeOverride = shape,
                containerColorOverride = tileColors.containerColor,
                glyphPaletteOverride =
                    GlyphPalette(
                        dotColor = tileColors.dotColor,
                        accentColor = tileColors.accentColor,
                    ),
                modifier =
                    Modifier.matchParentSize()
                        .sharedAlbumArtwork(
                            albumId = release.id.value,
                            host = sharedTransitionHost,
                        )
                        .clip(shape)
                        .indication(interactionSource = interactionSource, indication = ripple()),
            )
            AlbumQuickPlayButton(
                contentDescription =
                    stringResource(I18nRes.string.detail_cd_play_item, release.title),
                onClick = onQuickPlay,
                modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp),
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = release.title,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = release.metaLine.asString(),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
