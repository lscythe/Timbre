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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.designsystem.shape.ExpressiveShapeRole
import dev.lscythe.app.timbre.core.designsystem.shape.expressiveGlyphTileColorsFor
import dev.lscythe.app.timbre.core.designsystem.shape.rememberExpressiveShape
import dev.lscythe.app.timbre.core.designsystem.theme.LocalTimbreDarkTheme
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.asString
import dev.lscythe.app.timbre.core.i18n.detail_action_see_all
import dev.lscythe.app.timbre.core.i18n.detail_album_empty_tracks
import dev.lscythe.app.timbre.core.i18n.detail_album_more_by_artist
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
import dev.lscythe.app.timbre.feature.detail.album.AlbumTrackRowUi
import dev.lscythe.app.timbre.feature.detail.common.ArtistReleaseUi
import kotlinx.collections.immutable.ImmutableList
import org.jetbrains.compose.resources.stringResource

private const val MORE_RELEASE_DECODE_PX = 384
private val MoreReleaseTileSize = 156.dp

internal fun LazyListScope.albumTracklistItems(
    tracks: ImmutableList<AlbumTrackRowUi>,
    currentlyPlayingTrackId: TrackId?,
    onTrackClick: (TrackId) -> Unit,
    onTrackMoreClick: (TrackUi) -> Unit,
) {
    if (tracks.isEmpty()) {
        item(key = "album_tracks_empty", contentType = "album_tracks_empty") {
            Text(
                text = stringResource(I18nRes.string.detail_album_empty_tracks),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            )
        }
        return
    }
    itemsIndexed(
        items = tracks,
        key = { _, item -> "album_track_${item.track.id.value}" },
        contentType = { _, _ -> "album_track" },
    ) { index, item ->
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
            AlbumTrackRow(
                item = item,
                isCurrent = item.track.id == currentlyPlayingTrackId,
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
private fun AlbumTrackRow(
    item: AlbumTrackRowUi,
    isCurrent: Boolean,
    onClick: () -> Unit,
    onMoreClick: () -> Unit,
) {
    val activeColor = MaterialTheme.colorScheme.primary
    Row(
        modifier =
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable(role = Role.Button, onClick = onClick)
                .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = item.displayNumber.toString(),
            style = MaterialTheme.typography.labelMedium,
            color = if (isCurrent) activeColor else MaterialTheme.colorScheme.onSurfaceVariant,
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
                color = if (isCurrent) activeColor else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = item.track.artistDisplayName,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = item.track.formattedDuration,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        TrackMoreVertButton(
            contentDescription =
                stringResource(I18nRes.string.detail_cd_more_options_for_track, item.track.title),
            onClick = onMoreClick,
        )
    }
}

@Composable
internal fun AlbumReleaseFooter(
    primaryLine: String,
    secondaryLine: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (primaryLine.isNotEmpty()) {
            Text(
                text = primaryLine,
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (secondaryLine.isNotEmpty()) {
            Text(
                text = secondaryLine,
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
            )
        }
    }
}

@Composable
internal fun MoreByArtistSection(
    artistName: String,
    releases: ImmutableList<ArtistReleaseUi>,
    sharedTransitionHost: SharedTransitionHost?,
    onSeeAll: (() -> Unit)?,
    onOpenAlbum: (AlbumId) -> Unit,
    onQuickPlayAlbum: (AlbumId) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (releases.isEmpty()) return

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(I18nRes.string.detail_album_more_by_artist, artistName),
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (onSeeAll != null) {
                Text(
                    text = stringResource(I18nRes.string.detail_action_see_all),
                    style =
                        MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            textDecoration = TextDecoration.Underline,
                        ),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier =
                        Modifier.clip(RoundedCornerShape(6.dp))
                            .clickable(role = Role.Button, onClick = onSeeAll)
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                )
            }
        }
        Spacer(modifier = Modifier.height(14.dp))

        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            items(items = releases, key = { release -> release.id.value }) { release ->
                MoreReleaseCard(
                    release = release,
                    sharedTransitionHost = sharedTransitionHost,
                    onClick = { onOpenAlbum(release.id) },
                    onQuickPlay = { onQuickPlayAlbum(release.id) },
                )
            }
        }
    }
}

@Composable
private fun MoreReleaseCard(
    release: ArtistReleaseUi,
    sharedTransitionHost: SharedTransitionHost?,
    onClick: () -> Unit,
    onQuickPlay: () -> Unit,
) {
    val shape = rememberExpressiveShape(seed = release.title, role = ExpressiveShapeRole.ALBUM)
    val isDark = LocalTimbreDarkTheme.current
    val tileColors =
        remember(release.title, isDark) {
            expressiveGlyphTileColorsFor(seed = release.title, isDarkTheme = isDark)
        }

    val interactionSource = remember { MutableInteractionSource() }

    Column(
        modifier =
            Modifier.width(MoreReleaseTileSize)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClick = onClick,
                ),
    ) {
        Box(modifier = Modifier.size(MoreReleaseTileSize)) {
            TimbreArtwork(
                artworkUri = release.artworkUri,
                contentDescription = release.title,
                decodeSizePx = MORE_RELEASE_DECODE_PX,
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
