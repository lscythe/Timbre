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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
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
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.asString
import dev.lscythe.app.timbre.core.i18n.detail_action_read_more
import dev.lscythe.app.timbre.core.i18n.detail_action_show_less
import dev.lscythe.app.timbre.core.i18n.detail_artist_bio_about
import dev.lscythe.app.timbre.core.i18n.detail_artist_genre_map_eyebrow
import dev.lscythe.app.timbre.core.i18n.detail_artist_genre_map_open
import dev.lscythe.app.timbre.core.i18n.detail_artist_section_biography
import dev.lscythe.app.timbre.core.i18n.detail_artist_section_fans_also_like
import dev.lscythe.app.timbre.core.i18n.detail_stat_plays
import dev.lscythe.app.timbre.core.i18n.detail_stat_releases
import dev.lscythe.app.timbre.core.i18n.detail_stat_songs
import dev.lscythe.app.timbre.core.i18n.detail_stat_years
import dev.lscythe.app.timbre.core.navigation.SharedTransitionHost
import dev.lscythe.app.timbre.core.navigation.sharedArtistArtwork
import dev.lscythe.app.timbre.core.ui.GlyphPalette
import dev.lscythe.app.timbre.core.ui.TimbreArtwork
import dev.lscythe.app.timbre.core.ui.model.ArtistUi
import dev.lscythe.app.timbre.feature.detail.artist.ArtistBiographyUi
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.collections.immutable.ImmutableList
import org.jetbrains.compose.resources.stringResource

private const val RELATED_ARTIST_DECODE_PX = 256

private const val BACKGROUND_STAR_COUNT = 38
private const val CLUSTER_STAR_COUNT = 22
private const val ARTIST_PIN_X_FRACTION = 0.45f
private const val ARTIST_PIN_Y_FRACTION = 0.48f
private const val BIO_COLLAPSED_LINES = 4
private const val BIO_EXPAND_MIN_CHARS = 180
private const val HASH_MULTIPLIER = 0x45D9F3B
private const val HASH_SHIFT = 16
private const val POSITIVE_INT_MASK = 0x7FFFFFFF
private const val HASH_BUCKET_COUNT = 10_000
private val GenreMapCardColor = Color(0xFF151518)
private val GenreMapInnerColor = Color(0xFF0E0E11)
private val GenreMapMutedText = Color(0x99FFFFFF)
private val GenreMapCardRadius = 24.dp
private val GenreMapHeight = 168.dp
private val RelatedArtistSize = 108.dp
private val BiographyCardRadius = 24.dp

@Composable
internal fun ArtistGenreMapCard(
    artistName: String,
    clusterLabel: UiText,
    onOpenMap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalTimbreDarkTheme.current
    val cardBorder = if (isDark) BorderStroke(1.dp, Color(0x1AFFFFFF)) else null
    val primaryColor = MaterialTheme.colorScheme.primary
    val resolvedClusterLabel = clusterLabel.asString()
    val seedHash = remember(artistName, clusterLabel) { "$artistName:$clusterLabel".hashCode() }

    Surface(
        onClick = onOpenMap,
        shape = RoundedCornerShape(GenreMapCardRadius),
        color = GenreMapCardColor,
        border = cardBorder,
        modifier = modifier.fillMaxWidth().padding(horizontal = 20.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(I18nRes.string.detail_artist_genre_map_eyebrow),
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                    color = GenreMapMutedText,
                )
                Text(
                    text = stringResource(I18nRes.string.detail_artist_genre_map_open),
                    style =
                        MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            textDecoration = TextDecoration.Underline,
                        ),
                    color = Color.White,
                )
            }

            BoxWithConstraints(
                modifier =
                    Modifier.fillMaxWidth()
                        .height(GenreMapHeight)
                        .clip(RoundedCornerShape(16.dp))
                        .background(GenreMapInnerColor),
            ) {
                val labelStartX = maxWidth * ARTIST_PIN_X_FRACTION + 18.dp
                val labelTopY = maxHeight * ARTIST_PIN_Y_FRACTION - 7.dp

                GenreMapStarfieldCanvas(
                    seedHash = seedHash,
                    accentColor = primaryColor,
                    modifier = Modifier.fillMaxSize(),
                )

                Text(
                    text = artistName.uppercase(),
                    style =
                        MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            letterSpacing = 0.8.sp,
                        ),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.offset(x = labelStartX, y = labelTopY).padding(end = 12.dp),
                )

                Text(
                    text = resolvedClusterLabel,
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp),
                    color = Color(0xCCFFFFFF),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.align(Alignment.BottomStart).padding(12.dp),
                )
            }
        }
    }
}

