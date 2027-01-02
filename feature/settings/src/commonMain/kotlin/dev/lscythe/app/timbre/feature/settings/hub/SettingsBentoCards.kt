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

package dev.lscythe.app.timbre.feature.settings.hub

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.designsystem.component.PixelIcon
import dev.lscythe.app.timbre.core.designsystem.theme.LocalTimbreDarkTheme
import dev.lscythe.app.timbre.core.designsystem.theme.timbreAccentFill
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.asString
import dev.lscythe.app.timbre.core.i18n.settings_bento_about_eyebrow
import dev.lscythe.app.timbre.core.i18n.settings_bento_about_status
import dev.lscythe.app.timbre.core.i18n.settings_bento_about_subtitle
import dev.lscythe.app.timbre.core.i18n.settings_bento_appearance_eyebrow
import dev.lscythe.app.timbre.core.i18n.settings_bento_appearance_status
import dev.lscythe.app.timbre.core.i18n.settings_bento_appearance_subtitle
import dev.lscythe.app.timbre.core.i18n.settings_bento_audio_labs_eyebrow
import dev.lscythe.app.timbre.core.i18n.settings_bento_audio_labs_status
import dev.lscythe.app.timbre.core.i18n.settings_bento_audio_labs_subtitle
import dev.lscythe.app.timbre.core.i18n.settings_bento_downloads_eyebrow
import dev.lscythe.app.timbre.core.i18n.settings_bento_downloads_status_saver
import dev.lscythe.app.timbre.core.i18n.settings_bento_downloads_subtitle
import dev.lscythe.app.timbre.core.i18n.settings_bento_radio_home_eyebrow
import dev.lscythe.app.timbre.core.i18n.settings_bento_radio_home_status
import dev.lscythe.app.timbre.core.i18n.settings_bento_radio_home_unset
import dev.lscythe.app.timbre.core.i18n.settings_bento_sources_eyebrow
import dev.lscythe.app.timbre.core.i18n.settings_bento_visualizer_eyebrow
import dev.lscythe.app.timbre.core.i18n.settings_bento_visualizer_status
import dev.lscythe.app.timbre.core.i18n.settings_bento_visualizer_subtitle
import dev.lscythe.app.timbre.core.i18n.settings_cd_play_rewind
import dev.lscythe.app.timbre.core.i18n.settings_lyrics_card_title
import dev.lscythe.app.timbre.core.i18n.settings_lyrics_title
import dev.lscythe.app.timbre.core.i18n.settings_profile_local_subtitle
import dev.lscythe.app.timbre.core.i18n.settings_rewind_in_dots
import dev.lscythe.app.timbre.core.model.AudioQuality
import dev.lscythe.app.timbre.core.preferences.AppLanguage
import dev.lscythe.app.timbre.core.preferences.ThemeMode
import dev.lscythe.app.timbre.core.resources.icons.PlayFilled
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import dev.lscythe.app.timbre.core.ui.i18n.labelRes
import dev.lscythe.app.timbre.feature.settings.sources.SourcesTileTone
import dev.lscythe.app.timbre.feature.settings.sources.SourcesWarningToneOnDark
import dev.lscythe.app.timbre.feature.settings.sources.UpcomingSourcesUiState
import dev.lscythe.app.timbre.feature.settings.sources.sourcesTileSummary
import kotlinx.collections.immutable.ImmutableList
import org.jetbrains.compose.resources.stringResource

private val BentoCardCorner = 28.dp
private val BentoHeroCorner = 30.dp
private val BentoDarkCard = Color(0xFF171719)
private val BentoPureBlackCard = Color(0xFF0B0B0D)
private val BentoDarkSubtleText = Color(0xFFA09E9A)
private val BentoDarkMutedDot = Color(0xFF3E3E42)
private val BentoLightMutedDot = Color(0xFFD9D6CE)
private val BentoHeroAvatarBg = Color(0xFF2D2D31)
private val BentoCardPadding = 16.dp
private val BentoCompactTileMinHeight = 136.dp

@Composable
internal fun SettingsProfileHeroCard(
    onRewindClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalTimbreDarkTheme.current
    val containerColor = if (isDark) Color(0xFF1D1D20) else BentoDarkCard

    Surface(
        shape = RoundedCornerShape(BentoHeroCorner),
        color = containerColor,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ProfileCookieGlyph(
                containerColor = BentoHeroAvatarBg,
                dotColor = Color.White,
                accentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(52.dp),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = "TIMBRE",
                    style = MaterialTheme.typography.displaySmall,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(I18nRes.string.settings_profile_local_subtitle),
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                    color = BentoDarkSubtleText,
                    maxLines = 1,
                )
            }
            SettingsRewindPill(onClick = onRewindClick)
        }
    }
}

