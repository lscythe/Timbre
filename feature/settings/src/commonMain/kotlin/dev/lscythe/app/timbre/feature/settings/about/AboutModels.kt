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

import androidx.compose.runtime.Immutable
import com.mikepenz.aboutlibraries.Libs
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.settings_about_library_doto_desc
import dev.lscythe.app.timbre.core.i18n.settings_about_library_icons_desc
import dev.lscythe.app.timbre.core.i18n.settings_about_library_roboto_flex_desc
import dev.lscythe.app.timbre.core.i18n.settings_about_library_space_mono_desc
import dev.lscythe.app.timbre.core.i18n.settings_about_source_better_subtitle
import dev.lscythe.app.timbre.core.i18n.settings_about_source_better_title
import dev.lscythe.app.timbre.core.i18n.settings_about_source_geonames_badge
import dev.lscythe.app.timbre.core.i18n.settings_about_source_geonames_subtitle
import dev.lscythe.app.timbre.core.i18n.settings_about_source_geonames_title
import dev.lscythe.app.timbre.core.i18n.settings_about_source_jellyfin_badge
import dev.lscythe.app.timbre.core.i18n.settings_about_source_jellyfin_subtitle
import dev.lscythe.app.timbre.core.i18n.settings_about_source_jellyfin_title
import dev.lscythe.app.timbre.core.i18n.settings_about_source_local_badge
import dev.lscythe.app.timbre.core.i18n.settings_about_source_local_subtitle
import dev.lscythe.app.timbre.core.i18n.settings_about_source_local_title
import dev.lscythe.app.timbre.core.i18n.settings_about_source_lrclib_subtitle
import dev.lscythe.app.timbre.core.i18n.settings_about_source_lrclib_title
import dev.lscythe.app.timbre.core.i18n.settings_about_source_lyrics_badge
import dev.lscythe.app.timbre.core.i18n.settings_about_source_natural_earth_badge
import dev.lscythe.app.timbre.core.i18n.settings_about_source_natural_earth_subtitle
import dev.lscythe.app.timbre.core.i18n.settings_about_source_natural_earth_title
import dev.lscythe.app.timbre.core.i18n.settings_about_source_opensubsonic_badge
import dev.lscythe.app.timbre.core.i18n.settings_about_source_opensubsonic_subtitle
import dev.lscythe.app.timbre.core.i18n.settings_about_source_opensubsonic_title
import dev.lscythe.app.timbre.core.i18n.settings_about_source_plex_badge
import dev.lscythe.app.timbre.core.i18n.settings_about_source_plex_subtitle
import dev.lscythe.app.timbre.core.i18n.settings_about_source_plex_title
import dev.lscythe.app.timbre.core.i18n.settings_about_source_radio_browser_badge
import dev.lscythe.app.timbre.core.i18n.settings_about_source_radio_browser_subtitle
import dev.lscythe.app.timbre.core.i18n.settings_about_source_radio_browser_title
import dev.lscythe.app.timbre.core.i18n.settings_about_source_unison_subtitle
import dev.lscythe.app.timbre.core.i18n.settings_about_source_unison_title
import dev.lscythe.app.timbre.domain.server.AppRelease
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList

internal const val TIMBRE_SOURCE_URL = "https://github.com/lscythe/Timbre"
internal const val TIMBRE_ISSUES_URL = "https://github.com/lscythe/Timbre/issues"
internal const val TIMBRE_RELEASES_URL = "https://github.com/lscythe/Timbre/releases"
internal const val TIMBRE_PRIVACY_URL = "https://timbre.lscythe.dev/privacy/"
private val CleartextScheme = Regex("^http://", RegexOption.IGNORE_CASE)

enum class LibraryCategory {
    ALL,
    CODE,
    FONTS,
    ICONS,
}

@Immutable
data class AboutLibraryItem(
    val id: String,
    val name: String,
    val version: String?,
    val description: UiText?,
    val licenseBadge: String,
    val licenseName: String,
    val licenseContent: String?,
    val websiteUrl: String?,
    val category: LibraryCategory,
)

@Immutable
data class AboutDataSourceItem(
    val id: String,
    val title: UiText,
    val subtitle: UiText,
    val badge: UiText,
)

@Immutable
data class AboutReleaseUi(
    val tagName: String,
    val name: String,
    val body: String,
    val htmlUrl: String,
    val dateLabel: String,
    val isPrerelease: Boolean,
)