@Composable
private fun GenreMapStarfieldCanvas(
    seedHash: Int,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val pinX = w * ARTIST_PIN_X_FRACTION
        val pinY = h * ARTIST_PIN_Y_FRACTION

        for (i in 0 until BACKGROUND_STAR_COUNT) {
            val fx = deterministicFraction(seedHash, i * 3 + 1)
            val fy = deterministicFraction(seedHash, i * 3 + 2)
            val radius = (1.8f + deterministicFraction(seedHash, i * 3 + 3) * 1.4f).dp.toPx()
            drawCircle(
                color = Color(0x38FFFFFF),
                radius = radius,
                center = Offset(fx * w, fy * h),
            )
        }

        for (i in 0 until CLUSTER_STAR_COUNT) {
            val angle = deterministicFraction(seedHash, 200 + i * 2) * (2.0 * PI)
            val distFraction = 0.08f + deterministicFraction(seedHash, 201 + i * 2) * 0.34f
            val cx = (pinX + cos(angle).toFloat() * w * distFraction).coerceIn(12f, w - 12f)
            val cy = (pinY + sin(angle).toFloat() * h * distFraction * 1.25f).coerceIn(12f, h - 12f)
            drawCircle(
                color = Color(0xE6FFFFFF),
                radius = 2.6.dp.toPx(),
                center = Offset(cx, cy),
            )
        }

        drawCircle(
            color = accentColor.copy(alpha = 0.28f),
            radius = 15.dp.toPx(),
            center = Offset(pinX, pinY),
        )
        drawCircle(
            color = accentColor,
            radius = 8.dp.toPx(),
            center = Offset(pinX, pinY),
        )
    }
}

private fun deterministicFraction(
    seed: Int,
    step: Int,
): Float {
    var x = seed xor step * HASH_MULTIPLIER
    x = (x ushr HASH_SHIFT xor x) * HASH_MULTIPLIER
    x = (x ushr HASH_SHIFT xor x) * HASH_MULTIPLIER
    x = x ushr HASH_SHIFT xor x
    return (x and POSITIVE_INT_MASK) % HASH_BUCKET_COUNT / HASH_BUCKET_COUNT.toFloat()
}

@Composable
internal fun ArtistFansAlsoLikeSection(
    relatedArtists: ImmutableList<ArtistUi>,
    sharedTransitionHost: SharedTransitionHost?,
    onArtistClick: (ArtistUi) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (relatedArtists.isEmpty()) return

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(I18nRes.string.detail_artist_section_fans_also_like),
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 20.dp),
        )
        Spacer(modifier = Modifier.height(14.dp))

        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            items(items = relatedArtists, key = { artist -> artist.id.value }) { artist ->
                RelatedArtistTile(
                    artist = artist,
                    sharedTransitionHost = sharedTransitionHost,
                    onClick = { onArtistClick(artist) },
                )
            }
        }
    }
}

