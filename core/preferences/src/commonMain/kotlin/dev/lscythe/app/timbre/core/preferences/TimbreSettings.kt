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
import dev.lscythe.app.timbre.core.model.LyricsSettings
import dev.lscythe.app.timbre.core.model.PlainHttpPolicy
import dev.lscythe.app.timbre.core.model.ServerAccountId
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
enum class LocalRescanSchedule {
    ON_CHANGE,
    ON_LAUNCH,
    MANUAL_ONLY,
}

@Serializable
enum class LocalAudioFileType(val extensions: Set<String>) {
    MP3(setOf("mp3")),
    FLAC(setOf("flac")),
    WAV(setOf("wav")),
    AAC(setOf("m4a", "aac", "mp4")),
    OGG(setOf("ogg", "oga", "opus")),
    OTHER(setOf("wma", "aiff", "aif", "alac", "wv", "ape")),
}

@Serializable
enum class LocalCoverArtPreference {
    EMBEDDED_AND_FOLDER,
    NONE,
}

@Serializable
data class LocalLibrarySettings(
    val skippedFolders: List<String> = DEFAULT_SKIPPED_FOLDERS,
    val rescanSchedule: LocalRescanSchedule = LocalRescanSchedule.ON_CHANGE,
    val enabledFileTypes: Set<LocalAudioFileType> = LocalAudioFileType.entries.toSet(),
    val coverArtPreference: LocalCoverArtPreference = LocalCoverArtPreference.EMBEDDED_AND_FOLDER,
    val isImportM3uPlaylistsEnabled: Boolean = true,
) {
    companion object {
        val DEFAULT_SKIPPED_FOLDERS: List<String> =
            listOf("WhatsApp Audio", "Recordings", "Ringtones", "Notifications", "Alarms")
    }
}

@Serializable
data class TimbreSettings(
    val audioQuality: AudioQualitySettings = AudioQualitySettings(),
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val appLanguage: AppLanguage = AppLanguage.SYSTEM,
    val isDynamicColorEnabled: Boolean = true,
    val activeSduiTemplateId: String? = null,
    val streamInfoBadgeTemplate: String = DEFAULT_STREAM_INFO_BADGE_TEMPLATE,
    val localMusicFolders: List<String> = emptyList(),
    val isLocalSourceEnabled: Boolean = true,
    val localLibrary: LocalLibrarySettings = LocalLibrarySettings(),
    val artworkDisplayStyle: ArtworkDisplayStyle = ArtworkDisplayStyle.COVER,
    val isAutoplayEnabled: Boolean = true,
    val isRemoteAutoSyncEnabled: Boolean = true,
    val lastLocalScan: LocalScanRecord? = null,
    val plainHttpPolicy: PlainHttpPolicy = PlainHttpPolicy.HOME_NETWORK,
    val plainHttpBlockedServerIds: Set<ServerAccountId> = emptySet(),
    val radioHomeCityId: String? = null,
    val favoriteRadioStationIds: Set<String> = emptySet(),
    val lyrics: LyricsSettings = LyricsSettings(),
) {
    companion object {
        const val DEFAULT_STREAM_INFO_BADGE_TEMPLATE: String = "{codec} · {bits} · {khz}"
    }
}
