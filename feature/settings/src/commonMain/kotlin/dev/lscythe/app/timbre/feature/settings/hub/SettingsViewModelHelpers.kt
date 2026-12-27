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

import arrow.core.Either
import arrow.core.flatMap
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.common.BuildCapabilities
import dev.lscythe.app.timbre.core.common.LocalTimeProvider
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.settings_connection_connected
import dev.lscythe.app.timbre.core.i18n.settings_connection_protocol_with_api
import dev.lscythe.app.timbre.core.i18n.settings_message_synced_tracks
import dev.lscythe.app.timbre.core.i18n.settings_message_synced_tracks_from_server
import dev.lscythe.app.timbre.core.model.AudioDeviceCapabilities
import dev.lscythe.app.timbre.core.model.AudioQuality
import dev.lscythe.app.timbre.core.model.AudioStreamInfo
import dev.lscythe.app.timbre.core.model.DecoderKind
import dev.lscythe.app.timbre.core.model.EffectiveQualityResolver
import dev.lscythe.app.timbre.core.model.ServerAccountId
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.model.StreamInfoTokenFormatter
import dev.lscythe.app.timbre.core.preferences.TimbreSettings
import dev.lscythe.app.timbre.core.preferences.TimbreSettingsRepository
import dev.lscythe.app.timbre.domain.library.SyncSummary
import dev.lscythe.app.timbre.domain.radio.RadioCity
import dev.lscythe.app.timbre.domain.radio.RadioRepository
import dev.lscythe.app.timbre.domain.server.RemoteSyncScheduler
import dev.lscythe.app.timbre.domain.server.RemoveServerAccountUseCase
import dev.lscythe.app.timbre.domain.server.SaveServerAccountUseCase
import dev.lscythe.app.timbre.domain.server.ServerAccount
import dev.lscythe.app.timbre.domain.server.ServerAccountDraft
import dev.lscythe.app.timbre.domain.server.ServerAccountRepository
import dev.lscythe.app.timbre.domain.server.ServerConnectionInfo
import dev.lscythe.app.timbre.domain.server.ServerConnectionTester
import dev.lscythe.app.timbre.domain.server.ServerSyncCoordinator
import dev.lscythe.app.timbre.domain.server.ServerType
import dev.lscythe.app.timbre.domain.server.SyncServerAccountUseCase
import dev.lscythe.app.timbre.domain.server.ToggleServerAccountUseCase
import dev.lscythe.app.timbre.feature.settings.localfiles.toUi
import dev.lscythe.app.timbre.feature.settings.sources.UpcomingSourcesUiState
import dev.lscythe.app.timbre.feature.settings.sources.toSourcePreferencesUi
import dev.lscythe.app.timbre.feature.settings.sources.withSourceMoved
import dev.zacsweers.metro.Inject
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableMap
import kotlinx.collections.immutable.toImmutableSet
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

private val PreviewDeviceCapabilities =
    AudioDeviceCapabilities(
        nativeCodecs = setOf("audio/flac", "audio/mp4a-latm", "audio/opus"),
        maxNativeSampleRateHz = 48_000,
        isDolbyAtmosSupported = false,
        isBuiltinFfmpegAvailable = true,
    )

private val PreviewStreamInfo =
    AudioStreamInfo(
        codec = "FLAC",
        sampleRateHz = 96_000,
        bitrateKbps = 2_845,
        bitDepth = 24,
        fileSizeBytes = 44_669_337L,
        quality = AudioQuality.HI_RES_LOSSLESS,
        decoderKind = DecoderKind.BUILTIN_FFMPEG,
        sourceId = SourceId("builtin.local"),
    )

@Inject
class SettingsServerUseCases(
    val saveServerAccount: SaveServerAccountUseCase,
    val syncServerAccount: SyncServerAccountUseCase,
    val removeServerAccount: RemoveServerAccountUseCase,
    val toggleServerAccount: ToggleServerAccountUseCase,
)

@Inject
class SettingsServerDependencies(
    val accountRepository: ServerAccountRepository,
    val connectionTester: ServerConnectionTester,
    val remoteSyncScheduler: RemoteSyncScheduler,
    val appScope: CoroutineScope,
    val syncCoordinator: ServerSyncCoordinator,
    val useCases: SettingsServerUseCases,
)

@Inject
class SettingsEnvironment(
    val buildCapabilities: BuildCapabilities,
    val localTimeProvider: LocalTimeProvider,
    val radioRepository: RadioRepository,
)

internal data class SettingsUiSnapshot(
    val accounts: List<ServerAccount>,
    val syncingAccountIds: Set<ServerAccountId>,
    val settings: TimbreSettings,
    val buildCapabilities: BuildCapabilities,
    val localTimeProvider: LocalTimeProvider,
    val editorState: ServerEditorUiState?,
    val pendingRemovalAccountId: ServerAccountId?,
    val upcomingSources: UpcomingSourcesUiState = UpcomingSourcesUiState(),
    val savedServerTests: Map<ServerAccountId, ConnectionTestState> = emptyMap(),
    val possibleDuplicateCount: Int = 0,
    val radioHomeCity: RadioCity? = null,
    val radioCities: ImmutableList<RadioCity> = persistentListOf(),
)

