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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.designsystem.shape.PlaylistArtworkSpec
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.asString
import dev.lscythe.app.timbre.core.i18n.home_cd_play_daily_mix
import dev.lscythe.app.timbre.core.i18n.home_daily_mix_title
import dev.lscythe.app.timbre.core.i18n.home_daily_mix_updated_today
import dev.lscythe.app.timbre.core.navigation.SharedTransitionHost
import dev.lscythe.app.timbre.core.navigation.sharedPlaylistArtwork
import dev.lscythe.app.timbre.core.ui.artwork.PlaylistCoverArtwork
import dev.lscythe.app.timbre.core.ui.performance.TrackScrollJank
import dev.lscythe.app.timbre.core.ui.track.AlbumQuickPlayButton
import dev.lscythe.app.timbre.feature.home.DailyMixCardUi
import dev.lscythe.app.timbre.feature.home.HomeScreenActions
import kotlinx.collections.immutable.ImmutableList
import org.jetbrains.compose.resources.stringResource

private const val DAILY_MIX_DECODE_SIZE_PX = 384
private const val DAILY_MIX_CONTENT_TYPE = "daily_mix_card"
private val DailyMixCardWidth = 168.dp
private val DailyMixCardGap = 14.dp

/** Horizontal shelf of deterministic Daily Mix expressive-shape cards. */
@Composable
internal fun HomeDailyMixSection(
    mixes: ImmutableList<DailyMixCardUi>,
    sharedTransitionHost: SharedTransitionHost?,
    actions: HomeScreenActions,
    modifier: Modifier = Modifier,
) {
    if (mixes.isEmpty()) return
    val listState = rememberLazyListState()
    TrackScrollJank(scrollableState = listState, stateName = "home:daily_mix")

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        HomeSectionHeader(
            title = stringResource(I18nRes.string.home_daily_mix_title),
            modifier = Modifier.padding(horizontal = HomeHorizontalPadding),
            trailingContent = {
                Text(
                    text = stringResource(I18nRes.string.home_daily_mix_updated_today),
                    style =
                        MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            letterSpacing = 1.sp,
                        ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            },
        )
        LazyRow(
            state = listState,
            contentPadding = PaddingValues(horizontal = HomeHorizontalPadding),
            horizontalArrangement = Arrangement.spacedBy(DailyMixCardGap),
            modifier = Modifier.fillMaxWidth(),
        ) {
            items(
                items = mixes,
                key = DailyMixCardUi::id,
                contentType = { DAILY_MIX_CONTENT_TYPE },
            ) { mix ->
                DailyMixCard(
                    mix = mix,
                    sharedTransitionHost = sharedTransitionHost,
                    onClick = { actions.onDailyMixClick(mix) },
                    onQuickPlay = { actions.onPlayDailyMix(mix.id) },
                )
            }
        }
    }
}

@Composable
private fun DailyMixCard(
    mix: DailyMixCardUi,
    sharedTransitionHost: SharedTransitionHost?,
    onClick: () -> Unit,
    onQuickPlay: () -> Unit,
) {
    val titleText = mix.title.asString()
    val shape =
        remember(titleText) { PlaylistArtworkSpec.defaultFor(titleText).shape }.toComposeShape()
    val interactionSource = remember { MutableInteractionSource() }

    Column(
        modifier =
            Modifier.width(DailyMixCardWidth)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClick = onClick,
                ),
    ) {
        Box(modifier = Modifier.fillMaxWidth().aspectRatio(1f)) {
            PlaylistCoverArtwork(
                playlistName = titleText,
                artworkUri = mix.artworkUri,
                decodeSizePx = DAILY_MIX_DECODE_SIZE_PX,
                modifier =
                    Modifier.matchParentSize()
                        .sharedPlaylistArtwork(
                            playlistId = mix.id,
                            host = sharedTransitionHost,
                        )
                        .clip(shape)
                        .indication(interactionSource = interactionSource, indication = ripple()),
            )
            AlbumQuickPlayButton(
                contentDescription =
                    stringResource(I18nRes.string.home_cd_play_daily_mix, titleText),
                onClick = onQuickPlay,
                modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp),
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = titleText,
            style =
                MaterialTheme.typography.displaySmall.copy(
                    fontSize = 20.sp,
                    lineHeight = 24.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = mix.subtitle.asString(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
