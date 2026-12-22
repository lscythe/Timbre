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

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import dev.lscythe.app.timbre.core.designsystem.component.sheet.TimbreOptionRow
import dev.lscythe.app.timbre.core.designsystem.component.sheet.TimbreOptionsSheet
import dev.lscythe.app.timbre.core.designsystem.component.sheet.TimbreOptionsSheetSummary
import dev.lscythe.app.timbre.core.designsystem.shape.ExpressiveShapeRole
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.asString
import dev.lscythe.app.timbre.core.i18n.common_track_option_pin_to_speed_dial
import dev.lscythe.app.timbre.core.i18n.common_track_option_radio_badge
import dev.lscythe.app.timbre.core.i18n.detail_artist_option_dont_play
import dev.lscythe.app.timbre.core.i18n.detail_artist_option_genre_map
import dev.lscythe.app.timbre.core.i18n.detail_artist_option_start_mix
import dev.lscythe.app.timbre.core.i18n.detail_option_share
import dev.lscythe.app.timbre.core.i18n.detail_option_shuffle_play
import dev.lscythe.app.timbre.core.i18n.detail_options_title
import dev.lscythe.app.timbre.core.resources.icons.Bookmark
import dev.lscythe.app.timbre.core.resources.icons.Map
import dev.lscythe.app.timbre.core.resources.icons.Radio
import dev.lscythe.app.timbre.core.resources.icons.Share
import dev.lscythe.app.timbre.core.resources.icons.Shuffle
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import dev.lscythe.app.timbre.core.resources.icons.UserX
import dev.lscythe.app.timbre.feature.detail.artist.ArtistDetailAction
import dev.lscythe.app.timbre.feature.detail.artist.ArtistDetailUiState
import dev.lscythe.app.timbre.feature.detail.common.component.ExpressiveSummaryArtwork
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private data class ArtistOptionItem(
    val icon: ImageVector,
    val labelRes: StringResource,
    val trailingBadgeRes: StringResource? = null,
    val isAccentIcon: Boolean = false,
    val action: ArtistDetailAction,
)

@Composable
internal fun ArtistOptionsBottomSheet(
    uiState: ArtistDetailUiState,
    onAction: (ArtistDetailAction) -> Unit,
    onDismiss: () -> Unit,
) {
    TimbreOptionsSheet(
        title = stringResource(I18nRes.string.detail_options_title),
        onDismiss = onDismiss,
        summary = {
            TimbreOptionsSheetSummary(
                title = uiState.artistName,
                subtitle = uiState.collapsedSubtitle.asString(),
                artwork = {
                    ExpressiveSummaryArtwork(
                        seed = uiState.artistName,
                        role = ExpressiveShapeRole.ARTIST,
                        artworkUri = uiState.artworkUri,
                    )
                },
            )
        },
    ) {
        ArtistOptionItems.forEach { item ->
            TimbreOptionRow(
                icon = item.icon,
                label = stringResource(item.labelRes),
                trailingText = item.trailingBadgeRes?.let { stringResource(it) },
                isAccentIcon = item.isAccentIcon,
                onClick = {
                    onDismiss()
                    onAction(item.action)
                },
            )
        }
    }
}

private val ArtistOptionItems: List<ArtistOptionItem> =
    listOf(
        ArtistOptionItem(
            icon = TimbreIcons.Shuffle,
            labelRes = I18nRes.string.detail_option_shuffle_play,
            action = ArtistDetailAction.ShuffleAll,
        ),
        ArtistOptionItem(
            icon = TimbreIcons.Radio,
            labelRes = I18nRes.string.detail_artist_option_start_mix,
            trailingBadgeRes = I18nRes.string.common_track_option_radio_badge,
            isAccentIcon = true,
            action = ArtistDetailAction.StartArtistMix,
        ),
        ArtistOptionItem(
            icon = TimbreIcons.Map,
            labelRes = I18nRes.string.detail_artist_option_genre_map,
            action = ArtistDetailAction.OpenGenreMap,
        ),
        ArtistOptionItem(
            icon = TimbreIcons.Share,
            labelRes = I18nRes.string.detail_option_share,
            action = ArtistDetailAction.ShareArtist,
        ),
        ArtistOptionItem(
            icon = TimbreIcons.Bookmark,
            labelRes = I18nRes.string.common_track_option_pin_to_speed_dial,
            action = ArtistDetailAction.PinToSpeedDial,
        ),
        ArtistOptionItem(
            icon = TimbreIcons.UserX,
            labelRes = I18nRes.string.detail_artist_option_dont_play,
            isAccentIcon = true,
            action = ArtistDetailAction.DontPlayArtist,
        ),
    )