internal fun buildSettingsUiState(snapshot: SettingsUiSnapshot): SettingsUiState {
    val sourcePreferences = snapshot.settings.toSourcePreferencesUi()
    val serverItems =
        snapshot.accounts
            .map { account ->
                account.toUi(
                    isSyncing = account.id in snapshot.syncingAccountIds,
                    isPlainHttpBlocked =
                        sourcePreferences.isPlainHttpBlocked(account.id, account.baseUrl),
                )
            }
            .toImmutableList()
    val pendingRemoval =
        snapshot.pendingRemovalAccountId?.let { targetId ->
            serverItems.firstOrNull { item -> item.id == targetId }
        }
    val effectiveQuality =
        EffectiveQualityResolver.resolve(
            settings = snapshot.settings.audioQuality,
            capabilities = PreviewDeviceCapabilities,
        )
    val formattedBadge =
        StreamInfoTokenFormatter.format(
            template = snapshot.settings.streamInfoBadgeTemplate,
            info = PreviewStreamInfo,
        )
    return SettingsUiState(
        servers = serverItems,
        syncingAccountIds = snapshot.syncingAccountIds.toImmutableSet(),
        isRemoteAutoSyncEnabled = snapshot.settings.isRemoteAutoSyncEnabled,
        streamingQuality = snapshot.settings.audioQuality.streamingQuality,
        effectiveQuality = effectiveQuality,
        isDataSaverEnabled = snapshot.settings.audioQuality.isDataSaverEnabled,
        themeMode = snapshot.settings.themeMode,
        appLanguage = snapshot.settings.appLanguage,
        artworkDisplayStyle = snapshot.settings.artworkDisplayStyle,
        formattedStreamBadge = formattedBadge,
        distributionLabel = snapshot.buildCapabilities.distribution.name,
        isExternalExtensionsSupported = snapshot.buildCapabilities.isExternalExtensionsSupported,
        editorState = snapshot.editorState,
        pendingRemovalServer = pendingRemoval,
        upcomingSources = snapshot.upcomingSources,
        sourcePreferences = sourcePreferences,
        savedServerTests = snapshot.savedServerTests.toImmutableMap(),
        possibleDuplicateCount = snapshot.possibleDuplicateCount,
        lastLocalScan = snapshot.settings.lastLocalScan?.toUi(snapshot.localTimeProvider),
        radioHomeCity = snapshot.radioHomeCity,
        radioCities = snapshot.radioCities,
    )
}

internal fun ServerAccount.toConnectionDraft(): ServerAccountDraft =
    ServerAccountDraft(
        id = id,
        serverType = serverType,
        displayName = displayName,
        baseUrl = baseUrl,
        username = username,
        password = null,
        isLegacyAuthEnabled = isLegacyAuthEnabled,
        isEnabled = isEnabled,
    )

internal fun ServerAccount.toUi(
    isSyncing: Boolean,
    isPlainHttpBlocked: Boolean,
): ServerAccountUi =
    ServerAccountUi(
        id = id,
        sourceId = sourceId,
        displayName = displayName,
        baseUrl = baseUrl,
        username = username,
        serverTypeLabel = serverType.toDisplayLabel(),
        isEnabled = isEnabled,
        isLegacyAuthEnabled = isLegacyAuthEnabled,
        trackCount = trackCount,
        lastSyncedAtEpochMs = lastSyncedAtEpochMs,
        lastSyncError = lastSyncError,
        isSyncing = isSyncing,
        isPlainHttpBlocked = isPlainHttpBlocked,
    )

internal fun ServerType.toDisplayLabel(): String =
    when (this) {
        ServerType.OPENSUBSONIC -> "OPENSUBSONIC"
        ServerType.JELLYFIN -> "JELLYFIN"
        ServerType.PLEX -> "PLEX"
    }

internal fun buildServerAccountDraft(
    editor: ServerEditorUiState,
    input: ServerEditorFormInput,
): ServerAccountDraft =
    ServerAccountDraft(
        id = editor.editingAccountId,
        serverType = input.serverType,
        displayName = input.displayName.trim(),
        baseUrl = input.baseUrl.trim(),
        username = input.username.trim(),
        password = input.password.ifBlank { null },
        isLegacyAuthEnabled = input.isLegacyAuthEnabled,
        isEnabled = editor.isEnabled,
        isPlainHttpConfirmed = input.isPlainHttpConfirmed,
    )

