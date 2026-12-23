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
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.designsystem.component.PixelIcon
import dev.lscythe.app.timbre.core.designsystem.glyph.GlyphCanvas
import dev.lscythe.app.timbre.core.designsystem.glyph.GlyphDot
import dev.lscythe.app.timbre.core.designsystem.glyph.GlyphPattern
import dev.lscythe.app.timbre.core.designsystem.shape.expressiveGlyphTileColorsFor
import dev.lscythe.app.timbre.core.designsystem.theme.LocalTimbreDarkTheme
import dev.lscythe.app.timbre.core.designsystem.theme.timbreAccentFill
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.asString
import dev.lscythe.app.timbre.core.i18n.home_suggested_another_mood
import dev.lscythe.app.timbre.core.i18n.home_suggested_play
import dev.lscythe.app.timbre.core.i18n.home_suggested_type_album
import dev.lscythe.app.timbre.core.navigation.SharedTransitionHost
import dev.lscythe.app.timbre.core.navigation.sharedAlbumArtwork
import dev.lscythe.app.timbre.core.resources.icons.PlayFilled
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import dev.lscythe.app.timbre.core.ui.artwork.ArtworkKind
import dev.lscythe.app.timbre.core.ui.artwork.GlyphPalette
import dev.lscythe.app.timbre.core.ui.artwork.TimbreArtwork
import dev.lscythe.app.timbre.core.ui.artwork.TimbreArtworkDefaults
import dev.lscythe.app.timbre.core.ui.artwork.rememberTimbreArtworkDefaults
import dev.lscythe.app.timbre.core.ui.model.AlbumUi
import dev.lscythe.app.timbre.feature.home.AlbumRecommendationUi
import dev.lscythe.app.timbre.feature.home.SuggestedMoodCardUi
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import org.jetbrains.compose.resources.stringResource

private const val MAX_RECOMMENDATIONS = 2
private const val RECOMMENDATION_ARTWORK_DECODE_PX = 160
private const val GLYPH_CENTER = 0.5f
private const val GLYPH_CENTER_DOT_RADIUS = 0.085f
private const val GLYPH_OUTER_RING_RADIUS = 0.43f
private const val GLYPH_OUTER_RING_DOT_COUNT = 22
private const val GLYPH_OUTER_RING_DOT_RADIUS = 0.028f
private const val GLYPH_INNER_RING_RADIUS = 0.26f
private const val GLYPH_INNER_RING_DOT_COUNT = 14
private const val GLYPH_INNER_RING_DOT_RADIUS = 0.024f
private const val GLYPH_ROTATION_STEP_RAD = 0.25f
private const val GLYPH_ROTATION_STEP_DEGREES = 45f
private const val GLYPH_ROTATION_DAMPING = 0.7f
private const val GLYPH_ROTATION_STIFFNESS = 260f
private const val MOOD_COPY_ENTER_MS = 200
private const val MOOD_COPY_EXIT_MS = 140
private const val MOOD_COPY_SLIDE_DIVISOR = 5
private const val FULL_CIRCLE_RAD = (2.0 * PI).toFloat()

private val HeroCardShape = RoundedCornerShape(28.dp)
private val RecommendationsCardShape = RoundedCornerShape(24.dp)
private val SecondaryRecommendationArtworkShape = RoundedCornerShape(12.dp)
private val EyebrowDotSize = 8.dp
private val MoodGlyphSize = 76.dp
private val PlayIconSize = 12.dp
private val RecommendationArtworkSize = 48.dp
private val HeroOutlineBorderColor = Color.White.copy(alpha = 0.22f)
private val InnerRingMutedColor = HomeDarkSubtleText.copy(alpha = 0.72f)
private val RecommendationFallbackInkSurface = Color(0xFF1C1B1F)

/**
 * Adaptive time-of-day Suggested section combining the dark mood hero card and stacked contextual
 * album recommendations card.
 */
@Composable
internal fun HomeSuggestedSection(
    sectionTitle: UiText,
    sectionEyebrow: UiText,
    suggestedMood: SuggestedMoodCardUi?,
    recommendations: ImmutableList<AlbumRecommendationUi>,
    sharedTransitionHost: SharedTransitionHost?,
    onPlaySuggestedMood: () -> Unit,
    onCycleMood: () -> Unit,
    onAlbumClick: (AlbumUi) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (suggestedMood == null && recommendations.isEmpty()) return
    val visibleRecommendations =
        remember(recommendations) { recommendations.take(MAX_RECOMMENDATIONS).toImmutableList() }
    val albumDefaults = rememberTimbreArtworkDefaults(ArtworkKind.ALBUM)

    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = HomeHorizontalPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        HomeSectionHeader(title = sectionTitle.asString())
        if (suggestedMood != null) {
            SuggestedMoodHeroCard(
                eyebrow = sectionEyebrow.asString(),
                mood = suggestedMood,
                onPlay = onPlaySuggestedMood,
                onCycleMood = onCycleMood,
            )
        }
        if (visibleRecommendations.isNotEmpty()) {
            SuggestedRecommendationsCard(
                recommendations = visibleRecommendations,
                artworkDefaults = albumDefaults,
                sharedTransitionHost = sharedTransitionHost,
                onAlbumClick = onAlbumClick,
            )
        }
    }
}