@Composable
private fun RelatedArtistTile(
    artist: ArtistUi,
    sharedTransitionHost: SharedTransitionHost?,
    onClick: () -> Unit,
) {
    val shape = rememberExpressiveShape(seed = artist.name, role = ExpressiveShapeRole.ARTIST)
    val isDark = LocalTimbreDarkTheme.current
    val tileColors =
        remember(artist.name, isDark) {
            expressiveGlyphTileColorsFor(seed = artist.name, isDarkTheme = isDark)
        }

    val interactionSource = remember { MutableInteractionSource() }

    Column(
        modifier =
            Modifier.width(RelatedArtistSize)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClick = onClick,
                ),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        TimbreArtwork(
            artworkUri = artist.artworkUri,
            contentDescription = artist.name,
            decodeSizePx = RELATED_ARTIST_DECODE_PX,
            glyphSeed = artist.name,
            shapeOverride = shape,
            containerColorOverride = tileColors.containerColor,
            glyphPaletteOverride =
                GlyphPalette(
                    dotColor = tileColors.dotColor,
                    accentColor = tileColors.accentColor,
                ),
            modifier =
                Modifier.size(RelatedArtistSize)
                    .sharedArtistArtwork(artistId = artist.id.value, host = sharedTransitionHost)
                    .clip(shape)
                    .indication(interactionSource = interactionSource, indication = ripple()),
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = artist.name,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun ArtistBiographySection(
    artistName: String,
    biography: ArtistBiographyUi,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(I18nRes.string.detail_artist_section_biography),
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
        )
        ArtistBiographyCard(artistName = artistName, biography = biography)
    }
}

@Composable
private fun ArtistBiographyCard(
    artistName: String,
    biography: ArtistBiographyUi,
) {
    var isExpanded by remember(artistName) { mutableStateOf(false) }
    val cardColor =
        if (LocalTimbreDarkTheme.current) {
            MaterialTheme.colorScheme.surfaceContainerHigh
        } else {
            MaterialTheme.colorScheme.surface
        }

    Surface(
        shape = RoundedCornerShape(BiographyCardRadius),
        color = cardColor,
        border =
            BorderStroke(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
            ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            BiographyEyebrow(artistName = artistName)
            BiographyBodyCopy(
                summaryText = biography.summaryText.asString(),
                isExpanded = isExpanded,
                onToggleExpand = { isExpanded = !isExpanded },
            )
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                thickness = 0.75.dp,
            )
            BiographyStatsRow(biography = biography)
            Text(
                text = biography.sourceCaption.asString(),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
            )
        }
    }
}

@Composable
private fun BiographyEyebrow(artistName: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier =
                Modifier.size(6.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
        )
        Text(
            text = stringResource(I18nRes.string.detail_artist_bio_about, artistName.uppercase()),
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.1.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun BiographyBodyCopy(
    summaryText: String,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = summaryText,
            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = if (isExpanded) Int.MAX_VALUE else BIO_COLLAPSED_LINES,
            overflow = TextOverflow.Ellipsis,
        )
        if (summaryText.length >= BIO_EXPAND_MIN_CHARS) {
            Text(
                text =
                    stringResource(
                        if (isExpanded) {
                            I18nRes.string.detail_action_show_less
                        } else {
                            I18nRes.string.detail_action_read_more
                        },
                    ),
                style =
                    MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        textDecoration = TextDecoration.Underline,
                    ),
                color = MaterialTheme.colorScheme.onSurface,
                modifier =
                    Modifier.clip(RoundedCornerShape(6.dp))
                        .clickable(role = Role.Button, onClick = onToggleExpand)
                        .padding(vertical = 2.dp),
            )
        }
    }
}

@Composable
private fun BiographyStatsRow(biography: ArtistBiographyUi) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        BiographyStatColumn(
            label = stringResource(I18nRes.string.detail_stat_songs),
            value = biography.songCount.toString(),
        )
        BiographyStatColumn(
            label = stringResource(I18nRes.string.detail_stat_releases),
            value = biography.albumCount.toString(),
        )
        BiographyStatColumn(
            label =
                stringResource(
                    if (biography.activeYearsLabel != null) {
                        I18nRes.string.detail_stat_years
                    } else {
                        I18nRes.string.detail_stat_plays
                    },
                ),
            value = biography.activeYearsLabel ?: biography.totalPlays.toString(),
        )
    }
}

@Composable
private fun BiographyStatColumn(
    label: String,
    value: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
