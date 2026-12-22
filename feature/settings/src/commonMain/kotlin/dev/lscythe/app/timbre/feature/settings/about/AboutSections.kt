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

package dev.lscythe.app.timbre.feature.settings.about

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.designsystem.component.loading.DotProgressIndicator
import dev.lscythe.app.timbre.core.designsystem.theme.LocalTimbreDarkTheme
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.settings_about_action_changelog
import dev.lscythe.app.timbre.core.i18n.settings_about_action_check_updates
import dev.lscythe.app.timbre.core.i18n.settings_about_action_checking
import dev.lscythe.app.timbre.core.i18n.settings_about_libraries_count
import dev.lscythe.app.timbre.core.i18n.settings_about_libraries_filter_all
import dev.lscythe.app.timbre.core.i18n.settings_about_libraries_filter_code
import dev.lscythe.app.timbre.core.i18n.settings_about_libraries_filter_fonts
import dev.lscythe.app.timbre.core.i18n.settings_about_libraries_filter_icons
import dev.lscythe.app.timbre.core.i18n.settings_about_license_badge
import dev.lscythe.app.timbre.core.i18n.settings_about_license_name
import dev.lscythe.app.timbre.core.i18n.settings_about_license_read_full
import dev.lscythe.app.timbre.core.i18n.settings_about_license_summary
import dev.lscythe.app.timbre.core.i18n.settings_about_privacy_crash_diagnostics
import dev.lscythe.app.timbre.core.i18n.settings_about_privacy_local_profile
import dev.lscythe.app.timbre.core.i18n.settings_about_privacy_no_account
import dev.lscythe.app.timbre.core.i18n.settings_about_privacy_no_location
import dev.lscythe.app.timbre.core.i18n.settings_about_section_libraries
import dev.lscythe.app.timbre.core.i18n.settings_about_version_build
import dev.lscythe.app.timbre.core.resources.icons.EyeOff
import dev.lscythe.app.timbre.core.resources.icons.NoAccount
import dev.lscythe.app.timbre.core.resources.icons.Smartphone
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import dev.lscythe.app.timbre.feature.settings.hub.TimbreAppIconBadge
import dev.lscythe.app.timbre.feature.settings.sources.SourcesChevron
import dev.lscythe.app.timbre.feature.settings.sources.SourcesSectionLabel
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private val HeroBackground = Color(0xFF0A0A0C)
private val HeroMutedText = Color(0xFFA8A8B0)
private val HeroSecondaryButton = Color(0xFF1F1F24)
private val HeroCornerRadius = 30.dp
private val EmblemSize = 96.dp
private val EmblemCornerRadius = 24.dp
private val HeroButtonHeight = 52.dp
private val PrivacyIconSize = 20.dp
private val PrivacyOuterRadius = 20.dp
private val PrivacyInnerRadius = 6.dp
private val PrivacyCardMinHeight = 104.dp
private val ProjectDotBadgeSize = 44.dp
private val ProjectIconSize = 20.dp

@Composable
internal fun AboutHeroCard(
    uiState: AboutUiState,
    onCheckForUpdates: () -> Unit,
    onOpenChangelog: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalTimbreDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    val isChecking = uiState.updateState is UpdateCheckUiState.Checking
    Surface(
        shape = RoundedCornerShape(HeroCornerRadius),
        color = if (isDark) colorScheme.surfaceContainerLow else HeroBackground,
        border =
            if (isDark) {
                BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.45f))
            } else {
                null
            },
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TimbreAppIconBadge(
                modifier = Modifier.size(EmblemSize),
                cornerRadius = EmblemCornerRadius,
            )
            Text(
                text = "TIMBRE",
                style = MaterialTheme.typography.displaySmall.copy(letterSpacing = 2.sp),
                color = Color.White,
            )
            Text(
                text =
                    stringResource(
                        I18nRes.string.settings_about_version_build,
                        uiState.appVersion,
                        uiState.appBuild,
                    ),
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                color = HeroMutedText,
            )
            if (isChecking) {
                DotProgressIndicator(
                    litColor = Color.White,
                    unlitColor = Color.White.copy(alpha = 0.25f),
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
            AboutHeroButtonsRow(
                isUpdateCheckVisible = uiState.isUpdateCheckVisible,
                isChecking = isChecking,
                onCheckForUpdates = onCheckForUpdates,
                onOpenChangelog = onOpenChangelog,
            )
        }
    }
}

