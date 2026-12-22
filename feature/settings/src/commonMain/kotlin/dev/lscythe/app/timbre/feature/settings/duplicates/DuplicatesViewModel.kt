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

package dev.lscythe.app.timbre.feature.settings.duplicates

import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.lscythe.app.timbre.core.common.AppDispatchers
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.ui.state.EffectChannel
import dev.lscythe.app.timbre.core.ui.state.launchUiStateTransform
import dev.lscythe.app.timbre.core.ui.trackoptions.TrackMergeMessages
import dev.lscythe.app.timbre.domain.library.LibraryRepository
import dev.lscythe.app.timbre.domain.library.TrackMergeRepository
import dev.lscythe.app.timbre.domain.library.TrackMergeResult
import dev.lscythe.app.timbre.feature.settings.hub.SettingsEffect
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

@ContributesIntoMap(AppScope::class)
@ViewModelKey
class DuplicatesViewModel
internal constructor(
    private val trackMergeRepository: TrackMergeRepository,
    libraryRepository: LibraryRepository,
    private val dispatchers: AppDispatchers,
    scope: CoroutineScope? = null,
) : ViewModel() {
    private val activeScope: CoroutineScope = scope ?: viewModelScope
    private val effectChannel = EffectChannel<SettingsEffect>()

    val effects: Flow<SettingsEffect> = effectChannel.effects

    val uiState: State<DuplicatesUiState> =
        launchUiStateTransform(
            initialValue = DuplicatesUiState(),
            scope = activeScope,
            dispatcher = dispatchers.default,
        ) {
            val duplicates by
                remember(trackMergeRepository) { trackMergeRepository.observePossibleDuplicates() }
                    .collectAsState(initial = emptyList())
            val sources by
                remember(libraryRepository) { libraryRepository.observeScopableSources() }
                    .collectAsState(initial = emptyList())

            remember(duplicates, sources) {
                val sourceNames = sources.associate { source ->
                    source.sourceId to source.displayName
                }
                DuplicatesUiState(
                    pairs = duplicates.map { pair -> pair.toUi(sourceNames) }.toImmutableList(),
                )
            }
        }

    @Inject
    constructor(
        trackMergeRepository: TrackMergeRepository,
        libraryRepository: LibraryRepository,
        dispatchers: AppDispatchers,
    ) : this(
        trackMergeRepository = trackMergeRepository,
        libraryRepository = libraryRepository,
        dispatchers = dispatchers,
        scope = null,
    )

    fun onMerge(pair: DuplicatePairUi) {
        activeScope.launch(dispatchers.default) {
            trackMergeRepository
                .mergeTracks(pair.first.id, pair.second.id)
                .fold(
                    ifLeft = { error -> showMessage(UiText.Dynamic(error.message)) },
                    ifRight = { result ->
                        if (result is TrackMergeResult.SharesSource) {
                            showMessage(TrackMergeMessages.SharesSource)
                        }
                    },
                )
        }
    }

    fun onNotTheSame(pair: DuplicatePairUi) {
        activeScope.launch(dispatchers.default) {
            trackMergeRepository.dismissPossibleDuplicate(pair.first.id, pair.second.id).onLeft {
                error ->
                showMessage(UiText.Dynamic(error.message))
            }
        }
    }

    private fun showMessage(message: UiText) {
        effectChannel.send(SettingsEffect.ShowMessage(message))
    }
}
