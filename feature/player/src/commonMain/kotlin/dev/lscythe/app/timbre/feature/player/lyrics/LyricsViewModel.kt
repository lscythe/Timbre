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

package dev.lscythe.app.timbre.feature.player.lyrics

import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import arrow.core.Either
import dev.lscythe.app.timbre.core.common.AppDispatchers
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.model.LyricsLine
import dev.lscythe.app.timbre.core.model.LyricsSource
import dev.lscythe.app.timbre.core.model.PlaybackStatus
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.ui.state.EffectChannel
import dev.lscythe.app.timbre.core.ui.state.launchUiStateTransform
import dev.lscythe.app.timbre.domain.lyrics.LyricsRepository
import dev.lscythe.app.timbre.domain.lyrics.LyricsSettingsRepository
import dev.lscythe.app.timbre.domain.playback.PlaybackController
import dev.lscythe.app.timbre.feature.player.radio.isRadioTrackId
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch

@ContributesIntoMap(AppScope::class)
@ViewModelKey
class LyricsViewModel
internal constructor(
    private val lyricsRepository: LyricsRepository,
    private val settingsRepository: LyricsSettingsRepository,
    private val playbackController: PlaybackController,
    private val dispatchers: AppDispatchers,
    scope: CoroutineScope? = null,
) : ViewModel() {
    private val activeScope: CoroutineScope = scope ?: viewModelScope
    private val visibility = MutableStateFlow(false)
    private val messageChannel = EffectChannel<UiText>()

    val messages: Flow<UiText> = messageChannel.effects

    val uiState: State<LyricsUiState> =
        launchUiStateTransform(
            initialValue = LyricsUiState(),
            scope = activeScope,
            dispatchers = dispatchers,
        ) {
            val isVisible by visibility.collectAsState()
            val playback by playbackController.state.collectAsState()
            val settings by
                remember(settingsRepository) { settingsRepository.observeSettings() }
                    .collectAsState(initial = null)
            val track =
                playback.currentTrack?.takeUnless { track -> isRadioTrackId(track.id.value) }
            val lyrics =
                key(isVisible, track?.id) {
                    remember {
                            if (isVisible && track != null) {
                                lyricsRepository.observeLyrics(track)
                            } else {
                                emptyFlow()
                            }
                        }
                        .collectAsState(initial = null)
                        .value
                }
            val content =
                remember(lyrics, settings) {
                    lyricsContent(lyrics, settings, settingsRepository.availableSources)
                }
            val sourceRows =
                remember(lyrics, settings) {
                    lyricsSourceRows(lyrics, settings, settingsRepository.availableSources)
                }
            LyricsUiState(
                title = track?.title.orEmpty(),
                artist = track?.artistDisplayName.orEmpty(),
                artworkUri = track?.artworkUri,
                content = content,
                sourceRows = sourceRows,
                offsetMs = lyrics?.offsetMs ?: 0L,
            )
        }

    val playback: State<LyricsPlaybackUi> =
        launchUiStateTransform(
            initialValue = LyricsPlaybackUi(),
            scope = activeScope,
            dispatchers = dispatchers,
        ) {
            val state by playbackController.state.collectAsState()
            LyricsPlaybackUi(
                positionMs = state.positionMs,
                isPlaying = state.status == PlaybackStatus.PLAYING,
            )
        }

    @Inject
    constructor(
        lyricsRepository: LyricsRepository,
        settingsRepository: LyricsSettingsRepository,
        playbackController: PlaybackController,
        dispatchers: AppDispatchers,
    ) : this(
        lyricsRepository = lyricsRepository,
        settingsRepository = settingsRepository,
        playbackController = playbackController,
        dispatchers = dispatchers,
        scope = null,
    )

    fun onVisible(isVisible: Boolean) {
        visibility.value = isVisible
    }

    fun onOpenSources() {
        withTrack { track -> lyricsRepository.lookUpEverySource(track) }
    }

    fun onRetry() {
        withTrack { track -> lyricsRepository.retry(track) }
    }

    fun onChooseSource(source: LyricsSource) {
        withTrack { track ->
            messageChannel.report(lyricsRepository.chooseSource(track.id, source))
        }
    }

    fun onStepOffset(direction: Int) {
        val offsetMs = stepOffset(uiState.value.offsetMs, direction)
        withTrack { track ->
            messageChannel.report(lyricsRepository.setOffset(track.id, offsetMs))
        }
    }

    fun onSetOnlineLookup(isEnabled: Boolean) {
        activeScope.launch(dispatchers.default) {
            messageChannel.report(settingsRepository.setOnlineLookupEnabled(isEnabled))
        }
    }

    fun onSeekToLine(line: LyricsLine) {
        playbackController.seekTo(seekPositionMs(line, uiState.value.offsetMs))
    }

    private fun withTrack(action: suspend (Track) -> Unit) {
        val track = playbackController.state.value.currentTrack ?: return
        if (isRadioTrackId(track.id.value)) return
        activeScope.launch(dispatchers.default) { action(track) }
    }
}

private fun EffectChannel<UiText>.report(result: Either<AppError, Unit>) {
    result.onLeft { error -> send(UiText.Dynamic(error.message)) }
}
