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

package dev.lscythe.app.timbre.core.preferences

import dev.lscythe.app.timbre.core.model.ArtworkDisplayStyle
import dev.lscythe.app.timbre.core.model.AudioQualitySettings
import kotlinx.serialization.Serializable

@Serializable
enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

@Serializable
enum class AppLanguage(val languageTag: String?) {
    SYSTEM(languageTag = null),
    ENGLISH(languageTag = "en"),
}

@Serializable data class LocalScanRecord(val completedAtEpochMs: Long, val trackCount: Int)

@Serializable
data class TimbreSettings(
    val audioQuality: AudioQualitySettings = AudioQualitySettings(),
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val appLanguage: AppLanguage = AppLanguage.SYSTEM,
    val isDynamicColorEnabled: Boolean = true,
    val activeSduiTemplateId: String? = null,
    val streamInfoBadgeTemplate: String = DEFAULT_STREAM_INFO_BADGE_TEMPLATE,
    val localMusicFolders: List<String> = emptyList(),
    val artworkDisplayStyle: ArtworkDisplayStyle = ArtworkDisplayStyle.COVER,
    val isAutoplayEnabled: Boolean = true,
    val isRemoteAutoSyncEnabled: Boolean = true,
    val lastLocalScan: LocalScanRecord? = null,
) {
    companion object {
        const val DEFAULT_STREAM_INFO_BADGE_TEMPLATE: String = "{codec} · {bits} · {khz}"
    }
}
