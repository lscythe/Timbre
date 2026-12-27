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

package dev.lscythe.app.timbre.feature.search.sections

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.designsystem.component.PixelIcon
import dev.lscythe.app.timbre.core.designsystem.shape.ExpressiveShapeRole
import dev.lscythe.app.timbre.core.designsystem.shape.rememberExpressiveShape
import dev.lscythe.app.timbre.core.designsystem.theme.TimbreShapeTokens
import dev.lscythe.app.timbre.core.designsystem.theme.timbreAccentFill
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.search_cd_play_top_result
import dev.lscythe.app.timbre.core.i18n.search_playlist_by_you
import dev.lscythe.app.timbre.core.i18n.search_song_count
import dev.lscythe.app.timbre.core.i18n.search_top_result_format
import dev.lscythe.app.timbre.core.i18n.search_type_album_upper
import dev.lscythe.app.timbre.core.i18n.search_type_artist_upper
import dev.lscythe.app.timbre.core.i18n.search_type_playlist_upper
import dev.lscythe.app.timbre.core.i18n.search_type_song_upper
import dev.lscythe.app.timbre.core.resources.icons.PlayFilled
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import dev.lscythe.app.timbre.core.ui.artwork.ArtworkKind
import dev.lscythe.app.timbre.core.ui.artwork.TimbreArtwork
import dev.lscythe.app.timbre.core.ui.artwork.rememberTimbreArtworkDefaults
import dev.lscythe.app.timbre.feature.search.SearchTopResultUi
import kotlinx.collections.immutable.ImmutableList
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private const val TOP_RESULT_ARTWORK_DECODE_PX = 200
private val TopResultArtworkSize = 80.dp
private val TopResultArtworkShape = RoundedCornerShape(12.dp)
private val PlayButtonSize = 52.dp
private val PlayButtonShape = RoundedCornerShape(18.dp)
private val PlayIconSize = 20.dp

@Composable
internal fun SearchTopResultCard(
    topResult: SearchTopResultUi,
    highlightTerms: ImmutableList<String>,
    onClick: () -> Unit,
    onPlayClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = timbreAccentFill()
    val typeUpper: String
    val title: String
    val subtitle: String
    val artworkUri: String?
    val glyphSeed: String
    val kind: ArtworkKind

    when (topResult) {
        is SearchTopResultUi.Track -> {
            typeUpper = stringResource(I18nRes.string.search_type_song_upper)
            title = topResult.track.title
            subtitle = topResult.track.subtitle
            artworkUri = topResult.track.artworkUri
            glyphSeed = topResult.track.glyphSeed
            kind = ArtworkKind.TRACK
        }
        is SearchTopResultUi.Artist -> {
            typeUpper = stringResource(I18nRes.string.search_type_artist_upper)
            title = topResult.artist.name
            subtitle =
                pluralStringResource(
                    I18nRes.plurals.search_song_count,
                    topResult.artist.trackCount,
                    topResult.artist.trackCount,
                )
            artworkUri = topResult.artist.artworkUri
            glyphSeed = topResult.artist.name
            kind = ArtworkKind.ARTIST
        }
        is SearchTopResultUi.Album -> {
            typeUpper = stringResource(I18nRes.string.search_type_album_upper)
            title = topResult.album.title
            subtitle =
                listOfNotNull(
                        topResult.album.artistName.takeIf(String::isNotBlank),
                        topResult.album.releaseYear?.toString(),
                    )
                    .joinToString(" · ")
            artworkUri = topResult.album.artworkUri
            glyphSeed = topResult.album.title
            kind = ArtworkKind.ALBUM
        }
        is SearchTopResultUi.Playlist -> {
            typeUpper = stringResource(I18nRes.string.search_type_playlist_upper)
            title = topResult.playlist.name
            subtitle =
                stringResource(
                    I18nRes.string.search_playlist_by_you,
                    topResult.playlist.songCount,
                )
            artworkUri = topResult.playlist.artworkUri
            glyphSeed = topResult.playlist.name
            kind = ArtworkKind.ALBUM
        }
    }

    val defaults = rememberTimbreArtworkDefaults(kind)
    val artworkShape =
        if (topResult is SearchTopResultUi.Artist) {
            rememberExpressiveShape(seed = glyphSeed, role = ExpressiveShapeRole.ARTIST)
        } else {
            TopResultArtworkShape
        }

    Surface(
        onClick = onClick,
        shape = TimbreShapeTokens.ExtraLarge,
        color = searchHeroSurfaceColor(),
        contentColor = Color.White,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            TimbreArtwork(
                artworkUri = artworkUri,
                contentDescription = null,
                decodeSizePx = TOP_RESULT_ARTWORK_DECODE_PX,
                glyphSeed = glyphSeed,
                shapeOverride = artworkShape,
                defaults = defaults,
                modifier = Modifier.size(TopResultArtworkSize),
            )
            TopResultMetaColumn(
                typeUpper = typeUpper,
                title = title,
                subtitle = subtitle,
                highlightTerms = highlightTerms,
                accent = accent,
                modifier = Modifier.weight(1f),
            )
            TopResultPlayButton(accent = accent, onClick = onPlayClick)
        }
    }
}

@Composable
private fun TopResultMetaColumn(
    typeUpper: String,
    title: String,
    subtitle: String,
    highlightTerms: ImmutableList<String>,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = stringResource(I18nRes.string.search_top_result_format, typeUpper),
            style =
                MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    letterSpacing = 1.2.sp,
                ),
            color = accent,
            maxLines = 1,
        )
        Text(
            text =
                buildHighlightedText(
                    text = title,
                    terms = highlightTerms,
                    highlightBackground = accent,
                    highlightForeground = Color.White,
                ),
            style =
                MaterialTheme.typography.displaySmall.copy(
                    fontSize = 22.sp,
                    lineHeight = 24.sp,
                ),
            color = Color.White,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (subtitle.isNotBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = SearchDarkSubtleText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun TopResultPlayButton(accent: Color, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = PlayButtonShape,
        color = accent,
        contentColor = Color.White,
        modifier = Modifier.size(PlayButtonSize),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            PixelIcon(
                imageVector = TimbreIcons.PlayFilled,
                contentDescription = stringResource(I18nRes.string.search_cd_play_top_result),
                tint = Color.White,
                modifier = Modifier.size(PlayIconSize),
            )
        }
    }
}