sealed interface UpdateCheckUiState {
    data object Idle : UpdateCheckUiState

    data object Checking : UpdateCheckUiState

    data object UpToDate : UpdateCheckUiState

    data class UpdateAvailable(val release: AboutReleaseUi) : UpdateCheckUiState

    data object Failed : UpdateCheckUiState
}

@Immutable
data class AboutUiState(
    val appVersion: String = "1.0",
    val appBuild: String = "1",
    val isUpdateCheckVisible: Boolean = true,
    val isCrashReportingEnabled: Boolean = false,
    val updateState: UpdateCheckUiState = UpdateCheckUiState.Idle,
    val selectedCategory: LibraryCategory = LibraryCategory.ALL,
    val allLibraries: ImmutableList<AboutLibraryItem> = persistentListOf(),
    val visibleLibraries: ImmutableList<AboutLibraryItem> = persistentListOf(),
    val dataSources: ImmutableList<AboutDataSourceItem> = persistentListOf(),
    val isChangelogLoading: Boolean = false,
    val hasChangelogError: Boolean = false,
    val releases: ImmutableList<AboutReleaseUi> = persistentListOf(),
    val licenseText: String = "",
)

sealed interface AboutEffect {
    data class ShowMessage(val message: UiText) : AboutEffect

    data class OpenUrl(val url: String) : AboutEffect
}

internal fun AppRelease.toUi(): AboutReleaseUi =
    AboutReleaseUi(
        tagName = tagName,
        name = name,
        body = body,
        htmlUrl = htmlUrl,
        dateLabel = publishedAtIso.substringBefore('T'),
        isPrerelease = isPrerelease,
    )

internal fun filterLibraries(
    libraries: List<AboutLibraryItem>,
    category: LibraryCategory,
): ImmutableList<AboutLibraryItem> =
    if (category == LibraryCategory.ALL) {
        libraries.toImmutableList()
    } else {
        libraries.filter { item -> item.category == category }.toImmutableList()
    }

internal fun parseAboutLibrariesJson(json: String): List<AboutLibraryItem> {
    if (json.isBlank()) return emptyList()
    val parsed =
        try {
            Libs.Builder().withJson(json).build()
        } catch (_: Exception) {
            return emptyList()
        }
    return parsed.libraries
        .asSequence()
        .distinctBy { lib -> lib.uniqueId }
        .sortedBy { lib -> lib.name.lowercase() }
        .map { lib ->
            val primaryLicense = lib.licenses.firstOrNull()
            val badge =
                primaryLicense?.spdxId?.takeIf(String::isNotBlank)
                    ?: primaryLicense?.name?.takeIf(String::isNotBlank)
                    ?: "UNKNOWN"
            AboutLibraryItem(
                id = lib.uniqueId,
                name = lib.name,
                version = lib.artifactVersion?.takeIf(String::isNotBlank),
                description = lib.description?.takeIf(String::isNotBlank)?.let(UiText::Dynamic),
                licenseBadge = badge,
                licenseName = primaryLicense?.name ?: badge,
                licenseContent = primaryLicense?.licenseContent?.takeIf(String::isNotBlank),
                websiteUrl =
                    lib.website?.takeIf(String::isNotBlank)?.replace(CleartextScheme, "https://"),
                category = LibraryCategory.CODE,
            )
        }
        .toList()
}

internal fun staticAssetLibraries(): List<AboutLibraryItem> =
    listOf(
        AboutLibraryItem(
            id = "font:doto",
            name = "Doto",
            version = null,
            description = UiText.Resource(I18nRes.string.settings_about_library_doto_desc),
            licenseBadge = "OFL-1.1",
            licenseName = "SIL Open Font License 1.1",
            licenseContent = null,
            websiteUrl = "https://fonts.google.com/specimen/Doto",
            category = LibraryCategory.FONTS,
        ),
        AboutLibraryItem(
            id = "font:roboto-flex",
            name = "Roboto Flex",
            version = null,
            description = UiText.Resource(I18nRes.string.settings_about_library_roboto_flex_desc),
            licenseBadge = "OFL-1.1",
            licenseName = "SIL Open Font License 1.1",
            licenseContent = null,
            websiteUrl = "https://fonts.google.com/specimen/Roboto+Flex",
            category = LibraryCategory.FONTS,
        ),
        AboutLibraryItem(
            id = "font:space-mono",
            name = "Space Mono",
            version = null,
            description = UiText.Resource(I18nRes.string.settings_about_library_space_mono_desc),
            licenseBadge = "OFL-1.1",
            licenseName = "SIL Open Font License 1.1",
            licenseContent = null,
            websiteUrl = "https://fonts.google.com/specimen/Space+Mono",
            category = LibraryCategory.FONTS,
        ),
        AboutLibraryItem(
            id = "icons:timbre-pixel",
            name = "Timbre Pixel Icons",
            version = null,
            description = UiText.Resource(I18nRes.string.settings_about_library_icons_desc),
            licenseBadge = "GPL-3.0",
            licenseName = "GNU General Public License v3.0",
            licenseContent = null,
            websiteUrl = TIMBRE_SOURCE_URL,
            category = LibraryCategory.ICONS,
        ),
    )