internal fun formatConnectionSuccess(info: ServerConnectionInfo): UiText {
    val serverIdentity =
        listOfNotNull(
                info.serverType?.takeIf(String::isNotBlank),
                info.serverVersion?.takeIf(String::isNotBlank),
            )
            .joinToString(" ")
    val protocolLabel =
        when {
            info.serverType?.contains("Jellyfin", ignoreCase = true) == true -> {
                "Jellyfin"
            }
            info.serverType?.contains("Plex", ignoreCase = true) == true -> {
                "Plex"
            }
            info.isOpenSubsonic -> {
                "OpenSubsonic"
            }
            else -> {
                "Subsonic"
            }
        }
    val apiVersion = info.apiVersion?.takeIf(String::isNotBlank)
    val protocolDetail: UiText =
        if (apiVersion != null) {
            UiText.Resource(
                I18nRes.string.settings_connection_protocol_with_api,
                protocolLabel,
                apiVersion,
            )
        } else {
            UiText.Dynamic(protocolLabel)
        }
    val details = buildList {
        if (serverIdentity.isNotBlank()) add(UiText.Dynamic(serverIdentity))
        add(protocolDetail)
    }
    return UiText.Resource(
        I18nRes.string.settings_connection_connected,
        UiText.Joined(details.toImmutableList()),
    )
}

internal fun formatSyncSummaryMessage(
    serverName: String?,
    summary: SyncSummary,
): UiText =
    if (serverName.isNullOrBlank()) {
        UiText.Plural(
            I18nRes.plurals.settings_message_synced_tracks,
            summary.scannedCount,
            summary.scannedCount,
        )
    } else {
        UiText.Plural(
            I18nRes.plurals.settings_message_synced_tracks_from_server,
            summary.scannedCount,
            summary.scannedCount,
            serverName,
        )
    }

internal fun applyPreferenceAction(
    current: TimbreSettings,
    action: SettingsPreferenceAction,
): TimbreSettings =
    when (action) {
        is SettingsPreferenceAction.SetRemoteAutoSync ->
            current.copy(isRemoteAutoSyncEnabled = action.isEnabled)
        is SettingsPreferenceAction.SetStreamingQuality ->
            current.copy(
                audioQuality = current.audioQuality.copy(streamingQuality = action.quality),
            )
        is SettingsPreferenceAction.SetDataSaver ->
            current.copy(
                audioQuality = current.audioQuality.copy(isDataSaverEnabled = action.isEnabled),
            )
        is SettingsPreferenceAction.SetThemeMode -> current.copy(themeMode = action.mode)
        is SettingsPreferenceAction.SetAppLanguage -> current.copy(appLanguage = action.language)
        is SettingsPreferenceAction.SetArtworkDisplayStyle ->
            current.copy(artworkDisplayStyle = action.style)
        is SettingsPreferenceAction.MoveSource ->
            current.withSourceMoved(action.sourceId, action.offset, action.serverSourceIds)
        is SettingsPreferenceAction.SelectSongPreference ->
            current.copy(
                audioQuality = current.audioQuality.copy(songPreference = action.preference),
            )
        is SettingsPreferenceAction.SelectPlainHttpPolicy ->
            current.copy(plainHttpPolicy = action.policy)
        is SettingsPreferenceAction.SetPlainHttpAllowed ->
            current.withPlainHttpAllowed(action.serverId, action.isAllowed)
        is SettingsPreferenceAction.SetRadioHomeCity ->
            current.copy(radioHomeCityId = action.cityId)
    }

private fun TimbreSettings.withPlainHttpAllowed(
    serverId: ServerAccountId,
    isAllowed: Boolean,
): TimbreSettings =
    copy(
        plainHttpBlockedServerIds =
            if (isAllowed) {
                plainHttpBlockedServerIds - serverId
            } else {
                plainHttpBlockedServerIds + serverId
            },
    )

internal suspend fun TimbreSettingsRepository.saveWithConfirmedPlainHttp(
    draft: ServerAccountDraft,
    save: suspend (ServerAccountDraft) -> Either<AppError, ServerAccount>,
): Either<AppError, ServerAccount> {
    val serverId = draft.id
    if (serverId == null || !draft.isPlainHttpConfirmed) return save(draft)
    val allow = SettingsPreferenceAction.SetPlainHttpAllowed(serverId, isAllowed = true)
    val block = SettingsPreferenceAction.SetPlainHttpAllowed(serverId, isAllowed = false)
    var isInitiallyBlocked = false
    return update { current ->
        isInitiallyBlocked = serverId in current.plainHttpBlockedServerIds
        applyPreferenceAction(current, allow)
    }
        .flatMap { save(draft) }
        .onLeft {
            if (isInitiallyBlocked) update { current -> applyPreferenceAction(current, block) }
        }
}

internal fun updateEditorSession(
    editorState: MutableStateFlow<ServerEditorUiState?>,
    sessionId: Long,
    transform: (ServerEditorUiState) -> ServerEditorUiState?,
) {
    editorState.update { current ->
        if (current?.sessionId == sessionId) transform(current) else current
    }
}

internal fun ConnectionTestState.resetIfTesting(): ConnectionTestState =
    if (this is ConnectionTestState.Testing) ConnectionTestState.Idle else this
