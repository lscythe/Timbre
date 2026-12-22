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

import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.home_action_see_all
import dev.lscythe.app.timbre.core.i18n.home_your_artists_title
import dev.lscythe.app.timbre.core.navigation.SharedTransitionHost
import dev.lscythe.app.timbre.core.navigation.sharedArtistArtwork
import dev.lscythe.app.timbre.core.ui.artwork.ArtworkKind
import dev.lscythe.app.timbre.core.ui.artwork.TimbreArtwork
import dev.lscythe.app.timbre.core.ui.artwork.TimbreArtworkDefaults
import dev.lscythe.app.timbre.core.ui.artwork.rememberTimbreArtworkDefaults
import dev.lscythe.app.timbre.core.ui.model.ArtistUi
import dev.lscythe.app.timbre.core.ui.performance.TrackScrollJank
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import org.jetbrains.compose.resources.stringResource

private const val MAX_HOME_ARTISTS = 10
private const val HOME_ARTIST_DECODE_PX = 256
private const val HOME_ARTIST_CONTENT_TYPE = "home_artist_circle"
private val ArtistAvatarSize = 84.dp
private val ArtistTileWidth = 92.dp
private val ArtistRowGap = 14.dp

/** Horizontal shelf of circular 84dp artist avatars with a `SEE ALL` link. */
@Composable
internal fun HomeArtistsSection(
    artists: ImmutableList<ArtistUi>,
    sharedTransitionHost: SharedTransitionHost?,
    onArtistClick: (ArtistUi) -> Unit,
    onSeeAllClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (artists.isEmpty()) return
    val visibleArtists = remember(artists) { artists.take(MAX_HOME_ARTISTS).toImmutableList() }
    val listState = rememberLazyListState()
    val artistDefaults = rememberTimbreArtworkDefaults(ArtworkKind.ARTIST)
    TrackScrollJank(scrollableState = listState, stateName = "home:artists")

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        HomeSectionHeader(
            title = stringResource(I18nRes.string.home_your_artists_title),
            modifier = Modifier.padding(horizontal = HomeHorizontalPadding),
            trailingContent = {
                HomeUnderlinedAction(
                    text = stringResource(I18nRes.string.home_action_see_all),
                    onClick = onSeeAllClick,
                )
            },
        )
        LazyRow(
            state = listState,
            contentPadding = PaddingValues(horizontal = HomeHorizontalPadding),
            horizontalArrangement = Arrangement.spacedBy(ArtistRowGap),
            modifier = Modifier.fillMaxWidth(),
        ) {
            items(
                items = visibleArtists,
                key = { artist -> artist.id.value },
                contentType = { HOME_ARTIST_CONTENT_TYPE },
            ) { artist ->
                HomeArtistCircleTile(
                    artist = artist,
                    artworkDefaults = artistDefaults,
                    sharedTransitionHost = sharedTransitionHost,
                    onClick = { onArtistClick(artist) },
                )
            }
        }
    }
}

@Composable
private fun HomeArtistCircleTile(
    artist: ArtistUi,
    artworkDefaults: TimbreArtworkDefaults,
    sharedTransitionHost: SharedTransitionHost?,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier =
            Modifier.width(ArtistTileWidth)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClick = onClick,
                ),
    ) {
        TimbreArtwork(
            artworkUri = artist.artworkUri,
            contentDescription = artist.name,
            decodeSizePx = HOME_ARTIST_DECODE_PX,
            glyphSeed = artist.name,
            shapeOverride = CircleShape,
            defaults = artworkDefaults,
            modifier =
                Modifier.size(ArtistAvatarSize)
                    .sharedArtistArtwork(
                        artistId = artist.id.value,
                        host = sharedTransitionHost,
                    )
                    .clip(CircleShape)
                    .indication(interactionSource = interactionSource, indication = ripple()),
        )
        Text(
            text = artist.name,
            style =
                MaterialTheme.typography.bodySmall.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                ),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