@Composable
private fun SuggestedMoodHeroCard(
    eyebrow: String,
    mood: SuggestedMoodCardUi,
    onPlay: () -> Unit,
    onCycleMood: () -> Unit,
) {
    Surface(
        shape = HeroCardShape,
        color = homeHeroDarkSurfaceColor(),
        contentColor = Color.White,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            SuggestedHeroHeaderRow(eyebrow = eyebrow, mood = mood)
            SuggestedHeroActionsRow(onPlay = onPlay, onCycleMood = onCycleMood)
        }
    }
}

@Composable
private fun SuggestedHeroHeaderRow(
    eyebrow: String,
    mood: SuggestedMoodCardUi,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            SuggestedHeroEyebrow(eyebrow = eyebrow)
            AnimatedContent(
                targetState = mood,
                contentKey = { target -> target.mood },
                transitionSpec = {
                    val enter =
                        fadeIn(tween(MOOD_COPY_ENTER_MS)) +
                            slideInVertically(tween(MOOD_COPY_ENTER_MS)) { height ->
                                height / MOOD_COPY_SLIDE_DIVISOR
                            }
                    val exit =
                        fadeOut(tween(MOOD_COPY_EXIT_MS)) +
                            slideOutVertically(tween(MOOD_COPY_EXIT_MS)) { height ->
                                -height / MOOD_COPY_SLIDE_DIVISOR
                            }
                    enter togetherWith exit
                },
                label = "home_mood_copy",
            ) { currentMood ->
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = currentMood.title.asString(),
                        style =
                            MaterialTheme.typography.displaySmall.copy(
                                fontSize = 26.sp,
                                lineHeight = 30.sp,
                                letterSpacing = 1.2.sp,
                            ),
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = currentMood.subtitle.asString(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = HomeDarkSubtleText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        SuggestedHeroConcentricGlyph(
            phaseOffset = mood.mood.ordinal * GLYPH_ROTATION_STEP_RAD,
            targetAngleDegrees = mood.mood.ordinal * GLYPH_ROTATION_STEP_DEGREES,
        )
    }
}

@Composable
private fun SuggestedHeroEyebrow(eyebrow: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier =
                Modifier.size(EyebrowDotSize).clip(CircleShape).background(timbreAccentFill()),
        )
        Text(
            text = eyebrow,
            style =
                MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    letterSpacing = 1.2.sp,
                ),
            color = HomeDarkSubtleText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SuggestedHeroConcentricGlyph(
    phaseOffset: Float,
    targetAngleDegrees: Float,
) {
    val outerGlyph = remember(phaseOffset) { buildOuterHeroGlyph(phaseOffset) }
    val innerGlyph = remember(phaseOffset) { buildInnerHeroGlyph(phaseOffset) }
    val glyphRotation by
        animateFloatAsState(
            targetValue = targetAngleDegrees,
            animationSpec =
                spring(
                    dampingRatio = GLYPH_ROTATION_DAMPING,
                    stiffness = GLYPH_ROTATION_STIFFNESS,
                ),
            label = "home_mood_glyph_rotation",
        )

    Box(
        modifier = Modifier.size(MoodGlyphSize).graphicsLayer { rotationZ = glyphRotation },
    ) {
        GlyphCanvas(
            pattern = outerGlyph,
            dotColor = Color.White,
            accentColor = timbreAccentFill(),
            containerColor = Color.Transparent,
            modifier = Modifier.matchParentSize(),
        )
        GlyphCanvas(
            pattern = innerGlyph,
            dotColor = InnerRingMutedColor,
            accentColor = timbreAccentFill(),
            containerColor = Color.Transparent,
            modifier = Modifier.matchParentSize(),
        )
    }
}

@Composable
private fun SuggestedHeroActionsRow(
    onPlay: () -> Unit,
    onCycleMood: () -> Unit,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Surface(
            onClick = onPlay,
            shape = CircleShape,
            color = timbreAccentFill(),
            contentColor = Color.White,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 22.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PixelIcon(
                    imageVector = TimbreIcons.PlayFilled,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(PlayIconSize),
                )
                Text(
                    text = stringResource(I18nRes.string.home_suggested_play),
                    style =
                        MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp,
                        ),
                    color = Color.White,
                    maxLines = 1,
                )
            }
        }
        Surface(
            onClick = onCycleMood,
            shape = CircleShape,
            color = Color.Transparent,
            contentColor = Color.White,
            border = BorderStroke(1.dp, HeroOutlineBorderColor),
        ) {
            Text(
                text = stringResource(I18nRes.string.home_suggested_another_mood),
                style =
                    MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 1.2.sp,
                    ),
                color = Color.White,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            )
        }
    }
}

