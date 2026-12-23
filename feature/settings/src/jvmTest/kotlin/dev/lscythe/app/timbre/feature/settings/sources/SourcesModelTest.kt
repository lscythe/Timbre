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

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.ui.graphics.Color
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.settings_add_source_step_caption
import dev.lscythe.app.timbre.core.i18n.settings_configs_count
import dev.lscythe.app.timbre.core.i18n.settings_source_status_blocked
import dev.lscythe.app.timbre.core.i18n.settings_source_status_local_not_scanned
import dev.lscythe.app.timbre.core.i18n.settings_source_status_local_scanned
import dev.lscythe.app.timbre.core.i18n.settings_source_status_not_synced
import dev.lscythe.app.timbre.core.i18n.settings_source_status_paused
import dev.lscythe.app.timbre.core.i18n.settings_source_status_songs_synced
import dev.lscythe.app.timbre.core.i18n.settings_source_status_sync_failed
import dev.lscythe.app.timbre.core.i18n.settings_source_status_syncing
import dev.lscythe.app.timbre.core.i18n.settings_sources_all_online
import dev.lscythe.app.timbre.core.i18n.settings_sources_blocked_count
import dev.lscythe.app.timbre.core.i18n.settings_sources_count
import dev.lscythe.app.timbre.core.i18n.settings_sources_local_files_name
import dev.lscythe.app.timbre.core.i18n.settings_sources_sync_failed_count
import dev.lscythe.app.timbre.core.i18n.settings_sources_tile_title_with_configs
import dev.lscythe.app.timbre.core.i18n.settings_sources_updates_to_review
import dev.lscythe.app.timbre.core.model.PlainHttpPolicy
import dev.lscythe.app.timbre.core.model.ServerAccountId
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.feature.settings.hub.ServerAccountUi
import dev.lscythe.app.timbre.feature.settings.hub.ServerEditorUiState
import dev.lscythe.app.timbre.feature.settings.hub.SourceBadgeSpec
import dev.lscythe.app.timbre.feature.settings.hub.buildSourceBadges
import dev.lscythe.app.timbre.feature.settings.localfiles.LastLocalScanUi
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlinx.collections.immutable.persistentSetOf

