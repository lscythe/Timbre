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

package dev.lscythe.app.timbre.feature.settings.sources

import androidx.compose.runtime.Immutable
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.settings_add_source_step_caption
import dev.lscythe.app.timbre.core.i18n.settings_configs_count
import dev.lscythe.app.timbre.core.i18n.settings_source_service_plex_signin
import dev.lscythe.app.timbre.core.i18n.settings_source_status_blocked
import dev.lscythe.app.timbre.core.i18n.settings_source_status_local_not_scanned
import dev.lscythe.app.timbre.core.i18n.settings_source_status_local_scanned
import dev.lscythe.app.timbre.core.i18n.settings_source_status_not_synced
import dev.lscythe.app.timbre.core.i18n.settings_source_status_paused
import dev.lscythe.app.timbre.core.i18n.settings_source_status_songs_synced
import dev.lscythe.app.timbre.core.i18n.settings_source_status_sync_failed
import dev.lscythe.app.timbre.core.i18n.settings_source_status_syncing
import dev.lscythe.app.timbre.core.i18n.settings_source_trust_built_in
import dev.lscythe.app.timbre.core.i18n.settings_source_trust_official
import dev.lscythe.app.timbre.core.i18n.settings_source_trust_unofficial
import dev.lscythe.app.timbre.core.i18n.settings_sources_all_online
import dev.lscythe.app.timbre.core.i18n.settings_sources_blocked_count
import dev.lscythe.app.timbre.core.i18n.settings_sources_count
import dev.lscythe.app.timbre.core.i18n.settings_sources_local_files_kind
import dev.lscythe.app.timbre.core.i18n.settings_sources_local_files_name
import dev.lscythe.app.timbre.core.i18n.settings_sources_sync_failed_count
import dev.lscythe.app.timbre.core.i18n.settings_sources_tile_title_with_configs
import dev.lscythe.app.timbre.core.i18n.settings_sources_updates_to_review
import dev.lscythe.app.timbre.core.model.ServerAccountId
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.feature.settings.hub.ServerAccountUi
import dev.lscythe.app.timbre.feature.settings.localfiles.LastLocalScanUi
import org.jetbrains.compose.resources.StringResource

private const val LOCAL_FILES_KEY = "local"

enum class SignInKind {
    NONE,
    API_KEY,
    PASSWORD,
    BROWSER,
    CLIENT_ID,
    DEVICE_CODE,
}

enum class SourceMark {
    OPENSUBSONIC,
    JELLYFIN,
    PLEX,
    LOCAL_FILES,
    SERVICE_CONFIG,
}

enum class SourceService(
    val displayName: String,
    val mark: SourceMark,
    val signInLabel: UiText,
    val signInKind: SignInKind,
    val isAvailable: Boolean,
) {
    OPENSUBSONIC(
        "OpenSubsonic",
        SourceMark.OPENSUBSONIC,
        UiText.Dynamic("NAVIDROME, GONIC…"),
        SignInKind.PASSWORD,
        isAvailable = true,
    ),
    JELLYFIN(
        "Jellyfin",
        SourceMark.JELLYFIN,
        UiText.Dynamic("JELLYFIN SERVER"),
        SignInKind.PASSWORD,
        isAvailable = true,
    ),
    PLEX(
        "Plex",
        SourceMark.PLEX,
        UiText.Resource(I18nRes.string.settings_source_service_plex_signin),
        SignInKind.PASSWORD,
        isAvailable = true,
    ),
}

enum class SourceTrust(val labelRes: StringResource) {
    BUILT_IN(I18nRes.string.settings_source_trust_built_in),
    OFFICIAL(I18nRes.string.settings_source_trust_official),
    UNOFFICIAL(I18nRes.string.settings_source_trust_unofficial),
}

enum class SourceStatusTone {
    OK,
    SYNCING,
    WARNING,
    PAUSED,
    NEUTRAL,
}

@Immutable data class SourceStatus(val text: UiText, val tone: SourceStatusTone)

@Immutable
data class SourceRowUi(
    val key: String,
    val serverId: ServerAccountId?,
    val sourceId: SourceId?,
    val name: UiText,
    val mark: SourceMark,
    val trust: SourceTrust,
    val kindLabel: UiText,
    val status: SourceStatus,
)

fun buildSourceRows(
    servers: List<ServerAccountUi>,
    order: List<SourceId>,
    lastLocalScan: LastLocalScanUi? = null,
): List<SourceRowUi> =
    servers.inSourceOrder(order, ServerAccountUi::sourceId).map(::serverRow) +
        localFilesRow(lastLocalScan)

