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
import dev.lscythe.app.timbre.core.i18n.settings_sources_link_config_unsupported
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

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
)

@SingleIn(AppScope::class)
@Inject
class UpcomingSourceFeatures {
    private val mutableState = MutableStateFlow(UpcomingSourcesUiState())

    val state: StateFlow<UpcomingSourcesUiState> = mutableState.asStateFlow()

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
}