internal fun activeDataSources(isFoss: Boolean): ImmutableList<AboutDataSourceItem> =
    (baseDataSources + lyricsDataSources(isFoss)).toImmutableList()

private fun lyricsDataSources(isFoss: Boolean): List<AboutDataSourceItem> {
    val badge = UiText.Resource(I18nRes.string.settings_about_source_lyrics_badge)
    return listOfNotNull(
        AboutDataSourceItem(
            id = "unison",
            title = UiText.Resource(I18nRes.string.settings_about_source_unison_title),
            subtitle = UiText.Resource(I18nRes.string.settings_about_source_unison_subtitle),
            badge = badge,
        ),
        AboutDataSourceItem(
            id = "lrclib",
            title = UiText.Resource(I18nRes.string.settings_about_source_lrclib_title),
            subtitle = UiText.Resource(I18nRes.string.settings_about_source_lrclib_subtitle),
            badge = badge,
        ),
        AboutDataSourceItem(
                id = "better-lyrics",
                title = UiText.Resource(I18nRes.string.settings_about_source_better_title),
                subtitle = UiText.Resource(I18nRes.string.settings_about_source_better_subtitle),
                badge = badge,
            )
            .takeIf { isFoss },
    )
}

private val baseDataSources =
    listOf(
        AboutDataSourceItem(
            id = "local",
            title = UiText.Resource(I18nRes.string.settings_about_source_local_title),
            subtitle = UiText.Resource(I18nRes.string.settings_about_source_local_subtitle),
            badge = UiText.Resource(I18nRes.string.settings_about_source_local_badge),
        ),
        AboutDataSourceItem(
            id = "opensubsonic",
            title = UiText.Resource(I18nRes.string.settings_about_source_opensubsonic_title),
            subtitle = UiText.Resource(I18nRes.string.settings_about_source_opensubsonic_subtitle),
            badge = UiText.Resource(I18nRes.string.settings_about_source_opensubsonic_badge),
        ),
        AboutDataSourceItem(
            id = "jellyfin",
            title = UiText.Resource(I18nRes.string.settings_about_source_jellyfin_title),
            subtitle = UiText.Resource(I18nRes.string.settings_about_source_jellyfin_subtitle),
            badge = UiText.Resource(I18nRes.string.settings_about_source_jellyfin_badge),
        ),
        AboutDataSourceItem(
            id = "plex",
            title = UiText.Resource(I18nRes.string.settings_about_source_plex_title),
            subtitle = UiText.Resource(I18nRes.string.settings_about_source_plex_subtitle),
            badge = UiText.Resource(I18nRes.string.settings_about_source_plex_badge),
        ),
        AboutDataSourceItem(
            id = "radio-browser",
            title = UiText.Resource(I18nRes.string.settings_about_source_radio_browser_title),
            subtitle = UiText.Resource(I18nRes.string.settings_about_source_radio_browser_subtitle),
            badge = UiText.Resource(I18nRes.string.settings_about_source_radio_browser_badge),
        ),
        AboutDataSourceItem(
            id = "geonames",
            title = UiText.Resource(I18nRes.string.settings_about_source_geonames_title),
            subtitle = UiText.Resource(I18nRes.string.settings_about_source_geonames_subtitle),
            badge = UiText.Resource(I18nRes.string.settings_about_source_geonames_badge),
        ),
        AboutDataSourceItem(
            id = "natural-earth",
            title = UiText.Resource(I18nRes.string.settings_about_source_natural_earth_title),
            subtitle = UiText.Resource(I18nRes.string.settings_about_source_natural_earth_subtitle),
            badge = UiText.Resource(I18nRes.string.settings_about_source_natural_earth_badge),
        ),
    )