fun sourceStatus(server: ServerAccountUi): SourceStatus =
    when {
        server.isSyncing ->
            SourceStatus(
                UiText.Resource(I18nRes.string.settings_source_status_syncing),
                SourceStatusTone.SYNCING,
            )
        !server.isEnabled ->
            SourceStatus(
                UiText.Resource(I18nRes.string.settings_source_status_paused),
                SourceStatusTone.PAUSED,
            )
        server.isPlainHttpBlocked ->
            SourceStatus(
                UiText.Resource(I18nRes.string.settings_source_status_blocked),
                SourceStatusTone.WARNING,
            )
        server.lastSyncError != null ->
            SourceStatus(
                UiText.Resource(I18nRes.string.settings_source_status_sync_failed),
                SourceStatusTone.WARNING,
            )
        server.lastSyncedAtEpochMs != null ->
            SourceStatus(
                UiText.Plural(
                    I18nRes.plurals.settings_source_status_songs_synced,
                    server.trackCount,
                    server.trackCount,
                ),
                SourceStatusTone.OK,
            )
        else ->
            SourceStatus(
                UiText.Resource(I18nRes.string.settings_source_status_not_synced),
                SourceStatusTone.NEUTRAL,
            )
    }

internal fun ServerAccountUi.toSourceMark(): SourceMark =
    when (serverTypeLabel) {
        "JELLYFIN" -> SourceMark.JELLYFIN
        "PLEX" -> SourceMark.PLEX
        else -> SourceMark.OPENSUBSONIC
    }

private fun serverRow(server: ServerAccountUi): SourceRowUi =
    SourceRowUi(
        key = "server_${server.id.value}",
        serverId = server.id,
        sourceId = server.sourceId,
        name = UiText.Dynamic(server.displayName),
        mark = server.toSourceMark(),
        trust = SourceTrust.BUILT_IN,
        kindLabel = UiText.Dynamic(server.serverTypeLabel),
        status = sourceStatus(server),
    )

fun localFilesStatus(lastLocalScan: LastLocalScanUi?): SourceStatus =
    if (lastLocalScan == null) {
        SourceStatus(
            UiText.Resource(I18nRes.string.settings_source_status_local_not_scanned),
            SourceStatusTone.NEUTRAL,
        )
    } else {
        SourceStatus(
            UiText.Plural(
                I18nRes.plurals.settings_source_status_local_scanned,
                lastLocalScan.trackCount,
                lastLocalScan.trackCount,
                lastLocalScan.date,
            ),
            SourceStatusTone.OK,
        )
    }

private fun localFilesRow(lastLocalScan: LastLocalScanUi?): SourceRowUi =
    SourceRowUi(
        key = LOCAL_FILES_KEY,
        serverId = null,
        sourceId = null,
        name = UiText.Resource(I18nRes.string.settings_sources_local_files_name),
        mark = SourceMark.LOCAL_FILES,
        trust = SourceTrust.BUILT_IN,
        kindLabel = UiText.Resource(I18nRes.string.settings_sources_local_files_kind),
        status = localFilesStatus(lastLocalScan),
    )

enum class SourcesTileTone {
    CALM,
    ATTENTION,
    UPDATE,
}

@Immutable
data class SourcesTileSummary(val title: UiText, val status: UiText, val tone: SourcesTileTone)

fun sourcesTileSummary(
    servers: List<ServerAccountUi>,
    configCount: Int,
    pendingUpdateCount: Int,
): SourcesTileSummary {
    val activeServers = servers.filter(ServerAccountUi::isEnabled)
    val sourceCount = activeServers.size + 1
    val (blockedServers, reachableServers) =
        activeServers.partition(ServerAccountUi::isPlainHttpBlocked)
    val failedCount = reachableServers.count { server -> server.lastSyncError != null }
    val sourceCountText =
        UiText.Plural(I18nRes.plurals.settings_sources_count, sourceCount, sourceCount)
    val title =
        if (configCount > 0) {
            UiText.Resource(
                I18nRes.string.settings_sources_tile_title_with_configs,
                sourceCountText,
                UiText.Plural(I18nRes.plurals.settings_configs_count, configCount, configCount),
            )
        } else {
            sourceCountText
        }
    val (status, tone) =
        when {
            pendingUpdateCount > 0 ->
                UiText.Plural(
                    I18nRes.plurals.settings_sources_updates_to_review,
                    pendingUpdateCount,
                    pendingUpdateCount,
                ) to SourcesTileTone.UPDATE
            failedCount > 0 ->
                UiText.Resource(I18nRes.string.settings_sources_sync_failed_count, failedCount) to
                    SourcesTileTone.ATTENTION
            blockedServers.isNotEmpty() ->
                UiText.Resource(
                    I18nRes.string.settings_sources_blocked_count,
                    blockedServers.size,
                ) to SourcesTileTone.ATTENTION
            else ->
                UiText.Resource(I18nRes.string.settings_sources_all_online) to SourcesTileTone.CALM
        }
    return SourcesTileSummary(title = title, status = status, tone = tone)
}

enum class AddSourceStep {
    SERVICE,
    REVIEW,
    ADDRESS,
    SIGN_IN,
}

fun addSourceSteps(isConfigBased: Boolean, isEditing: Boolean): List<AddSourceStep> =
    when {
        isEditing -> listOf(AddSourceStep.ADDRESS, AddSourceStep.SIGN_IN)
        isConfigBased -> AddSourceStep.entries
        else -> AddSourceStep.entries - AddSourceStep.REVIEW
    }

fun stepCaption(step: AddSourceStep, steps: List<AddSourceStep>): UiText =
    UiText.Resource(
        I18nRes.string.settings_add_source_step_caption,
        steps.indexOf(step) + 1,
        steps.size,
    )