@Composable
private fun AboutHeroButtonsRow(
    isUpdateCheckVisible: Boolean,
    isChecking: Boolean,
    onCheckForUpdates: () -> Unit,
    onOpenChangelog: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (isUpdateCheckVisible) {
            Surface(
                onClick = onCheckForUpdates,
                enabled = !isChecking,
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.weight(1.3f).height(HeroButtonHeight),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text =
                            stringResource(
                                if (isChecking) {
                                    I18nRes.string.settings_about_action_checking
                                } else {
                                    I18nRes.string.settings_about_action_check_updates
                                },
                            ),
                        style =
                            MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.1.sp,
                            ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        Surface(
            onClick = onOpenChangelog,
            shape = CircleShape,
            color = HeroSecondaryButton,
            contentColor = Color.White,
            modifier = Modifier.weight(1f).height(HeroButtonHeight),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = stringResource(I18nRes.string.settings_about_action_changelog),
                    style =
                        MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.1.sp,
                        ),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
internal fun AboutPrivacyRow(
    isCrashReportingEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val thirdLabel =
        if (isCrashReportingEnabled) {
            I18nRes.string.settings_about_privacy_crash_diagnostics
        } else {
            I18nRes.string.settings_about_privacy_local_profile
        }
    Row(
        modifier = modifier.fillMaxWidth().height(IntrinsicSize.Max),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        PrivacyCard(
            label = stringResource(I18nRes.string.settings_about_privacy_no_account),
            icon = TimbreIcons.NoAccount,
            shape =
                RoundedCornerShape(
                    topStart = PrivacyOuterRadius,
                    bottomStart = PrivacyOuterRadius,
                    topEnd = PrivacyInnerRadius,
                    bottomEnd = PrivacyInnerRadius,
                ),
            modifier = Modifier.weight(1f).fillMaxHeight(),
        )
        PrivacyCard(
            label = stringResource(I18nRes.string.settings_about_privacy_no_location),
            icon = TimbreIcons.EyeOff,
            shape = RoundedCornerShape(PrivacyInnerRadius),
            modifier = Modifier.weight(1f).fillMaxHeight(),
        )
        PrivacyCard(
            label = stringResource(thirdLabel),
            icon = TimbreIcons.Smartphone,
            shape =
                RoundedCornerShape(
                    topStart = PrivacyInnerRadius,
                    bottomStart = PrivacyInnerRadius,
                    topEnd = PrivacyOuterRadius,
                    bottomEnd = PrivacyOuterRadius,
                ),
            modifier = Modifier.weight(1f).fillMaxHeight(),
        )
    }
}

@Composable
private fun PrivacyCard(
    label: String,
    icon: ImageVector,
    shape: Shape,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = modifier.heightIn(min = PrivacyCardMinHeight),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(PrivacyIconSize),
            )
            Text(
                text = label,
                style =
                    MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.Bold,
                        lineHeight = 19.sp,
                    ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
internal fun AboutProjectRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    shape: Shape,
    onClick: () -> Unit,
    isFeatured: Boolean = false,
) {
    val colorScheme = MaterialTheme.colorScheme
    val container = if (isFeatured) HeroBackground else colorScheme.surfaceContainerLowest
    val titleColor = if (isFeatured) Color.White else colorScheme.onSurface
    val subtitleColor = if (isFeatured) HeroMutedText else colorScheme.onSurfaceVariant
    val badgeBg = if (isFeatured) Color.White else colorScheme.surfaceContainerHigh
    val iconTint = if (isFeatured) colorScheme.primary else colorScheme.onSurface
    val badgeShape = if (isFeatured) RoundedCornerShape(14.dp) else CircleShape

    Surface(
        onClick = onClick,
        shape = shape,
        color = container,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier.size(ProjectDotBadgeSize).clip(badgeShape).background(badgeBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(ProjectIconSize),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style =
                        MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = titleColor,
                )
                Text(
                    text = subtitle,
                    style =
                        MaterialTheme.typography.bodySmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                        ),
                    color = subtitleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            SourcesChevron(tint = subtitleColor)
        }
    }
}

@Composable
internal fun AboutLicenseCard(
    onReadFullText: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = colorScheme.surfaceContainerLowest,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(I18nRes.string.settings_about_license_name),
                    style = MaterialTheme.typography.headlineSmall,
                    color = colorScheme.onSurface,
                )
                AboutTagPill(text = stringResource(I18nRes.string.settings_about_license_badge))
            }
            Text(
                text = stringResource(I18nRes.string.settings_about_license_summary),
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurface,
            )
            OutlinedButton(
                onClick = onReadFullText,
                shape = CircleShape,
                border = BorderStroke(1.dp, colorScheme.outline),
            ) {
                Text(
                    text = stringResource(I18nRes.string.settings_about_license_read_full),
                    style =
                        MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                        ),
                )
            }
        }
    }
}

