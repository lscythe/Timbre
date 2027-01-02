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
import dev.lscythe.app.timbre.core.model.AudioQuality
import dev.lscythe.app.timbre.core.model.AudioQualitySettings
import dev.lscythe.app.timbre.core.model.LyricsSettings
import dev.lscythe.app.timbre.core.model.LyricsSource
import dev.lscythe.app.timbre.core.model.PlainHttpPolicy
import dev.lscythe.app.timbre.core.model.ServerAccountId
import dev.lscythe.app.timbre.core.model.SongPreference
import dev.lscythe.app.timbre.core.model.SourceId
import kotlinx.serialization.Serializable

/** Data-layer persistence DTO for [AudioQualitySettings] stored in DataStore JSON. */
@Serializable
internal data class AudioQualitySettingsDto(
    val streamingQuality: String = AudioQuality.LOSSLESS.name,
    val downloadQuality: String = AudioQuality.LOSSLESS.name,
    val isDataSaverEnabled: Boolean = false,
    val isDolbyAtmosPreferred: Boolean = false,
    val providerOrder: List<String> = emptyList(),
    val songPreference: String = SongPreference.ON_PHONE.name,
)

@Serializable
internal data class LyricsSettingsDto(
    val isOnlineLookupEnabled: Boolean? = null,
    val sourceOrder: List<String> = LyricsSettings().sourceOrder.map(LyricsSource::name),
    val disabledSources: Set<String> =
        LyricsSettings().disabledSources.mapTo(HashSet(), LyricsSource::name),
)

private fun LyricsSettingsDto.toDomain(): LyricsSettings =
    LyricsSettings(
        isOnlineLookupEnabled = isOnlineLookupEnabled,
        sourceOrder = sourceOrder.mapNotNull(::lyricsSourceNamed),
        disabledSources = disabledSources.mapNotNull(::lyricsSourceNamed).toSet(),
    )

private fun LyricsSettings.toDto(): LyricsSettingsDto =
    LyricsSettingsDto(
        isOnlineLookupEnabled = isOnlineLookupEnabled,
        sourceOrder = sourceOrder.map(LyricsSource::name),
        disabledSources = disabledSources.mapTo(HashSet(), LyricsSource::name),
    )

private fun lyricsSourceNamed(name: String): LyricsSource? =
    LyricsSource.entries.firstOrNull { it.name == name }

/** Data-layer persistence DTO for [TimbreSettings] stored in DataStore JSON. */
@Serializable
internal data class TimbreSettingsDto(
    val audioQuality: AudioQualitySettingsDto = AudioQualitySettingsDto(),
    val themeMode: String = ThemeMode.SYSTEM.name,
    val appLanguage: String = AppLanguage.SYSTEM.name,
    val isDynamicColorEnabled: Boolean = true,
    val activeSduiTemplateId: String? = null,
    val streamInfoBadgeTemplate: String = TimbreSettings.DEFAULT_STREAM_INFO_BADGE_TEMPLATE,
    val localMusicFolders: List<String> = emptyList(),
    val isLocalSourceEnabled: Boolean = true,
    val localLibrary: LocalLibrarySettings = LocalLibrarySettings(),
    val artworkDisplayStyle: String = ArtworkDisplayStyle.COVER.name,
    val isAutoplayEnabled: Boolean = true,
    val isRemoteAutoSyncEnabled: Boolean = true,
    val lastLocalScan: LocalScanRecord? = null,
    val plainHttpPolicy: String = PlainHttpPolicy.HOME_NETWORK.name,
    val plainHttpBlockedServerIds: Set<String> = emptySet(),
    val radioHomeCityId: String? = null,
    val favoriteRadioStationIds: Set<String> = emptySet(),
    val lyrics: LyricsSettingsDto = LyricsSettingsDto(),
)

