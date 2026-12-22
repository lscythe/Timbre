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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.asString
import dev.lscythe.app.timbre.core.i18n.settings_about_project_bug_subtitle
import dev.lscythe.app.timbre.core.i18n.settings_about_project_bug_title
import dev.lscythe.app.timbre.core.i18n.settings_about_project_changelog_subtitle
import dev.lscythe.app.timbre.core.i18n.settings_about_project_changelog_title
import dev.lscythe.app.timbre.core.i18n.settings_about_project_privacy_subtitle
import dev.lscythe.app.timbre.core.i18n.settings_about_project_privacy_title
import dev.lscythe.app.timbre.core.i18n.settings_about_project_source_subtitle
import dev.lscythe.app.timbre.core.i18n.settings_about_project_source_title
import dev.lscythe.app.timbre.core.i18n.settings_about_project_support_subtitle
import dev.lscythe.app.timbre.core.i18n.settings_about_project_support_title
import dev.lscythe.app.timbre.core.i18n.settings_about_project_translate_subtitle
import dev.lscythe.app.timbre.core.i18n.settings_about_project_translate_title
import dev.lscythe.app.timbre.core.i18n.settings_about_section_data_sources
import dev.lscythe.app.timbre.core.i18n.settings_about_section_license
import dev.lscythe.app.timbre.core.i18n.settings_about_section_project
import dev.lscythe.app.timbre.core.i18n.settings_bento_about_eyebrow
import dev.lscythe.app.timbre.core.i18n.settings_header_title
import dev.lscythe.app.timbre.core.resources.icons.Bug
import dev.lscythe.app.timbre.core.resources.icons.Changelog
import dev.lscythe.app.timbre.core.resources.icons.Code
import dev.lscythe.app.timbre.core.resources.icons.Languages
import dev.lscythe.app.timbre.core.resources.icons.PrivacyPolicy
import dev.lscythe.app.timbre.core.resources.icons.Support
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import dev.lscythe.app.timbre.core.ui.layout.LocalSnackbarBottomPadding
import dev.lscythe.app.timbre.core.ui.performance.TrackScrollJank
import dev.lscythe.app.timbre.feature.settings.common.SettingsSubScreenScaffold
import dev.lscythe.app.timbre.feature.settings.common.subScreenContentPadding
import dev.lscythe.app.timbre.feature.settings.sources.SourcesSectionLabel
import dev.lscythe.app.timbre.feature.settings.sources.groupedShape
import org.jetbrains.compose.resources.stringResource

private const val CONTENT_TYPE_LABEL = "label"
private const val CONTENT_TYPE_PROJECT_ROW = "project_row"

private data class ProjectRowSpec(
    val key: String,
    val title: UiText,
    val subtitle: UiText,
    val icon: ImageVector,
    val isFeatured: Boolean = false,
    val onClick: () -> Unit,
)

@Immutable
data class AboutScreenActions(
    val onCheckForUpdates: () -> Unit,
    val onOpenChangelog: () -> Unit,
    val onOpenSourceCode: () -> Unit,
    val onReportBug: () -> Unit,
    val onOpenPrivacyPolicy: () -> Unit,
    val onHelpTranslate: () -> Unit,
    val onSupportProject: () -> Unit,
    val onReadFullLicense: () -> Unit,
    val onSelectLibraryCategory: (LibraryCategory) -> Unit,
    val onLibraryClick: (AboutLibraryItem) -> Unit,
)