@Composable
internal fun AboutBadgeRow(
    title: String,
    subtitle: String,
    badge: String,
    shape: Shape,
    onClick: (() -> Unit)? = null,
) {
    val colorScheme = MaterialTheme.colorScheme
    val content: @Composable () -> Unit = {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style =
                        MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            AboutTagPill(text = badge)
        }
    }
    if (onClick != null) {
        Surface(
            onClick = onClick,
            shape = shape,
            color = colorScheme.surfaceContainerLowest,
            modifier = Modifier.fillMaxWidth(),
            content = content,
        )
    } else {
        Surface(
            shape = shape,
            color = colorScheme.surfaceContainerLowest,
            modifier = Modifier.fillMaxWidth(),
            content = content,
        )
    }
}

@Composable
internal fun AboutTagPill(text: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier,
    ) {
        Text(
            text = text,
            style =
                MaterialTheme.typography.labelSmall.copy(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        )
    }
}

@Composable
internal fun AboutLibrariesHeader(
    visibleCount: Int,
    totalCount: Int,
    selectedCategory: LibraryCategory,
    onSelectCategory: (LibraryCategory) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            SourcesSectionLabel(
                text = stringResource(I18nRes.string.settings_about_section_libraries),
            )
            Text(
                text =
                    stringResource(
                        I18nRes.string.settings_about_libraries_count,
                        visibleCount,
                        totalCount,
                    ),
                style =
                    MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 0.8.sp,
                    ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(end = 8.dp),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            LibraryCategory.entries.forEach { category ->
                val isSelected = category == selectedCategory
                val colorScheme = MaterialTheme.colorScheme
                Surface(
                    onClick = { onSelectCategory(category) },
                    shape = CircleShape,
                    color = if (isSelected) colorScheme.inverseSurface else Color.Transparent,
                    contentColor =
                        if (isSelected) colorScheme.inverseOnSurface else colorScheme.onSurface,
                    border = if (isSelected) null else BorderStroke(1.dp, colorScheme.outline),
                ) {
                    Text(
                        text = stringResource(category.labelRes()),
                        style =
                            MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp,
                            ),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                    )
                }
            }
        }
    }
}

private fun LibraryCategory.labelRes(): StringResource =
    when (this) {
        LibraryCategory.ALL -> I18nRes.string.settings_about_libraries_filter_all
        LibraryCategory.CODE -> I18nRes.string.settings_about_libraries_filter_code
        LibraryCategory.FONTS -> I18nRes.string.settings_about_libraries_filter_fonts
        LibraryCategory.ICONS -> I18nRes.string.settings_about_libraries_filter_icons
    }
