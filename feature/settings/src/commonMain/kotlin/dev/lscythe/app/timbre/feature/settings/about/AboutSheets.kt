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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.designsystem.component.loading.TimbreLoadingIndicator
import dev.lscythe.app.timbre.core.designsystem.component.sheet.TimbreBottomSheet
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.asString
import dev.lscythe.app.timbre.core.i18n.settings_about_changelog_empty
import dev.lscythe.app.timbre.core.i18n.settings_about_changelog_error
import dev.lscythe.app.timbre.core.i18n.settings_about_changelog_open_github
import dev.lscythe.app.timbre.core.i18n.settings_about_changelog_prerelease
import dev.lscythe.app.timbre.core.i18n.settings_about_changelog_retry
import dev.lscythe.app.timbre.core.i18n.settings_about_library_open_website
import dev.lscythe.app.timbre.core.i18n.settings_about_license_sheet_title
import dev.lscythe.app.timbre.core.i18n.settings_about_project_changelog_title
import kotlinx.collections.immutable.ImmutableList
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AboutChangelogSheet(
    releases: ImmutableList<AboutReleaseUi>,
    isLoading: Boolean,
    hasError: Boolean,
    onRetry: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onOpenAllReleases: () -> Unit,
    onDismiss: () -> Unit,
) {
    TimbreBottomSheet(
        onDismissRequest = onDismiss,
        skipPartiallyExpanded = false,
        footer = {
            OutlinedButton(
                onClick = onOpenAllReleases,
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = stringResource(I18nRes.string.settings_about_changelog_open_github))
            }
        },
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = stringResource(I18nRes.string.settings_about_project_changelog_title),
                style = MaterialTheme.typography.headlineSmall,
            )
            when {
                isLoading ->
                    TimbreLoadingIndicator(
                        modifier =
                            Modifier.align(Alignment.CenterHorizontally).padding(vertical = 24.dp),
                    )
                hasError -> ChangelogErrorContent(onRetry = onRetry)
                releases.isEmpty() ->
                    Text(
                        text = stringResource(I18nRes.string.settings_about_changelog_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                else ->
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(items = releases, key = { item -> item.tagName }) { release ->
                            ReleaseCard(release = release, onOpenUrl = onOpenUrl)
                        }
                    }
            }
        }
    }
}

@Composable
private fun ChangelogErrorContent(onRetry: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = stringResource(I18nRes.string.settings_about_changelog_error),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
        )
        Button(onClick = onRetry, shape = CircleShape) {
            Text(text = stringResource(I18nRes.string.settings_about_changelog_retry))
        }
    }
}

@Composable
private fun ReleaseCard(
    release: AboutReleaseUi,
    onOpenUrl: (String) -> Unit,
) {
    Surface(
        onClick = { if (release.htmlUrl.isNotBlank()) onOpenUrl(release.htmlUrl) },
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = release.name,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.weight(1f),
                )
                if (release.isPrerelease) {
                    AboutTagPill(
                        text = stringResource(I18nRes.string.settings_about_changelog_prerelease),
                    )
                }
            }
            if (release.dateLabel.isNotBlank()) {
                Text(
                    text = release.dateLabel,
                    style =
                        MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (release.body.isNotBlank()) {
                Text(
                    text = release.body.trim(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AboutLicenseSheet(
    licenseText: String,
    onDismiss: () -> Unit,
) {
    TimbreBottomSheet(
        onDismissRequest = onDismiss,
        skipPartiallyExpanded = false,
    ) {
        Column(
            modifier =
                Modifier.fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(I18nRes.string.settings_about_license_sheet_title),
                style = MaterialTheme.typography.headlineSmall,
            )
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = licenseText,
                    style =
                        MaterialTheme.typography.bodySmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            lineHeight = 16.sp,
                        ),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(14.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AboutLibraryDetailSheet(
    library: AboutLibraryItem,
    onOpenWebsite: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val url = library.websiteUrl
    val hasFooter = !url.isNullOrBlank()
    TimbreBottomSheet(
        onDismissRequest = onDismiss,
        skipPartiallyExpanded = false,
        footer =
            if (hasFooter) {
                {
                    Button(
                        onClick = { onOpenWebsite(url) },
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text =
                                stringResource(I18nRes.string.settings_about_library_open_website),
                        )
                    }
                }
            } else {
                null
            },
    ) {
        Column(
            modifier =
                Modifier.fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .let { if (hasFooter) it else it.navigationBarsPadding() }
                    .padding(horizontal = 20.dp)
                    .padding(bottom = if (hasFooter) 16.dp else 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(text = library.name, style = MaterialTheme.typography.headlineSmall)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AboutTagPill(text = library.licenseBadge)
                library.version?.let { version -> AboutTagPill(text = version) }
            }
            library.description?.let { desc ->
                Text(
                    text = desc.asString(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            library.licenseContent?.let { content ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = content,
                        style =
                            MaterialTheme.typography.bodySmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                lineHeight = 16.sp,
                            ),
                        modifier = Modifier.padding(14.dp),
                    )
                }
            }
        }
    }
}