@Composable
internal fun AboutScreen(
    uiState: AboutUiState,
    snackbarHostState: SnackbarHostState,
    actions: AboutScreenActions,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    TrackScrollJank(scrollableState = listState, stateName = "settings:about")
    SettingsSubScreenScaffold(
        eyebrow = stringResource(I18nRes.string.settings_header_title),
        title = stringResource(I18nRes.string.settings_bento_about_eyebrow),
        onBack = onBack,
        modifier = modifier,
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = subScreenContentPadding(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "hero", contentType = "hero") {
                AboutHeroCard(
                    uiState = uiState,
                    onCheckForUpdates = actions.onCheckForUpdates,
                    onOpenChangelog = actions.onOpenChangelog,
                )
            }
            item(key = "privacy", contentType = "privacy") {
                AboutPrivacyRow(
                    isCrashReportingEnabled = uiState.isCrashReportingEnabled,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
            projectSection(appVersion = uiState.appVersion, actions = actions)
            licenseSection(onReadFullText = actions.onReadFullLicense)
            dataSourcesSection(uiState = uiState)
            librariesSection(uiState = uiState, actions = actions)
        }
        SnackbarHost(
            hostState = snackbarHostState,
            modifier =
                Modifier.align(Alignment.BottomCenter)
                    .padding(bottom = LocalSnackbarBottomPadding.current),
        )
    }
}

private fun LazyListScope.projectSection(appVersion: String, actions: AboutScreenActions) {
    val rows = buildProjectRows(appVersion, actions)
    item(key = "project_label", contentType = CONTENT_TYPE_LABEL) {
        SourcesSectionLabel(
            text = stringResource(I18nRes.string.settings_about_section_project),
            modifier = Modifier.padding(top = 14.dp),
        )
    }
    itemsIndexed(
        items = rows,
        key = { _, row -> row.key },
        contentType = { _, _ -> CONTENT_TYPE_PROJECT_ROW },
    ) { index, row ->
        AboutProjectRow(
            title = row.title.asString(),
            subtitle = row.subtitle.asString(),
            icon = row.icon,
            shape = groupedShape(index, rows.size),
            onClick = row.onClick,
            isFeatured = row.isFeatured,
        )
    }
}

private fun buildProjectRows(
    appVersion: String,
    actions: AboutScreenActions,
): List<ProjectRowSpec> =
    listOf(
        ProjectRowSpec(
            key = "project_source",
            title = UiText.Resource(I18nRes.string.settings_about_project_source_title),
            subtitle = UiText.Resource(I18nRes.string.settings_about_project_source_subtitle),
            icon = TimbreIcons.Code,
            isFeatured = true,
            onClick = actions.onOpenSourceCode,
        ),
        ProjectRowSpec(
            key = "project_bug",
            title = UiText.Resource(I18nRes.string.settings_about_project_bug_title),
            subtitle = UiText.Resource(I18nRes.string.settings_about_project_bug_subtitle),
            icon = TimbreIcons.Bug,
            onClick = actions.onReportBug,
        ),
        ProjectRowSpec(
            key = "project_privacy",
            title = UiText.Resource(I18nRes.string.settings_about_project_privacy_title),
            subtitle = UiText.Resource(I18nRes.string.settings_about_project_privacy_subtitle),
            icon = TimbreIcons.PrivacyPolicy,
            onClick = actions.onOpenPrivacyPolicy,
        ),
        ProjectRowSpec(
            key = "project_translate",
            title = UiText.Resource(I18nRes.string.settings_about_project_translate_title),
            subtitle = UiText.Resource(I18nRes.string.settings_about_project_translate_subtitle),
            icon = TimbreIcons.Languages,
            onClick = actions.onHelpTranslate,
        ),
        ProjectRowSpec(
            key = "project_changelog",
            title = UiText.Resource(I18nRes.string.settings_about_project_changelog_title),
            subtitle =
                UiText.Resource(
                    I18nRes.string.settings_about_project_changelog_subtitle,
                    appVersion,
                ),
            icon = TimbreIcons.Changelog,
            onClick = actions.onOpenChangelog,
        ),
        ProjectRowSpec(
            key = "project_support",
            title = UiText.Resource(I18nRes.string.settings_about_project_support_title),
            subtitle = UiText.Resource(I18nRes.string.settings_about_project_support_subtitle),
            icon = TimbreIcons.Support,
            onClick = actions.onSupportProject,
        ),
    )

private fun LazyListScope.licenseSection(onReadFullText: () -> Unit) {
    item(key = "license_label", contentType = CONTENT_TYPE_LABEL) {
        SourcesSectionLabel(
            text = stringResource(I18nRes.string.settings_about_section_license),
            modifier = Modifier.padding(top = 14.dp),
        )
    }
    item(key = "license_card", contentType = "license") {
        AboutLicenseCard(onReadFullText = onReadFullText)
    }
}

private fun LazyListScope.dataSourcesSection(uiState: AboutUiState) {
    item(key = "sources_label", contentType = CONTENT_TYPE_LABEL) {
        SourcesSectionLabel(
            text = stringResource(I18nRes.string.settings_about_section_data_sources),
            modifier = Modifier.padding(top = 14.dp),
        )
    }
    itemsIndexed(
        items = uiState.dataSources,
        key = { _, item -> "data_source_${item.id}" },
        contentType = { _, _ -> "data_source" },
    ) { index, item ->
        AboutBadgeRow(
            title = item.title.asString(),
            subtitle = item.subtitle.asString(),
            badge = item.badge.asString(),
            shape = groupedShape(index, uiState.dataSources.size),
        )
    }
}

private fun LazyListScope.librariesSection(uiState: AboutUiState, actions: AboutScreenActions) {
    item(key = "libraries_header", contentType = "libraries_header") {
        AboutLibrariesHeader(
            visibleCount = uiState.visibleLibraries.size,
            totalCount = uiState.allLibraries.size,
            selectedCategory = uiState.selectedCategory,
            onSelectCategory = actions.onSelectLibraryCategory,
            modifier = Modifier.padding(top = 14.dp, bottom = 4.dp),
        )
    }
    itemsIndexed(
        items = uiState.visibleLibraries,
        key = { _, item -> "library_${item.id}" },
        contentType = { _, _ -> "library" },
    ) { index, library ->
        AboutBadgeRow(
            title = library.name,
            subtitle = library.description?.asString().orEmpty(),
            badge = library.licenseBadge,
            shape = groupedShape(index, uiState.visibleLibraries.size),
            onClick = { actions.onLibraryClick(library) },
        )
    }
}
