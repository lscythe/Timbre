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
import dev.lscythe.app.timbre.core.i18n.settings_song_preference_best_quality_desc
import dev.lscythe.app.timbre.core.i18n.settings_song_preference_best_quality_label
import dev.lscythe.app.timbre.core.i18n.settings_song_preference_list_order_desc
import dev.lscythe.app.timbre.core.i18n.settings_song_preference_list_order_label
import dev.lscythe.app.timbre.core.i18n.settings_song_preference_on_phone_desc
import dev.lscythe.app.timbre.core.i18n.settings_song_preference_on_phone_label
import dev.lscythe.app.timbre.core.i18n.settings_sources_link_config_unsupported
import dev.lscythe.app.timbre.core.model.ServerAccountId
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toPersistentSet
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.jetbrains.compose.resources.StringResource

enum class SongPreference(val labelRes: StringResource, val descriptionRes: StringResource) {
    LIST_ORDER(
        I18nRes.string.settings_song_preference_list_order_label,
        I18nRes.string.settings_song_preference_list_order_desc,
    ),
    BEST_QUALITY(
        I18nRes.string.settings_song_preference_best_quality_label,
        I18nRes.string.settings_song_preference_best_quality_desc,
    ),
    ON_PHONE(
        I18nRes.string.settings_song_preference_on_phone_label,
        I18nRes.string.settings_song_preference_on_phone_desc,
    ),
}

@Immutable
data class ServiceConfigUi(
    val id: String,
    val name: String,
    val trust: SourceTrust,
    val summary: String,
    val updateRule: String,
    val signInKind: SignInKind = SignInKind.PASSWORD,
    val reaches: ImmutableList<String> = persistentListOf(),
)

@Immutable
data class ConfigUpdateUi(
    val configId: String,
    val headline: String,
    val detail: String,
    val changes: ImmutableList<String> = persistentListOf(),
)

@Immutable
sealed interface AddSourceTarget {
    @Immutable data class Service(val service: SourceService) : AddSourceTarget

    @Immutable data class Config(val config: ServiceConfigUi) : AddSourceTarget
}

@Immutable
data class UpcomingSourcesUiState(
    val serviceConfigs: ImmutableList<ServiceConfigUi> = persistentListOf(),
    val officialConfigs: ImmutableList<ServiceConfigUi> = persistentListOf(),
    val linkedConfig: ServiceConfigUi? = null,
    val linkCheckError: UiText? = null,
    val pendingConfigUpdate: ConfigUpdateUi? = null,
    val songPreference: SongPreference = SongPreference.LIST_ORDER,
    val plainHttpPolicy: PlainHttpPolicy = PlainHttpPolicy.HOME_NETWORK,
    val sourceOrder: ImmutableList<ServerAccountId> = persistentListOf(),
    val plainHttpBlockedServerIds: ImmutableSet<ServerAccountId> = persistentSetOf(),
) {
    fun isPlainHttpAllowed(serverId: ServerAccountId): Boolean =
        serverId !in plainHttpBlockedServerIds
}

@SingleIn(AppScope::class)
@Inject
class UpcomingSourceFeatures {
    private val mutableState = MutableStateFlow(UpcomingSourcesUiState())

    val state: StateFlow<UpcomingSourcesUiState> = mutableState.asStateFlow()

    fun moveSource(
        serverId: ServerAccountId,
        offset: Int,
        currentOrder: List<ServerAccountId>,
    ) {
        val from = currentOrder.indexOf(serverId)
        val to = from + offset
        if (from < 0 || to !in currentOrder.indices) return
        val reordered = currentOrder.toMutableList().apply { add(to, removeAt(from)) }
        mutableState.update { current -> current.copy(sourceOrder = reordered.toImmutableList()) }
    }

    fun checkConfigLink(url: String) {
        if (url.isBlank()) return
        mutableState.update { current ->
            current.copy(
                linkedConfig = null,
                linkCheckError =
                    UiText.Resource(I18nRes.string.settings_sources_link_config_unsupported),
            )
        }
    }

    fun selectSongPreference(preference: SongPreference) {
        mutableState.update { current -> current.copy(songPreference = preference) }
    }

    fun selectPlainHttpPolicy(policy: PlainHttpPolicy) {
        mutableState.update { current -> current.copy(plainHttpPolicy = policy) }
    }

    fun setPlainHttpAllowed(serverId: ServerAccountId, isAllowed: Boolean) {
        mutableState.update { current ->
            val blocked = current.plainHttpBlockedServerIds.toPersistentSet()
            current.copy(
                plainHttpBlockedServerIds =
                    if (isAllowed) blocked.removing(serverId) else blocked.adding(serverId),
            )
        }
    }
}
