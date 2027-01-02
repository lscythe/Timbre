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

package dev.lscythe.app.timbre.feature.settings.lyrics

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import arrow.core.Either
import dev.lscythe.app.timbre.core.common.AppDispatchers
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.model.LyricsSettings
import dev.lscythe.app.timbre.core.model.LyricsSource
import dev.lscythe.app.timbre.core.ui.state.EffectChannel
import dev.lscythe.app.timbre.core.ui.state.launchUiStateTransform
import dev.lscythe.app.timbre.domain.lyrics.LyricsSettingsRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

@Immutable
data class LyricsSourcePrefUi(
    val source: LyricsSource,
    val isEnabled: Boolean,
    val isDefault: Boolean,
    val isLookupOff: Boolean,
)

@Immutable
data class LyricsSettingsUiState(
    val isOnlineLookupEnabled: Boolean = false,
    val rows: ImmutableList<LyricsSourcePrefUi> = persistentListOf(),
    val savedSongCount: Int = 0,
)

@ContributesIntoMap(AppScope::class)
@ViewModelKey
class LyricsSettingsViewModel
internal constructor(
    private val repository: LyricsSettingsRepository,
    private val dispatchers: AppDispatchers,
    scope: CoroutineScope? = null,
) : ViewModel() {
    private val activeScope: CoroutineScope = scope ?: viewModelScope
    private val messageChannel = EffectChannel<UiText>()

    val messages: Flow<UiText> = messageChannel.effects

    val uiState: State<LyricsSettingsUiState> =
        launchUiStateTransform(
            initialValue = LyricsSettingsUiState(),
            scope = activeScope,
            dispatchers = dispatchers,
        ) {
            val settings by
                remember(repository) { repository.observeSettings() }
                    .collectAsState(initial = LyricsSettings())
            val savedSongCount by
                remember(repository) { repository.observeSavedSongCount() }
                    .collectAsState(initial = 0)
            val rows = remember(settings) { rowsFor(settings) }
            LyricsSettingsUiState(
                isOnlineLookupEnabled = settings.isOnlineLookupEnabled == true,
                rows = rows,
                savedSongCount = savedSongCount,
            )
        }

    @Inject
    constructor(
        repository: LyricsSettingsRepository,
        dispatchers: AppDispatchers,
    ) : this(repository = repository, dispatchers = dispatchers, scope = null)

    fun onSetOnlineLookup(isEnabled: Boolean) {
        save { repository.setOnlineLookupEnabled(isEnabled) }
    }

    fun onSetSourceEnabled(source: LyricsSource, isEnabled: Boolean) {
        save { repository.setSourceEnabled(source, isEnabled) }
    }

    fun onMoveSource(source: LyricsSource, toIndex: Int) {
        val moved = uiState.value.rows.map(LyricsSourcePrefUi::source).toMutableList()
        if (!moved.remove(source)) return
        moved.add(toIndex.coerceIn(0, moved.size), source)
        save { repository.setSourceOrder(moved + (LyricsSource.entries - moved.toSet())) }
    }

    fun onClearSaved() {
        save { repository.clearSavedLyrics() }
    }

    private fun rowsFor(settings: LyricsSettings): ImmutableList<LyricsSourcePrefUi> {
        val ordered = settings.orderedSources(repository.availableSources)
        val default = ordered.firstOrNull(settings::isUsable)
        return ordered
            .map { source ->
                LyricsSourcePrefUi(
                    source = source,
                    isEnabled = source !in settings.disabledSources,
                    isDefault = source == default,
                    isLookupOff = source.isOnline && settings.isOnlineLookupEnabled != true,
                )
            }
            .toImmutableList()
    }

    private fun save(write: suspend () -> Either<AppError, Unit>) {
        activeScope.launch(dispatchers.default) {
            write().onLeft { error -> messageChannel.send(UiText.Dynamic(error.message)) }
        }
    }
}
