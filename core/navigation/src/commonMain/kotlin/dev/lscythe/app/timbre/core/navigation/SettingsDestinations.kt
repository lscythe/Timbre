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

package dev.lscythe.app.timbre.core.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

const val SETTINGS_SUB_CONTENT_KEY_PREFIX: String = "settings-sub:"

@Serializable data object SettingsSourcesDestination : NavKey

@Serializable data class SettingsServerDetailDestination(val accountId: String) : NavKey

@Serializable data object SettingsDuplicatesDestination : NavKey

@Serializable data object SettingsLocalFilesDestination : NavKey

@Serializable data object SettingsLocalLibraryDestination : NavKey

@Serializable data object SettingsExtensionsDestination : NavKey

@Serializable data object SettingsAppearanceDestination : NavKey

@Serializable data object SettingsQualityDestination : NavKey

@Serializable data object SettingsAboutDestination : NavKey

@Serializable data object SettingsLyricsDestination : NavKey
