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

package dev.lscythe.app.timbre.feature.settings

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import dev.lscythe.app.timbre.core.navigation.EntryProviderInstaller
import dev.lscythe.app.timbre.core.navigation.Navigator
import dev.lscythe.app.timbre.core.navigation.RadioDestination
import dev.lscythe.app.timbre.core.navigation.SETTINGS_SUB_CONTENT_KEY_PREFIX
import dev.lscythe.app.timbre.core.navigation.SettingsAboutDestination
import dev.lscythe.app.timbre.core.navigation.SettingsAppearanceDestination
import dev.lscythe.app.timbre.core.navigation.SettingsDuplicatesDestination
import dev.lscythe.app.timbre.core.navigation.SettingsExtensionsDestination
import dev.lscythe.app.timbre.core.navigation.SettingsLocalFilesDestination
import dev.lscythe.app.timbre.core.navigation.SettingsLocalLibraryDestination
import dev.lscythe.app.timbre.core.navigation.SettingsLyricsDestination
import dev.lscythe.app.timbre.core.navigation.SettingsQualityDestination
import dev.lscythe.app.timbre.core.navigation.SettingsRoute as SettingsDestination
import dev.lscythe.app.timbre.core.navigation.SettingsServerDetailDestination
import dev.lscythe.app.timbre.core.navigation.SettingsSourcesDestination
import dev.lscythe.app.timbre.feature.settings.about.SettingsAboutRoute
import dev.lscythe.app.timbre.feature.settings.duplicates.SettingsDuplicatesRoute
import dev.lscythe.app.timbre.feature.settings.hub.SettingsAppearanceRoute
import dev.lscythe.app.timbre.feature.settings.hub.SettingsQualityRoute
import dev.lscythe.app.timbre.feature.settings.hub.SettingsRoute
import dev.lscythe.app.timbre.feature.settings.localfiles.LocalFilesRoute
import dev.lscythe.app.timbre.feature.settings.localfiles.LocalLibrarySettingsRoute
import dev.lscythe.app.timbre.feature.settings.lyrics.SettingsLyricsRoute
import dev.lscythe.app.timbre.feature.settings.sources.SettingsExtensionsRoute
import dev.lscythe.app.timbre.feature.settings.sources.SettingsServerDetailRoute
import dev.lscythe.app.timbre.feature.settings.sources.SettingsSourcesRoute

fun settingsEntryProviderInstaller(): EntryProviderInstaller = { navigator ->
    entry<SettingsDestination> {
        SettingsRoute(
            onOpenSources = { navigator.navigate(SettingsSourcesDestination) },
            onOpenAppearance = { navigator.navigate(SettingsAppearanceDestination) },
            onOpenQuality = { navigator.navigate(SettingsQualityDestination) },
            onOpenAbout = { navigator.navigate(SettingsAboutDestination) },
            onOpenLyrics = { navigator.navigate(SettingsLyricsDestination) },
            onOpenRadio = { navigator.navigate(RadioDestination) },
        )
    }
    installSourcesEntries(navigator)
    entry<SettingsLyricsDestination>(
        clazzContentKey = { "${SETTINGS_SUB_CONTENT_KEY_PREFIX}lyrics" },
    ) {
        SettingsLyricsRoute(onBack = navigator::goBack)
    }
    entry<SettingsAppearanceDestination>(
        clazzContentKey = { "${SETTINGS_SUB_CONTENT_KEY_PREFIX}appearance" },
    ) {
        SettingsAppearanceRoute(onBack = navigator::goBack)
    }
    entry<SettingsQualityDestination>(
        clazzContentKey = { "${SETTINGS_SUB_CONTENT_KEY_PREFIX}quality" },
    ) {
        SettingsQualityRoute(onBack = navigator::goBack)
    }
    entry<SettingsAboutDestination>(
        clazzContentKey = { "${SETTINGS_SUB_CONTENT_KEY_PREFIX}about" },
    ) {
        SettingsAboutRoute(onBack = navigator::goBack)
    }
}

private fun EntryProviderScope<NavKey>.installSourcesEntries(navigator: Navigator) {
    entry<SettingsSourcesDestination>(
        clazzContentKey = { "${SETTINGS_SUB_CONTENT_KEY_PREFIX}sources" },
    ) {
        SettingsSourcesRoute(
            onBack = navigator::goBack,
            onOpenServer = { serverId ->
                navigator.navigate(SettingsServerDetailDestination(serverId.value))
            },
            onOpenExtensions = { navigator.navigate(SettingsExtensionsDestination) },
            onOpenDuplicates = { navigator.navigate(SettingsDuplicatesDestination) },
            onOpenLocalFiles = { navigator.navigate(SettingsLocalFilesDestination) },
            onOpenRadio = { navigator.navigate(RadioDestination) },
        )
    }
    entry<SettingsLocalFilesDestination>(
        clazzContentKey = { "${SETTINGS_SUB_CONTENT_KEY_PREFIX}local-files" },
    ) {
        LocalFilesRoute(
            onBack = navigator::goBack,
            onOpenLocalLibrary = { navigator.navigate(SettingsLocalLibraryDestination) },
        )
    }
    entry<SettingsLocalLibraryDestination>(
        clazzContentKey = { "${SETTINGS_SUB_CONTENT_KEY_PREFIX}local-library" },
    ) {
        LocalLibrarySettingsRoute(onBack = navigator::goBack)
    }
    entry<SettingsDuplicatesDestination>(
        clazzContentKey = { "${SETTINGS_SUB_CONTENT_KEY_PREFIX}duplicates" },
    ) {
        SettingsDuplicatesRoute(onBack = navigator::goBack)
    }
    entry<SettingsServerDetailDestination>(
        clazzContentKey = { destination ->
            "${SETTINGS_SUB_CONTENT_KEY_PREFIX}server:${destination.accountId}"
        },
    ) { destination ->
        SettingsServerDetailRoute(accountId = destination.accountId, onBack = navigator::goBack)
    }
    entry<SettingsExtensionsDestination>(
        clazzContentKey = { "${SETTINGS_SUB_CONTENT_KEY_PREFIX}extensions" },
    ) {
        SettingsExtensionsRoute(onBack = navigator::goBack)
    }
}