@Composable
private fun SuggestedRecommendationsCard(
    recommendations: ImmutableList<AlbumRecommendationUi>,
    artworkDefaults: TimbreArtworkDefaults,
    sharedTransitionHost: SharedTransitionHost?,
    onAlbumClick: (AlbumUi) -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = RecommendationsCardShape,
        color = homeCardSurfaceColor(),
        contentColor = colorScheme.onSurface,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            recommendations.forEachIndexed { index, recommendation ->
                SuggestedRecommendationRow(
                    recommendation = recommendation,
                    isPrimaryShape = index == 0,
                    artworkDefaults = artworkDefaults,
                    sharedTransitionHost = sharedTransitionHost,
                    onClick = { onAlbumClick(recommendation.album) },
                )
                if (index < recommendations.lastIndex) {
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = colorScheme.outlineVariant.copy(alpha = 0.45f),
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SuggestedRecommendationRow(
    recommendation: AlbumRecommendationUi,
    isPrimaryShape: Boolean,
    artworkDefaults: TimbreArtworkDefaults,
    sharedTransitionHost: SharedTransitionHost?,
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val album = recommendation.album
    val artworkShape = if (isPrimaryShape) CircleShape else SecondaryRecommendationArtworkShape

    Row(
        modifier =
            Modifier.fillMaxWidth()
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        SuggestedRecommendationArtwork(
            album = album,
            artworkShape = artworkShape,
            artworkDefaults = artworkDefaults,
            sharedTransitionHost = sharedTransitionHost,
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = album.title,
                style =
                    MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                color = colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = recommendation.reasonText.asString(),
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = stringResource(I18nRes.string.home_suggested_type_album),
            style =
                MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    letterSpacing = 1.sp,
                ),
            color = colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@Composable
private fun SuggestedRecommendationArtwork(
    album: AlbumUi,
    artworkShape: Shape,
    artworkDefaults: TimbreArtworkDefaults,
    sharedTransitionHost: SharedTransitionHost?,
) {
    val isDarkTheme = LocalTimbreDarkTheme.current
    val tileColors =
        remember(album.title, isDarkTheme) {
            expressiveGlyphTileColorsFor(seed = album.title, isDarkTheme = isDarkTheme)
        }
    val isContrastSwapNeeded = !isDarkTheme && tileColors.containerColor == Color.White
    val containerColor =
        if (isContrastSwapNeeded) RecommendationFallbackInkSurface else tileColors.containerColor
    val dotColor = if (isContrastSwapNeeded) Color.White else tileColors.dotColor

    TimbreArtwork(
        artworkUri = album.artworkUri,
        contentDescription = null,
        decodeSizePx = RECOMMENDATION_ARTWORK_DECODE_PX,
        glyphSeed = album.title,
        shapeOverride = artworkShape,
        containerColorOverride = containerColor,
        glyphPaletteOverride =
            GlyphPalette(dotColor = dotColor, accentColor = tileColors.accentColor),
        defaults = artworkDefaults,
        modifier =
            Modifier.size(RecommendationArtworkSize)
                .sharedAlbumArtwork(
                    albumId = album.id.value,
                    host = sharedTransitionHost,
                ),
    )
}

private fun buildOuterHeroGlyph(phaseOffset: Float): GlyphPattern {
    val dots = buildList {
        add(
            GlyphDot(
                x = GLYPH_CENTER,
                y = GLYPH_CENTER,
                radius = GLYPH_CENTER_DOT_RADIUS,
                isAccent = true,
            ),
        )
        for (index in 0 until GLYPH_OUTER_RING_DOT_COUNT) {
            val angle = phaseOffset + FULL_CIRCLE_RAD * index / GLYPH_OUTER_RING_DOT_COUNT
            add(
                GlyphDot(
                    x = GLYPH_CENTER + cos(angle) * GLYPH_OUTER_RING_RADIUS,
                    y = GLYPH_CENTER + sin(angle) * GLYPH_OUTER_RING_RADIUS,
                    radius = GLYPH_OUTER_RING_DOT_RADIUS,
                    isAccent = false,
                ),
            )
        }
    }
    return GlyphPattern(dots = dots.toImmutableList())
}

private fun buildInnerHeroGlyph(phaseOffset: Float): GlyphPattern {
    val dots =
        List(GLYPH_INNER_RING_DOT_COUNT) { index ->
            val angle = -phaseOffset + FULL_CIRCLE_RAD * index / GLYPH_INNER_RING_DOT_COUNT
            GlyphDot(
                x = GLYPH_CENTER + cos(angle) * GLYPH_INNER_RING_RADIUS,
                y = GLYPH_CENTER + sin(angle) * GLYPH_INNER_RING_RADIUS,
                radius = GLYPH_INNER_RING_DOT_RADIUS,
                isAccent = false,
            )
        }
    return GlyphPattern(dots = dots.toImmutableList())
}