@Composable
private fun SettingsRewindPill(onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = timbreAccentFill(),
        contentColor = Color.White,
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = "2026",
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    maxLines = 1,
                )
                Text(
                    text = stringResource(I18nRes.string.settings_rewind_in_dots),
                    style =
                        MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.sp,
                            letterSpacing = 0.8.sp,
                        ),
                    color = Color.White.copy(alpha = 0.9f),
                    maxLines = 1,
                )
            }
            Box(
                modifier = Modifier.size(34.dp).clip(CircleShape).background(Color.White),
                contentAlignment = Alignment.Center,
            ) {
                PixelIcon(
                    imageVector = TimbreIcons.PlayFilled,
                    contentDescription = stringResource(I18nRes.string.settings_cd_play_rewind),
                    tint = BentoDarkCard,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}

@Composable
internal fun SettingsAudioLabsCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(BentoCardCorner),
        color = timbreAccentFill(),
        contentColor = Color.White,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(BentoCardPadding),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Text(
                    text = stringResource(I18nRes.string.settings_bento_audio_labs_eyebrow),
                    style =
                        MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                            lineHeight = 14.sp,
                        ),
                    color = Color.White,
                )
                AudioLabsDotMatrix(modifier = Modifier.size(width = 96.dp, height = 104.dp))
            }
            Spacer(modifier = Modifier.height(16.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(I18nRes.string.settings_bento_audio_labs_subtitle),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(I18nRes.string.settings_bento_audio_labs_status),
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                    color = Color.White.copy(alpha = 0.82f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
internal fun SettingsSourcesCard(
    servers: ImmutableList<ServerAccountUi>,
    upcoming: UpcomingSourcesUiState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalTimbreDarkTheme.current
    val containerColor = if (isDark) Color(0xFF1D1D20) else BentoDarkCard
    val summary =
        sourcesTileSummary(
            servers = servers,
            configCount = upcoming.serviceConfigs.size,
            pendingUpdateCount = if (upcoming.pendingConfigUpdate != null) 1 else 0,
        )
    val toneColor =
        when (summary.tone) {
            SourcesTileTone.CALM -> null
            SourcesTileTone.ATTENTION -> SourcesWarningToneOnDark
            SourcesTileTone.UPDATE -> MaterialTheme.colorScheme.primary
        }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(BentoCardCorner),
        color = containerColor,
        contentColor = Color.White,
        modifier = modifier.fillMaxWidth().heightIn(min = BentoCompactTileMinHeight),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(BentoCardPadding),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            SettingsSourcesCardHeader(
                servers = servers,
                dotColor = toneColor,
                borderColor = containerColor,
            )
            Spacer(modifier = Modifier.height(14.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = summary.title.asString(),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = summary.status.asString(),
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                    color = toneColor ?: BentoDarkSubtleText,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun SettingsSourcesCardHeader(
    servers: ImmutableList<ServerAccountUi>,
    dotColor: Color?,
    borderColor: Color,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = stringResource(I18nRes.string.settings_bento_sources_eyebrow),
                style =
                    MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                    ),
                color = BentoDarkSubtleText,
            )
            if (dotColor != null) {
                Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(dotColor))
            }
        }
        SourcesBadgeStack(servers = servers, borderColor = borderColor)
    }
}

@Composable
internal fun SettingsAppearanceCard(
    themeMode: ThemeMode,
    appLanguage: AppLanguage,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val isDark = LocalTimbreDarkTheme.current
    val containerColor = if (isDark) colorScheme.surfaceContainerHigh else Color.White
    val modeLabel = stringResource(themeMode.labelRes())
    val languageCode = stringResource(appLanguage.codeRes())

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(BentoCardCorner),
        color = containerColor,
        contentColor = colorScheme.onSurface,
        modifier = modifier.fillMaxWidth().heightIn(min = BentoCompactTileMinHeight),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(BentoCardPadding),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Text(
                    text = stringResource(I18nRes.string.settings_bento_appearance_eyebrow),
                    style =
                        MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                        ),
                    color = colorScheme.onSurfaceVariant,
                )
                AppearanceThemeSwatches(lightBorderColor = colorScheme.outline)
            }
            Spacer(modifier = Modifier.height(14.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(I18nRes.string.settings_bento_appearance_subtitle),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text =
                        stringResource(
                            I18nRes.string.settings_bento_appearance_status,
                            modeLabel,
                            languageCode,
                        ),
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
internal fun SettingsDownloadsCard(
    effectiveQuality: AudioQuality,
    isDataSaverEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val isDark = LocalTimbreDarkTheme.current
    val containerColor = if (isDark) colorScheme.surfaceContainerHigh else Color.White
    val qualityLabel = stringResource(effectiveQuality.labelRes()).uppercase()
    val statusText =
        if (isDataSaverEnabled) {
            stringResource(I18nRes.string.settings_bento_downloads_status_saver, qualityLabel)
        } else {
            qualityLabel
        }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(BentoCardCorner),
        color = containerColor,
        contentColor = colorScheme.onSurface,
        modifier = modifier.fillMaxWidth().heightIn(min = BentoCompactTileMinHeight),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(BentoCardPadding),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Text(
                    text = stringResource(I18nRes.string.settings_bento_downloads_eyebrow),
                    style =
                        MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                        ),
                    color = colorScheme.onSurfaceVariant,
                )
                DownloadsDotGauge(
                    activeDotColor = colorScheme.onSurface,
                    accentColor = colorScheme.primary,
                    mutedDotColor = if (isDark) BentoDarkMutedDot else BentoLightMutedDot,
                    modifier = Modifier.size(width = 48.dp, height = 28.dp),
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(I18nRes.string.settings_bento_downloads_subtitle),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
internal fun SettingsVisualizerCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalTimbreDarkTheme.current
    val containerColor = if (isDark) Color(0xFF141417) else BentoPureBlackCard

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(BentoCardCorner),
        color = containerColor,
        contentColor = Color.White,
        modifier = modifier.fillMaxWidth().heightIn(min = BentoCompactTileMinHeight),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(BentoCardPadding),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Text(
                    text = stringResource(I18nRes.string.settings_bento_visualizer_eyebrow),
                    style =
                        MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                        ),
                    color = BentoDarkSubtleText,
                )
                VisualizerDotMatrix(
                    accentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(width = 56.dp, height = 44.dp),
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(I18nRes.string.settings_bento_visualizer_subtitle),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(I18nRes.string.settings_bento_visualizer_status),
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                    color = BentoDarkSubtleText,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
internal fun SettingsRadioHomeCard(
    homeCityName: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val archShape =
        RoundedCornerShape(
            topStart = CornerSize(percent = 50),
            topEnd = CornerSize(percent = 50),
            bottomStart = CornerSize(BentoCardCorner),
            bottomEnd = CornerSize(BentoCardCorner),
        )
    Surface(
        onClick = onClick,
        shape = archShape,
        color = BentoDarkCard,
        contentColor = Color.White,
        modifier = modifier.fillMaxHeight(),
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(BentoCardPadding),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            RadioHomeStarfield(
                accentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.fillMaxWidth().weight(1f),
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(I18nRes.string.settings_bento_radio_home_eyebrow),
                    style =
                        MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                        ),
                    color = BentoDarkSubtleText,
                    maxLines = 1,
                )
                Text(
                    text =
                        homeCityName?.uppercase()
                            ?: stringResource(I18nRes.string.settings_bento_radio_home_unset),
                    style = MaterialTheme.typography.displaySmall,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(I18nRes.string.settings_bento_radio_home_status),
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.6.sp),
                    color = BentoDarkSubtleText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
internal fun SettingsLyricsCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val isDark = LocalTimbreDarkTheme.current

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(BentoCardCorner),
        color = if (isDark) colorScheme.surfaceContainerHigh else Color.White,
        contentColor = colorScheme.onSurface,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(BentoCardPadding),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = stringResource(I18nRes.string.settings_lyrics_title),
                style =
                    MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                    ),
                color = colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(I18nRes.string.settings_lyrics_card_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            )
        }
    }
}

@Composable
internal fun SettingsAboutCard(
    distributionLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val isDark = LocalTimbreDarkTheme.current
    val containerColor =
        if (isDark) colorScheme.surfaceContainerLow else colorScheme.surfaceContainer

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(BentoCardCorner),
        color = containerColor,
        contentColor = colorScheme.onSurface,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(BentoCardPadding),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(I18nRes.string.settings_bento_about_eyebrow),
                    style =
                        MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                        ),
                    color = colorScheme.onSurfaceVariant,
                )
                TimbreAppIconBadge(modifier = Modifier.size(40.dp))
            }
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = stringResource(I18nRes.string.settings_bento_about_subtitle),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colorScheme.onSurface,
                )
                Text(
                    text =
                        stringResource(
                            I18nRes.string.settings_bento_about_status,
                            distributionLabel,
                        ),
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                    color = colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
