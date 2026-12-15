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

package dev.lscythe.app.timbre.feature.library.sections

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import dev.lscythe.app.timbre.core.designsystem.shape.ExpressiveShapeRole
import dev.lscythe.app.timbre.core.designsystem.shape.expressiveGlyphTileColorsFor
import dev.lscythe.app.timbre.core.designsystem.shape.rememberExpressiveShape
import dev.lscythe.app.timbre.core.designsystem.theme.LocalTimbreDarkTheme
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.asString
import dev.lscythe.app.timbre.core.i18n.common_playlist_count
import dev.lscythe.app.timbre.core.i18n.common_playlist_new_title
import dev.lscythe.app.timbre.core.i18n.common_song_count
import dev.lscythe.app.timbre.core.i18n.common_subgenre_count
import dev.lscythe.app.timbre.core.i18n.library_cd_collapse_genre
import dev.lscythe.app.timbre.core.i18n.library_cd_expand_genre
import dev.lscythe.app.timbre.core.i18n.library_playlist_made_by_saved
import dev.lscythe.app.timbre.core.i18n.library_playlist_made_by_you
import dev.lscythe.app.timbre.core.i18n.library_playlists_empty_body
import dev.lscythe.app.timbre.core.i18n.library_playlists_empty_title
import dev.lscythe.app.timbre.core.navigation.SharedTransitionHost
import dev.lscythe.app.timbre.core.navigation.sharedPlaylistArtwork
import dev.lscythe.app.timbre.core.resources.icons.ChevronRight
import dev.lscythe.app.timbre.core.resources.icons.Minus
import dev.lscythe.app.timbre.core.resources.icons.Plus
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import dev.lscythe.app.timbre.core.ui.PlaylistCoverArtwork
import dev.lscythe.app.timbre.core.ui.TrackScrollJank
import dev.lscythe.app.timbre.core.ui.model.PlaylistGenreGroupUi
import dev.lscythe.app.timbre.core.ui.model.PlaylistSubgenreGroupUi
import dev.lscythe.app.timbre.core.ui.model.PlaylistUi
import dev.lscythe.app.timbre.feature.library.PlaylistSortOrder
import dev.lscythe.app.timbre.feature.library.labelRes
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableSet
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private const val PLAYLIST_GENRE_CONTENT_TYPE = "playlist_genre"
private val AccordionCornerRadius = 24.dp
private val AccordionPadding = 16.dp
private val GenreBadgeSize = 42.dp
private val GenreBadgeDotSize = 10.dp
private val ToggleButtonSize = 36.dp
private val ToggleIconSize = 16.dp
private val PlaylistItemBadgeSize = 44.dp
private val ByYouDotSize = 6.dp
private val ChevronSize = 14.dp
private val PlaylistCardSpacing = 12.dp
private val SectionHorizontalPadding = 16.dp

@Composable
internal fun LibraryPlaylistsSection(
    groups: ImmutableList<PlaylistGenreGroupUi>,
    flatPlaylists: ImmutableList<PlaylistUi>,
    totalPlaylistCount: Int,
    sortOrder: PlaylistSortOrder,
    expandedGenreKeys: ImmutableSet<String>,
    onToggleGenre: (String) -> Unit,
    onPlaylistClick: (PlaylistUi) -> Unit,
    onOpenFilter: () -> Unit,
    onCreatePlaylist: () -> Unit,
    modifier: Modifier = Modifier,
    sharedTransitionHost: SharedTransitionHost? = null,
) {
    val listState = rememberLazyListState()
    TrackScrollJank(scrollableState = listState, stateName = "library:playlists")

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding =
            PaddingValues(
                start = SectionHorizontalPadding,
                end = SectionHorizontalPadding,
                top = 8.dp,
                bottom = 96.dp,
            ),
        verticalArrangement = Arrangement.spacedBy(PlaylistCardSpacing),
    ) {
        item(key = "playlists_sub_header", contentType = "sub_header") {
            LibrarySubHeaderRow(
                primaryLabel =
                    pluralStringResource(
                            I18nRes.plurals.common_playlist_count,
                            totalPlaylistCount,
                            totalPlaylistCount,
                        )
                        .uppercase(),
                secondaryLabel = stringResource(sortOrder.labelRes()),
                onOpenFilter = onOpenFilter,
                modifier = Modifier.padding(bottom = 4.dp),
            )
        }

        if (flatPlaylists.isEmpty()) {
            item(key = "playlists_empty", contentType = "empty") {
                EmptyPlaylistsCard(onCreatePlaylist = onCreatePlaylist)
            }
        } else if (sortOrder == PlaylistSortOrder.BY_GENRE) {
            items(
                items = groups,
                key = { group -> "genre_${group.key}" },
                contentType = { PLAYLIST_GENRE_CONTENT_TYPE },
            ) { group ->
                PlaylistGenreAccordionCard(
                    group = group,
                    isExpanded = group.key in expandedGenreKeys,
                    onToggleExpand = { onToggleGenre(group.key) },
                    onPlaylistClick = onPlaylistClick,
                    sharedTransitionHost = sharedTransitionHost,
                )
            }
            item(key = "create_playlist_action", contentType = "action") {
                NewPlaylistActionRow(onClick = onCreatePlaylist)
            }
        } else {
            item(key = "flat_playlists_card", contentType = "flat_playlists") {
                FlatPlaylistsCard(
                    playlists = flatPlaylists,
                    onPlaylistClick = onPlaylistClick,
                    sharedTransitionHost = sharedTransitionHost,
                )
            }
            item(key = "create_playlist_action", contentType = "action") {
                NewPlaylistActionRow(onClick = onCreatePlaylist)
            }
        }
    }
}

