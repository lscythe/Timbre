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

import androidx.compose.runtime.Immutable
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.model.ArtworkDisplayStyle
import dev.lscythe.app.timbre.core.model.AudioQuality
import dev.lscythe.app.timbre.core.model.PlainHttpPolicy
import dev.lscythe.app.timbre.core.model.ServerAccountId
import dev.lscythe.app.timbre.core.model.SongPreference
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.preferences.AppLanguage
import dev.lscythe.app.timbre.core.preferences.ThemeMode
import dev.lscythe.app.timbre.domain.radio.RadioCity
import dev.lscythe.app.timbre.domain.server.ServerType
import dev.lscythe.app.timbre.feature.settings.localfiles.LastLocalScanUi
import dev.lscythe.app.timbre.feature.settings.sources.AddSourceStep
import dev.lscythe.app.timbre.feature.settings.sources.SourcePreferencesUi
import dev.lscythe.app.timbre.feature.settings.sources.UpcomingSourcesUiState
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.persistentSetOf

@Immutable
data class SettingsUiState(
    val servers: ImmutableList<ServerAccountUi> = persistentListOf(),
    val syncingAccountIds: ImmutableSet<ServerAccountId> = persistentSetOf(),
    val isRemoteAutoSyncEnabled: Boolean = true,
    val streamingQuality: AudioQuality = AudioQuality.LOSSLESS,
    val effectiveQuality: AudioQuality = AudioQuality.LOSSLESS,
    val isDataSaverEnabled: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val appLanguage: AppLanguage = AppLanguage.SYSTEM,
    val artworkDisplayStyle: ArtworkDisplayStyle = ArtworkDisplayStyle.COVER,
    val formattedStreamBadge: String = "",
    val distributionLabel: String = "",
    val isExternalExtensionsSupported: Boolean = false,
    val editorState: ServerEditorUiState? = null,
    val pendingRemovalServer: ServerAccountUi? = null,
    val upcomingSources: UpcomingSourcesUiState = UpcomingSourcesUiState(),
    val sourcePreferences: SourcePreferencesUi = SourcePreferencesUi(),
    val savedServerTests: ImmutableMap<ServerAccountId, ConnectionTestState> = persistentMapOf(),
    val possibleDuplicateCount: Int = 0,
    val lastLocalScan: LastLocalScanUi? = null,
    val radioHomeCity: RadioCity? = null,
    val radioCities: ImmutableList<RadioCity> = persistentListOf(),
)

@Immutable
data class ServerAccountUi(
    val id: ServerAccountId,
    val sourceId: SourceId,
    val displayName: String,
    val baseUrl: String,
    val username: String,
    val serverTypeLabel: String,
    val isEnabled: Boolean,
    val isLegacyAuthEnabled: Boolean,
    val trackCount: Int,
    val lastSyncedAtEpochMs: Long?,
    val lastSyncError: String?,
    val isSyncing: Boolean,
    val isPlainHttpBlocked: Boolean,
)

@Immutable
sealed interface ConnectionTestState {
    data object Idle : ConnectionTestState

    data object Testing : ConnectionTestState

    @Immutable data class Success(val summary: UiText) : ConnectionTestState

    @Immutable data class Failure(val message: String) : ConnectionTestState
}

@Immutable
data class ServerEditorUiState(
    val sessionId: Long = 0L,
    val editingAccountId: ServerAccountId? = null,
    val serverType: ServerType = ServerType.OPENSUBSONIC,
    val initialDisplayName: String = "",
    val initialBaseUrl: String = "",
    val initialUsername: String = "",
    val isInitialLegacyAuthEnabled: Boolean = false,
    val isEnabled: Boolean = true,
    val startStep: AddSourceStep = AddSourceStep.SERVICE,
    val isSaving: Boolean = false,
    val saveError: String? = null,
    val connectionTest: ConnectionTestState = ConnectionTestState.Idle,
) {
    val isEditMode: Boolean
        get() = editingAccountId != null
}

@Immutable
data class ServerEditorFormInput(
    val displayName: String,
    val baseUrl: String,
    val username: String,
    val password: String,
    val isLegacyAuthEnabled: Boolean,
    val isPlainHttpConfirmed: Boolean = false,
    val serverType: ServerType = ServerType.OPENSUBSONIC,
)

@Immutable
data class SettingsHubActions(
    val onOpenSources: () -> Unit,
    val onOpenAppearance: () -> Unit,
    val onOpenQuality: () -> Unit,
    val onOpenAbout: () -> Unit,
    val onOpenLyrics: () -> Unit,
    val onOpenRadioHomePicker: () -> Unit = {},
    val onShowComingSoon: (UiText) -> Unit,
)

@Immutable
data class SettingsScreenActions(
    val onSelectStreamingQuality: (AudioQuality) -> Unit,
    val onToggleDataSaver: (Boolean) -> Unit,
    val onSelectThemeMode: (ThemeMode) -> Unit,
    val onSelectAppLanguage: (AppLanguage) -> Unit,
    val onSelectArtworkStyle: (ArtworkDisplayStyle) -> Unit,
)

sealed interface SettingsPreferenceAction {
    data class SetRemoteAutoSync(val isEnabled: Boolean) : SettingsPreferenceAction

    data class SetStreamingQuality(val quality: AudioQuality) : SettingsPreferenceAction

    data class SetDataSaver(val isEnabled: Boolean) : SettingsPreferenceAction

    data class SetThemeMode(val mode: ThemeMode) : SettingsPreferenceAction

    data class SetAppLanguage(val language: AppLanguage) : SettingsPreferenceAction

    data class SetArtworkDisplayStyle(val style: ArtworkDisplayStyle) : SettingsPreferenceAction

    data class MoveSource(
        val sourceId: SourceId,
        val offset: Int,
        val serverSourceIds: List<SourceId>,
    ) : SettingsPreferenceAction

    data class SelectSongPreference(val preference: SongPreference) : SettingsPreferenceAction

    data class SelectPlainHttpPolicy(val policy: PlainHttpPolicy) : SettingsPreferenceAction

    data class SetPlainHttpAllowed(val serverId: ServerAccountId, val isAllowed: Boolean) :
        SettingsPreferenceAction

    data class SetRadioHomeCity(val cityId: String?) : SettingsPreferenceAction
}

sealed interface SettingsEffect {
    data class ShowMessage(val message: UiText) : SettingsEffect
}