internal fun TimbreSettingsDto.toDomain(): TimbreSettings =
    TimbreSettings(
        audioQuality =
            AudioQualitySettings(
                streamingQuality =
                    AudioQuality.entries.firstOrNull { it.name == audioQuality.streamingQuality }
                        ?: AudioQuality.LOSSLESS,
                downloadQuality =
                    AudioQuality.entries.firstOrNull { it.name == audioQuality.downloadQuality }
                        ?: AudioQuality.LOSSLESS,
                isDataSaverEnabled = audioQuality.isDataSaverEnabled,
                isDolbyAtmosPreferred = audioQuality.isDolbyAtmosPreferred,
                providerOrder = audioQuality.providerOrder.map(::SourceId),
                songPreference =
                    SongPreference.entries.firstOrNull { it.name == audioQuality.songPreference }
                        ?: SongPreference.ON_PHONE,
            ),
        themeMode = ThemeMode.entries.firstOrNull { it.name == themeMode } ?: ThemeMode.SYSTEM,
        appLanguage =
            AppLanguage.entries.firstOrNull { it.name == appLanguage } ?: AppLanguage.SYSTEM,
        isDynamicColorEnabled = isDynamicColorEnabled,
        activeSduiTemplateId = activeSduiTemplateId,
        streamInfoBadgeTemplate = streamInfoBadgeTemplate,
        localMusicFolders = localMusicFolders,
        isLocalSourceEnabled = isLocalSourceEnabled,
        localLibrary = localLibrary,
        artworkDisplayStyle =
            ArtworkDisplayStyle.entries.firstOrNull { it.name == artworkDisplayStyle }
                ?: ArtworkDisplayStyle.COVER,
        isAutoplayEnabled = isAutoplayEnabled,
        isRemoteAutoSyncEnabled = isRemoteAutoSyncEnabled,
        lastLocalScan = lastLocalScan,
        plainHttpPolicy =
            PlainHttpPolicy.entries.firstOrNull { it.name == plainHttpPolicy }
                ?: PlainHttpPolicy.HOME_NETWORK,
        plainHttpBlockedServerIds = plainHttpBlockedServerIds.map(::ServerAccountId).toSet(),
        radioHomeCityId = radioHomeCityId,
        favoriteRadioStationIds = favoriteRadioStationIds,
        lyrics = lyrics.toDomain(),
    )

internal fun TimbreSettings.toDto(): TimbreSettingsDto =
    TimbreSettingsDto(
        audioQuality =
            AudioQualitySettingsDto(
                streamingQuality = audioQuality.streamingQuality.name,
                downloadQuality = audioQuality.downloadQuality.name,
                isDataSaverEnabled = audioQuality.isDataSaverEnabled,
                isDolbyAtmosPreferred = audioQuality.isDolbyAtmosPreferred,
                providerOrder = audioQuality.providerOrder.map(SourceId::value),
                songPreference = audioQuality.songPreference.name,
            ),
        themeMode = themeMode.name,
        appLanguage = appLanguage.name,
        isDynamicColorEnabled = isDynamicColorEnabled,
        activeSduiTemplateId = activeSduiTemplateId,
        streamInfoBadgeTemplate = streamInfoBadgeTemplate,
        localMusicFolders = localMusicFolders,
        isLocalSourceEnabled = isLocalSourceEnabled,
        localLibrary = localLibrary,
        artworkDisplayStyle = artworkDisplayStyle.name,
        isAutoplayEnabled = isAutoplayEnabled,
        isRemoteAutoSyncEnabled = isRemoteAutoSyncEnabled,
        lastLocalScan = lastLocalScan,
        plainHttpPolicy = plainHttpPolicy.name,
        plainHttpBlockedServerIds = plainHttpBlockedServerIds.map(ServerAccountId::value).toSet(),
        radioHomeCityId = radioHomeCityId,
        favoriteRadioStationIds = favoriteRadioStationIds,
        lyrics = lyrics.toDto(),
    )