@Composable
private fun FlatPlaylistsCard(
    playlists: ImmutableList<PlaylistUi>,
    onPlaylistClick: (PlaylistUi) -> Unit,
    sharedTransitionHost: SharedTransitionHost?,
) {
    val cardColor =
        if (LocalTimbreDarkTheme.current) {
            MaterialTheme.colorScheme.surfaceContainerLow
        } else {
            MaterialTheme.colorScheme.surface
        }
    Surface(
        shape = RoundedCornerShape(AccordionCornerRadius),
        color = cardColor,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(AccordionPadding),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            playlists.forEach { playlist ->
                PlaylistAccordionItemRow(
                    playlist = playlist,
                    sharedTransitionHost = sharedTransitionHost,
                    onClick = { onPlaylistClick(playlist) },
                )
            }
        }
    }
}

@Composable
internal fun PlaylistGenreAccordionCard(
    group: PlaylistGenreGroupUi,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onPlaylistClick: (PlaylistUi) -> Unit,
    modifier: Modifier = Modifier,
    sharedTransitionHost: SharedTransitionHost? = null,
) {
    val isDarkTheme = LocalTimbreDarkTheme.current
    val cardColor =
        if (isDarkTheme) {
            MaterialTheme.colorScheme.surfaceContainerLow
        } else {
            MaterialTheme.colorScheme.surface
        }

    Surface(
        shape = RoundedCornerShape(AccordionCornerRadius),
        color = cardColor,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(AccordionPadding)) {
            PlaylistGenreHeaderRow(
                group = group,
                isExpanded = isExpanded,
                onToggleExpand = onToggleExpand,
            )

            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    group.subgenres.forEach { subgenre ->
                        PlaylistSubgenreBlock(
                            subgenre = subgenre,
                            sharedTransitionHost = sharedTransitionHost,
                            onPlaylistClick = onPlaylistClick,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaylistGenreHeaderRow(
    group: PlaylistGenreGroupUi,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
) {
    val genreLabel = group.genreNameText.asString()
    Row(
        modifier =
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable(role = Role.Button, onClick = onToggleExpand),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        GenreExpressiveBadge(seed = group.key)
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = genreLabel,
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 18.sp),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val playlistsPart =
                pluralStringResource(
                        I18nRes.plurals.common_playlist_count,
                        group.playlistCount,
                        group.playlistCount,
                    )
                    .uppercase()
            val subgenresPart =
                pluralStringResource(
                        I18nRes.plurals.common_subgenre_count,
                        group.subgenreCount,
                        group.subgenreCount,
                    )
                    .uppercase()
            Text(
                text = "$playlistsPart · $subgenresPart",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        GenreExpandToggleButton(
            genreName = genreLabel,
            isExpanded = isExpanded,
            onClick = onToggleExpand,
        )
    }
}

@Composable
private fun GenreExpandToggleButton(
    genreName: String,
    isExpanded: Boolean,
    onClick: () -> Unit,
) {
    val containerColor =
        if (isExpanded) {
            MaterialTheme.colorScheme.onSurface
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        }
    val contentColor =
        if (isExpanded) {
            MaterialTheme.colorScheme.surface
        } else {
            MaterialTheme.colorScheme.onSurface
        }
    val toggleLabel =
        stringResource(
            if (isExpanded) {
                I18nRes.string.library_cd_collapse_genre
            } else {
                I18nRes.string.library_cd_expand_genre
            },
            genreName,
        )

    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = containerColor,
        contentColor = contentColor,
        modifier = Modifier.size(ToggleButtonSize),
    ) {
        Box(contentAlignment = Alignment.Center) {
            PixelIcon(
                imageVector = if (isExpanded) TimbreIcons.Minus else TimbreIcons.Plus,
                contentDescription = toggleLabel,
                modifier = Modifier.size(ToggleIconSize),
            )
        }
    }
}

@Composable
private fun PlaylistSubgenreBlock(
    subgenre: PlaylistSubgenreGroupUi,
    sharedTransitionHost: SharedTransitionHost?,
    onPlaylistClick: (PlaylistUi) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = "···  ${subgenre.labelText.asString()}",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        subgenre.playlists.forEach { playlist ->
            PlaylistAccordionItemRow(
                playlist = playlist,
                sharedTransitionHost = sharedTransitionHost,
                onClick = { onPlaylistClick(playlist) },
            )
        }
    }
}

@Composable
private fun PlaylistAccordionItemRow(
    playlist: PlaylistUi,
    sharedTransitionHost: SharedTransitionHost?,
    onClick: () -> Unit,
) {
    Row(
        modifier =
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable(role = Role.Button, onClick = onClick)
                .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        PlaylistCoverArtwork(
            playlistName = playlist.name,
            artworkUri = playlist.artworkUri,
            modifier =
                Modifier.size(PlaylistItemBadgeSize)
                    .sharedPlaylistArtwork(
                        playlistId = playlist.id.value,
                        host = sharedTransitionHost,
                    ),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = playlist.name,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val songLabel =
                pluralStringResource(
                    I18nRes.plurals.common_song_count,
                    playlist.songCount,
                    playlist.songCount,
                )
            Text(
                text = songLabel,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (playlist.isCreatedByYou) {
                Box(
                    modifier =
                        Modifier.size(ByYouDotSize)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                )
                Text(
                    text = stringResource(I18nRes.string.library_playlist_made_by_you),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
            } else {
                Text(
                    text = stringResource(I18nRes.string.library_playlist_made_by_saved),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            PixelIcon(
                imageVector = TimbreIcons.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(ChevronSize),
            )
        }
    }
}

@Composable
private fun GenreExpressiveBadge(seed: String) {
    val isDarkTheme = LocalTimbreDarkTheme.current
    val shape = rememberExpressiveShape(seed = seed, role = ExpressiveShapeRole.GENRE)
    val palette =
        remember(seed, isDarkTheme) {
            expressiveGlyphTileColorsFor(seed = seed, isDarkTheme = isDarkTheme)
        }
    val borderColor = MaterialTheme.colorScheme.outlineVariant
    Surface(
        shape = shape,
        color = palette.containerColor,
        border = BorderStroke(1.dp, borderColor.copy(alpha = 0.35f)),
        modifier = Modifier.size(GenreBadgeSize),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Box(
                modifier =
                    Modifier.size(GenreBadgeDotSize).clip(CircleShape).background(palette.dotColor),
            )
        }
    }
}

@Composable
internal fun EmptyPlaylistsCard(
    onCreatePlaylist: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDarkTheme = LocalTimbreDarkTheme.current
    val cardColor =
        if (isDarkTheme) {
            MaterialTheme.colorScheme.surfaceContainerLow
        } else {
            MaterialTheme.colorScheme.surface
        }

    Surface(
        shape = RoundedCornerShape(AccordionCornerRadius),
        color = cardColor,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(I18nRes.string.library_playlists_empty_title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(I18nRes.string.library_playlists_empty_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(4.dp))
            NewPlaylistActionRow(onClick = onCreatePlaylist)
        }
    }
}

@Composable
private fun NewPlaylistActionRow(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.onSurface,
        contentColor = MaterialTheme.colorScheme.surface,
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PixelIcon(
                imageVector = TimbreIcons.Plus,
                contentDescription = null,
                modifier = Modifier.size(15.dp),
            )
            Text(
                text = stringResource(I18nRes.string.common_playlist_new_title),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            )
        }
    }
}