class SourcesModelTest :
    FunSpec({
        test("lists servers in the chosen order, then the local library") {
            val rows =
                buildSourceRows(
                    servers = listOf(server("a", "Attic"), server("b", "Basement")),
                    order = listOf(SourceId("source-b")),
                )

            rows
                .map(SourceRowUi::name)
                .shouldContainExactly(
                    UiText.Dynamic("Basement"),
                    UiText.Dynamic("Attic"),
                    UiText.Resource(I18nRes.string.settings_sources_local_files_name),
                )
            rows.last().serverId shouldBe null
            rows
                .map(SourceRowUi::mark)
                .shouldContainExactly(
                    SourceMark.OPENSUBSONIC,
                    SourceMark.OPENSUBSONIC,
                    SourceMark.LOCAL_FILES,
                )
        }

        test("every kind of source has its own icon") {
            SourceMark.entries
                .map { mark -> mark.icon.name }
                .shouldContainExactly("OpenSubsonic", "Jellyfin", "Plex", "Track", "Cloud")
        }

        test("only a status that needs attention swaps its dot for a warning icon") {
            SourceStatusTone.entries
                .filter { tone -> tone.icon != null }
                .shouldContainExactly(SourceStatusTone.WARNING)
            SourceStatusTone.WARNING.icon?.name shouldBe "WarningDiamond"
        }

        test("the sources tile shows each server's icon, then local files") {
            val badges =
                buildSourceBadges(
                    servers = listOf(server("a"), server("b", isEnabled = false)),
                    accentColor = Color.Magenta,
                )

            badges
                .map(SourceBadgeSpec::mark)
                .shouldContainExactly(SourceMark.OPENSUBSONIC, SourceMark.LOCAL_FILES)
            badges.first().containerColor shouldBe Color.Magenta
        }

        test("the sources tile folds extra servers into a count") {
            val badges =
                buildSourceBadges(
                    servers = listOf(server("a"), server("b"), server("c")),
                    accentColor = Color.Magenta,
                )

            badges.first().containerColor shouldBe Color.Magenta
            badges
                .map(SourceBadgeSpec::mark)
                .shouldContainExactly(SourceMark.OPENSUBSONIC, SourceMark.OPENSUBSONIC, null)
            badges.last().overflowLabel shouldBe "+2"
        }

        test("describes each server's state on its status line") {
            sourceStatus(server("a", isSyncing = true)) shouldBe
                SourceStatus(
                    UiText.Resource(I18nRes.string.settings_source_status_syncing),
                    SourceStatusTone.SYNCING,
                )
            sourceStatus(server("a", isEnabled = false)) shouldBe
                SourceStatus(
                    UiText.Resource(I18nRes.string.settings_source_status_paused),
                    SourceStatusTone.PAUSED,
                )
            sourceStatus(server("a", lastSyncError = "HTTP 500")) shouldBe
                SourceStatus(
                    UiText.Resource(I18nRes.string.settings_source_status_sync_failed),
                    SourceStatusTone.WARNING,
                )
            sourceStatus(server("a", trackCount = 501, lastSyncedAtEpochMs = 1L)) shouldBe
                SourceStatus(
                    UiText.Plural(
                        I18nRes.plurals.settings_source_status_songs_synced,
                        501,
                        501,
                    ),
                    SourceStatusTone.OK,
                )
            sourceStatus(server("a")) shouldBe
                SourceStatus(
                    UiText.Resource(I18nRes.string.settings_source_status_not_synced),
                    SourceStatusTone.NEUTRAL,
                )
        }

        test("shows a synced server as blocked while plain http is off for it") {
            val blocked =
                SourceStatus(
                    UiText.Resource(I18nRes.string.settings_source_status_blocked),
                    SourceStatusTone.WARNING,
                )
            sourceStatus(server("a", lastSyncedAtEpochMs = 1L, isPlainHttpBlocked = true)) shouldBe
                blocked
            sourceStatus(server("a", lastSyncError = "boom", isPlainHttpBlocked = true)) shouldBe
                blocked
            sourceStatus(server("a", isEnabled = false, isPlainHttpBlocked = true)).tone shouldBe
                SourceStatusTone.PAUSED
        }

        test("does not call the settings tile online while a server is blocked") {
            val blocked = server("a", lastSyncedAtEpochMs = 1L, isPlainHttpBlocked = true)

            sourcesTileSummary(listOf(blocked), configCount = 0, pendingUpdateCount = 0) shouldBe
                SourcesTileSummary(
                    UiText.Plural(I18nRes.plurals.settings_sources_count, 2, 2),
                    UiText.Resource(I18nRes.string.settings_sources_blocked_count, 1),
                    SourcesTileTone.ATTENTION,
                )
        }

        test("local files status says not scanned until a scan has finished") {
            localFilesStatus(lastLocalScan = null) shouldBe
                SourceStatus(
                    UiText.Resource(I18nRes.string.settings_source_status_local_not_scanned),
                    SourceStatusTone.NEUTRAL,
                )
        }

        test("local files status shows the track count and the scan date") {
            val record = LastLocalScanUi(trackCount = 42, date = "2023-11-14")

            localFilesStatus(record) shouldBe
                SourceStatus(
                    UiText.Plural(
                        I18nRes.plurals.settings_source_status_local_scanned,
                        42,
                        42,
                        "2023-11-14",
                    ),
                    SourceStatusTone.OK,
                )
            buildSourceRows(emptyList(), emptyList(), record).last().status shouldBe
                localFilesStatus(record)
        }

        test("sums up sources on the settings tile and puts what needs you first") {
            sourcesTileSummary(
                servers = emptyList(),
                configCount = 0,
                pendingUpdateCount = 0,
            ) shouldBe
                SourcesTileSummary(
                    UiText.Plural(I18nRes.plurals.settings_sources_count, 1, 1),
                    UiText.Resource(I18nRes.string.settings_sources_all_online),
                    SourcesTileTone.CALM,
                )
            sourcesTileSummary(
                servers = listOf(server("a"), server("b", lastSyncError = "boom")),
                configCount = 2,
                pendingUpdateCount = 0,
            ) shouldBe
                SourcesTileSummary(
                    UiText.Resource(
                        I18nRes.string.settings_sources_tile_title_with_configs,
                        UiText.Plural(I18nRes.plurals.settings_sources_count, 3, 3),
                        UiText.Plural(I18nRes.plurals.settings_configs_count, 2, 2),
                    ),
                    UiText.Resource(I18nRes.string.settings_sources_sync_failed_count, 1),
                    SourcesTileTone.ATTENTION,
                )
            sourcesTileSummary(
                servers =
                    listOf(server("a", lastSyncError = "boom"), server("b", isEnabled = false)),
                configCount = 1,
                pendingUpdateCount = 1,
            ) shouldBe
                SourcesTileSummary(
                    UiText.Resource(
                        I18nRes.string.settings_sources_tile_title_with_configs,
                        UiText.Plural(I18nRes.plurals.settings_sources_count, 2, 2),
                        UiText.Plural(I18nRes.plurals.settings_configs_count, 1, 1),
                    ),
                    UiText.Plural(I18nRes.plurals.settings_sources_updates_to_review, 1, 1),
                    SourcesTileTone.UPDATE,
                )
        }

        test("counts only the add steps that apply") {
            val builtIn = addSourceSteps(isConfigBased = false, isEditing = false)
            builtIn.shouldContainExactly(
                AddSourceStep.SERVICE,
                AddSourceStep.ADDRESS,
                AddSourceStep.SIGN_IN,
            )
            stepCaption(AddSourceStep.ADDRESS, builtIn) shouldBe
                UiText.Resource(I18nRes.string.settings_add_source_step_caption, 2, 3)

            val fromConfig = addSourceSteps(isConfigBased = true, isEditing = false)
            fromConfig.size shouldBe 4
            stepCaption(AddSourceStep.SIGN_IN, fromConfig) shouldBe
                UiText.Resource(I18nRes.string.settings_add_source_step_caption, 4, 4)

            val editing = addSourceSteps(isConfigBased = false, isEditing = true)
            editing.shouldContainExactly(AddSourceStep.ADDRESS, AddSourceStep.SIGN_IN)
        }

        test("blocks a server when the policy or its switch keeps plain http off") {
            val id = ServerAccountId("a")
            fun isBlocked(baseUrl: String, policy: PlainHttpPolicy, isSwitchedOff: Boolean) =
                SourcePreferencesUi(
                        plainHttpPolicy = policy,
                        plainHttpBlockedServerIds =
                            if (isSwitchedOff) persistentSetOf(id) else persistentSetOf(),
                    )
                    .isPlainHttpBlocked(id, baseUrl)

            isBlocked("http://a.example.com", PlainHttpPolicy.HOME_NETWORK, false) shouldBe true
            isBlocked("http://a.example.com", PlainHttpPolicy.ANY_SERVER, true) shouldBe true
            isBlocked("http://a.example.com", PlainHttpPolicy.ANY_SERVER, false) shouldBe false
            isBlocked("https://a.example.com", PlainHttpPolicy.NEVER, true) shouldBe false
        }

        test("carries the plain http consent only for a plain http address") {
            val form = AddSourceForm(ServerEditorUiState())
            form.baseUrl.setTextAndPlaceCursorAtEnd("HTTP://192.168.1.40")
            form.toInput().isPlainHttpConfirmed shouldBe false

            form.isPlainHttpAllowed = true
            form.toInput().isPlainHttpConfirmed shouldBe true

            form.baseUrl.setTextAndPlaceCursorAtEnd("https://music.example.com")
            form.toInput().isPlainHttpConfirmed shouldBe false
        }

        test("suggests a name from the server address") {
            suggestedSourceName("https://music.example.com:4533/sub/") shouldBe "music.example.com"
            suggestedSourceName("not a url") shouldBe ""
        }

        test("applies the Navidrome demo preset as a ready-to-save OpenSubsonic form") {
            val form = AddSourceForm(ServerEditorUiState())

            form.applyOpenSubsonicDemo()

            form.displayName.text.toString() shouldBe "Navidrome Demo"
            form.baseUrl.text.toString() shouldBe "https://demo.navidrome.org"
            form.username.text.toString() shouldBe "demo"
            form.password.text.toString() shouldBe "demo"
            form.isLegacyAuth shouldBe false
            form.canLeaveAddress(PlainHttpPolicy.NEVER) shouldBe true
            form.canFinish(SignInKind.PASSWORD, isEditing = false) shouldBe true
        }
    })

private fun server(
    id: String,
    name: String = "Server $id",
    isEnabled: Boolean = true,
    isSyncing: Boolean = false,
    trackCount: Int = 0,
    lastSyncedAtEpochMs: Long? = null,
    lastSyncError: String? = null,
    isPlainHttpBlocked: Boolean = false,
): ServerAccountUi =
    ServerAccountUi(
        id = ServerAccountId(id),
        sourceId = SourceId("source-$id"),
        displayName = name,
        baseUrl = "https://$id.example.com",
        username = "alice",
        serverTypeLabel = "OPENSUBSONIC",
        isEnabled = isEnabled,
        isLegacyAuthEnabled = false,
        trackCount = trackCount,
        lastSyncedAtEpochMs = lastSyncedAtEpochMs,
        lastSyncError = lastSyncError,
        isSyncing = isSyncing,
        isPlainHttpBlocked = isPlainHttpBlocked,
    )
