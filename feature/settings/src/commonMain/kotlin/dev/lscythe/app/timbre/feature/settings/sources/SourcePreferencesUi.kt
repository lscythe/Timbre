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
import dev.lscythe.app.timbre.core.i18n.settings_plain_http_any_desc
import dev.lscythe.app.timbre.core.i18n.settings_plain_http_any_label
import dev.lscythe.app.timbre.core.i18n.settings_plain_http_home_desc
import dev.lscythe.app.timbre.core.i18n.settings_plain_http_home_label
import dev.lscythe.app.timbre.core.i18n.settings_plain_http_never_desc
import dev.lscythe.app.timbre.core.i18n.settings_plain_http_never_label
import dev.lscythe.app.timbre.core.i18n.settings_song_preference_best_quality_desc
import dev.lscythe.app.timbre.core.i18n.settings_song_preference_best_quality_label
import dev.lscythe.app.timbre.core.i18n.settings_song_preference_list_order_desc
import dev.lscythe.app.timbre.core.i18n.settings_song_preference_list_order_label
import dev.lscythe.app.timbre.core.i18n.settings_song_preference_on_phone_desc
import dev.lscythe.app.timbre.core.i18n.settings_song_preference_on_phone_label
import dev.lscythe.app.timbre.core.model.PlainHttpAvailability
import dev.lscythe.app.timbre.core.model.PlainHttpPolicy
import dev.lscythe.app.timbre.core.model.ServerAccountId
import dev.lscythe.app.timbre.core.model.SongPreference
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.model.hostOfUrl
import dev.lscythe.app.timbre.core.model.plainHttpAvailability
import dev.lscythe.app.timbre.core.preferences.TimbreSettings
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableSet
import org.jetbrains.compose.resources.StringResource

@Immutable
data class SourcePreferencesUi(
    val sourceOrder: ImmutableList<SourceId> = persistentListOf(),
    val songPreference: SongPreference = SongPreference.ON_PHONE,
    val plainHttpPolicy: PlainHttpPolicy = PlainHttpPolicy.HOME_NETWORK,
    val plainHttpBlockedServerIds: ImmutableSet<ServerAccountId> = persistentSetOf(),
) {
    fun isPlainHttpAllowed(serverId: ServerAccountId): Boolean =
        serverId !in plainHttpBlockedServerIds

    fun isPlainHttpBlocked(serverId: ServerAccountId, baseUrl: String): Boolean =
        when (plainHttpAvailability(baseUrl, plainHttpPolicy)) {
            PlainHttpAvailability.NOT_NEEDED -> false
            PlainHttpAvailability.CAN_ALLOW -> !isPlainHttpAllowed(serverId)
            PlainHttpAvailability.BLOCKED_BY_POLICY -> true
        }
}

internal fun TimbreSettings.toSourcePreferencesUi(): SourcePreferencesUi =
    SourcePreferencesUi(
        sourceOrder = audioQuality.providerOrder.toImmutableList(),
        songPreference = audioQuality.songPreference,
        plainHttpPolicy = plainHttpPolicy,
        plainHttpBlockedServerIds = plainHttpBlockedServerIds.toImmutableSet(),
    )

internal fun TimbreSettings.withSourceMoved(
    sourceId: SourceId,
    offset: Int,
    serverSourceIds: List<SourceId>,
): TimbreSettings {
    val order = serverSourceIds.inSourceOrder(audioQuality.providerOrder) { id -> id }
    val from = order.indexOf(sourceId)
    val to = from + offset
    if (from < 0 || to !in order.indices) return this
    val reordered = order.toMutableList().apply { add(to, removeAt(from)) }
    return copy(audioQuality = audioQuality.copy(providerOrder = reordered))
}

fun <T> List<T>.inSourceOrder(order: List<SourceId>, sourceId: (T) -> SourceId): List<T> =
    sortedBy { item ->
        order.indexOf(sourceId(item)).takeIf { rank -> rank >= 0 } ?: order.size
    }

fun suggestedSourceName(baseUrl: String): String =
    if (baseUrl.contains("://")) hostOfUrl(baseUrl) else ""

val SongPreference.labelRes: StringResource
    get() =
        when (this) {
            SongPreference.LIST_ORDER -> I18nRes.string.settings_song_preference_list_order_label
            SongPreference.BEST_QUALITY ->
                I18nRes.string.settings_song_preference_best_quality_label
            SongPreference.ON_PHONE -> I18nRes.string.settings_song_preference_on_phone_label
        }

val SongPreference.descriptionRes: StringResource
    get() =
        when (this) {
            SongPreference.LIST_ORDER -> I18nRes.string.settings_song_preference_list_order_desc
            SongPreference.BEST_QUALITY -> I18nRes.string.settings_song_preference_best_quality_desc
            SongPreference.ON_PHONE -> I18nRes.string.settings_song_preference_on_phone_desc
        }

val PlainHttpPolicy.labelRes: StringResource
    get() =
        when (this) {
            PlainHttpPolicy.NEVER -> I18nRes.string.settings_plain_http_never_label
            PlainHttpPolicy.HOME_NETWORK -> I18nRes.string.settings_plain_http_home_label
            PlainHttpPolicy.ANY_SERVER -> I18nRes.string.settings_plain_http_any_label
        }

val PlainHttpPolicy.descriptionRes: StringResource
    get() =
        when (this) {
            PlainHttpPolicy.NEVER -> I18nRes.string.settings_plain_http_never_desc
            PlainHttpPolicy.HOME_NETWORK -> I18nRes.string.settings_plain_http_home_desc
            PlainHttpPolicy.ANY_SERVER -> I18nRes.string.settings_plain_http_any_desc
        }
