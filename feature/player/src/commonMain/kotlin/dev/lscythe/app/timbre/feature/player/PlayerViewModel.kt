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

package dev.lscythe.app.timbre.feature.player

import androidx.appstate.statestore.StateStore
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.lscythe.app.timbre.core.common.AppDispatchers
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.model.PlaybackOrigin
import dev.lscythe.app.timbre.core.model.PlaybackQueue
import dev.lscythe.app.timbre.core.model.Playlist
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.preferences.TimbreSettings
import dev.lscythe.app.timbre.core.preferences.TimbreSettingsRepository
import dev.lscythe.app.timbre.core.ui.model.toUi
import dev.lscythe.app.timbre.core.ui.state.LibraryOriginJump
import dev.lscythe.app.timbre.core.ui.state.LibraryOriginJumpKey
import dev.lscythe.app.timbre.core.ui.state.launchUiStateTransform
import dev.lscythe.app.timbre.core.ui.state.rememberBuiltOn
import dev.lscythe.app.timbre.domain.library.LibraryRepository
import dev.lscythe.app.timbre.domain.library.PlaylistRepository
import dev.lscythe.app.timbre.domain.playback.AutoplayContinuation
import dev.lscythe.app.timbre.domain.playback.PlaybackController
import dev.lscythe.app.timbre.domain.playback.addToQueue
import dev.lscythe.app.timbre.domain.radio.RadioRepository
import dev.lscythe.app.timbre.feature.player.audiodetails.AudioDetailsFormatter
import dev.lscythe.app.timbre.feature.player.audiodetails.BitPerfectModeKey
import dev.lscythe.app.timbre.feature.player.nowplaying.NowPlayingArtworkModeKey
import dev.lscythe.app.timbre.feature.player.queue.AutoplayMood
import dev.lscythe.app.timbre.feature.player.queue.QueueSheetAction
import dev.lscythe.app.timbre.feature.player.queue.formatNextFromHeader
import dev.lscythe.app.timbre.feature.player.queue.rankAutoplayTracks
import dev.lscythe.app.timbre.feature.player.queue.toAutoplayTrackUiList
import dev.lscythe.app.timbre.feature.player.radio.buildRadioPlayerUiState
import dev.lscythe.app.timbre.feature.player.radio.extractRadioStationId
import dev.lscythe.app.timbre.feature.player.radio.isRadioTrackId
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch

private const val UNKNOWN_DURATION_MS = 0L
private const val MILLIS_PER_MINUTE = 60_000L
private val SleepTimerStops = listOf(15, 30, 45, 60)

/** Groups repository dependencies so [PlayerViewModel]'s injected constructor stays concise. */
@Inject
class PlayerRepositories(
    val library: LibraryRepository,
    val playlists: PlaylistRepository,
    val radio: RadioRepository,
)

/** Bundles live-radio-only controls to keep [PlayerViewModel]'s method surface compact. */
class PlayerRadioControls
internal constructor(
    private val scope: CoroutineScope,
    private val playbackController: PlaybackController,
    private val sleepTimerMinutesState: MutableStateFlow<Int?>,
) {
    private var sleepTimerJob: Job? = null

    fun cycleSleepTimer() {
        val current = sleepTimerMinutesState.value
        val next =
            if (current == null) {
                SleepTimerStops.first()
            } else {
                val idx = SleepTimerStops.indexOf(current)
                if (idx in 0 until SleepTimerStops.lastIndex) {
                    SleepTimerStops[idx + 1]
                } else {
                    null
                }
            }
        sleepTimerJob?.cancel()
        sleepTimerMinutesState.value = next
        if (next != null) {
            sleepTimerJob = scope.launch {
                delay(next * MILLIS_PER_MINUTE)
                playbackController.pause()
                sleepTimerMinutesState.value = null
            }
        }
    }
}

/**
 * Unidirectional data flow ViewModel for playback surfaces, deriving [uiState] via
 * [launchUiStateTransform] from [PlaybackController], [LibraryRepository], and
 * [TimbreSettingsRepository].
 */
@ContributesIntoMap(AppScope::class)
@ViewModelKey
class PlayerViewModel
internal constructor(
    private val stateStore: StateStore,
    private val playbackController: PlaybackController,
    private val libraryRepository: LibraryRepository,
    private val playlistRepository: PlaylistRepository,
    private val settingsRepository: TimbreSettingsRepository,
    private val dispatchers: AppDispatchers,
    private val radioRepository: RadioRepository? = null,
    scope: CoroutineScope? = null,
) : ViewModel() {
    private val activeScope: CoroutineScope = scope ?: viewModelScope
    private val autoplayMoodState = MutableStateFlow(AutoplayMood.ALL)
    private val libraryTracksById = MutableStateFlow<Map<TrackId, Track>>(emptyMap())
    private val latestAutoplayDomainTracks = MutableStateFlow<List<Track>>(emptyList())
    private val sleepTimerMinutesState = MutableStateFlow<Int?>(null)

    val errors: Flow<AppError.Playback> = playbackController.errors
    val radioControls: PlayerRadioControls =
        PlayerRadioControls(
            scope = activeScope,
            playbackController = playbackController,
            sleepTimerMinutesState = sleepTimerMinutesState,
        )

    init {
        playbackController.autoplayProvider = {
            val playbackState = playbackController.state.value
            buildNextAutoplayContinuation(
                currentTrackId = playbackState.currentTrack?.id,
                queueTrackIds = playbackState.queue.items.mapTo(mutableSetOf()) { it.trackId },
                autoplayQueueState = latestAutoplayDomainTracks,
                mood = autoplayMoodState.value,
            )
        }
    }

    val uiState: State<PlayerUiState> =
        launchUiStateTransform(
            initialValue = PlayerUiState(),
            scope = activeScope,
            dispatchers = dispatchers,
            beforeRun = {
                stateStore[NowPlayingArtworkModeKey]
                stateStore[BitPerfectModeKey]
            },
        ) {
            val livePlaybackState by playbackController.state.collectAsState()
            val storedArtworkModeName by stateStore[NowPlayingArtworkModeKey]
            val isBitPerfectEnabled by stateStore[BitPerfectModeKey]
            val artworkMode =
                NowPlayingArtworkMode.entries.firstOrNull { mode ->
                    mode.name == storedArtworkModeName && mode != NowPlayingArtworkMode.VISUAL
                } ?: NowPlayingArtworkMode.DOTS
            val settings by
                remember(settingsRepository) { settingsRepository.settings }
                    .collectAsState(initial = TimbreSettings())
            val tracks by
                remember(libraryRepository) { libraryRepository.observeTracks() }
                    .collectAsState(initial = emptyList())
            val playlists by
                remember(libraryRepository) { libraryRepository.observePlaylists() }
                    .collectAsState(initial = emptyList())
            val radioFavoriteIds by
                remember(radioRepository) {
                        radioRepository?.observeFavoriteStationIds() ?: emptyFlow()
                    }
                    .collectAsState(initial = emptySet())
            val cachedRadioStations by
                remember(radioRepository) {
                        radioRepository?.observeCachedStations() ?: emptyFlow()
                    }
                    .collectAsState(initial = emptyMap())
            val sleepTimerMinutes by sleepTimerMinutesState.collectAsState()
            val playlistUiItems =
                remember(playlists) { playlists.map(Playlist::toUi).toImmutableList() }
            val selectedAutoplayMood by autoplayMoodState.collectAsState()
            val tracksById =
                rememberBuiltOn(dispatchers.default, input = tracks) { allTracks ->
                        allTracks.associateBy(Track::id).also { mapped ->
                            libraryTracksById.value = mapped
                        }
                    }
                    .orEmpty()
            val builtQueue =
                rememberBuiltOn(
                    dispatchers.default,
                    input =
                        Triple(
                            livePlaybackState.queue,
                            livePlaybackState.currentTrack,
                            tracksById,
                        ),
                ) { [queue, current, byId] ->
                    Triple(
                        queue,
                        current,
                        buildQueueTrackUiItems(
                            queue = queue,
                            currentTrack = current,
                            tracksById = byId,
                        ),
                    )
                } ?: return@launchUiStateTransform PlayerUiState()
            val [shownQueue, shownTrack, queueItems] = builtQueue
            val playbackState =
                livePlaybackState.copy(queue = shownQueue, currentTrack = shownTrack)
            val playedQueueItems =
                remember(queueItems, playbackState.queue.currentIndex) {
                    queueItems
                        .take(playbackState.queue.currentIndex.coerceAtLeast(0))
                        .toImmutableList()
                }
            val upcomingQueueItems =
                remember(queueItems, playbackState.queue.currentIndex) {
                    val start = (playbackState.queue.currentIndex + 1).coerceAtLeast(0)
                    if (start in queueItems.indices) {
                        queueItems.subList(start, queueItems.size).toImmutableList()
                    } else {
                        persistentListOf()
                    }
                }
            val currentTrack = playbackState.currentTrack
            val isAutoplayEnabled = settings.isAutoplayEnabled
            val autoplayTracks =
                rememberBuiltOn(
                    dispatchers.default,
                    input =
                        Triple(
                            tracks,
                            currentTrack to queueItems,
                            selectedAutoplayMood to isAutoplayEnabled,
                        ),
                ) { [allTracks, playing, settingsForAutoplay] ->
                    val [current, queued] = playing
                    val [mood, isEnabled] = settingsForAutoplay
                    val ranked =
                        if (isEnabled) {
                            computeAutoplayDomainTracks(
                                tracks = allTracks,
                                currentTrack = current,
                                queueItems = queued,
                                mood = mood,
                            )
                        } else {
                            emptyList()
                        }
                    latestAutoplayDomainTracks.value = ranked
                    ranked.toAutoplayTrackUiList()
                } ?: persistentListOf()
            val nextFromHeaderLabel =
                remember(playbackState.queue.origin, upcomingQueueItems.size) {
                    formatNextFromHeader(
                        origin = playbackState.queue.origin,
                        upcomingCount = upcomingQueueItems.size,
                    )
                }
            val isRadioStream = isRadioTrackId(currentTrack?.id?.value)
            val radioPlayerUi =
                remember(
                    currentTrack,
                    queueItems,
                    playbackState.queue.currentIndex,
                    cachedRadioStations,
                ) {
                    buildRadioPlayerUiState(
                        currentTrack = currentTrack,
                        queueItems = queueItems,
                        currentQueueIndex = playbackState.queue.currentIndex,
                        cachedStations = cachedRadioStations,
                    )
                }
            val isCurrentTrackFavorite =
                if (isRadioStream && currentTrack != null) {
                    extractRadioStationId(currentTrack.id.value) in radioFavoriteIds
                } else {
                    currentTrack?.let { track ->
                        tracksById[track.id]?.isFavorite ?: track.isFavorite
                    } ?: false
                }
            val liveNowPlayingLabel =
                if (isRadioStream) {
                    radioPlayerUi?.showSubtitle ?: currentTrack?.albumTitle
                } else {
                    null
                }
            val currentTrackUi =
                remember(currentTrack, isCurrentTrackFavorite) {
                    currentTrack?.toUi()?.copy(isFavorite = isCurrentTrackFavorite)
                }
            val activeStreamUi =
                remember(settings.streamInfoBadgeTemplate, playbackState.activeStreamInfo) {
                    playbackState.activeStreamInfo?.toUi(
                        badgeTemplate = settings.streamInfoBadgeTemplate,
                    )
                }
            val audioDetailsUi =
                remember(currentTrackUi, activeStreamUi, isBitPerfectEnabled) {
                    currentTrackUi?.let { trackUi ->
                        AudioDetailsFormatter.buildUiModel(
                            track = trackUi,
                            stream = activeStreamUi,
                            isBitPerfectEnabled = isBitPerfectEnabled,
                        )
                    }
                }
            val playbackOriginUi =
                remember(playbackState.queue.origin) { playbackState.queue.origin.toUi() }

            PlayerUiState(
                currentTrack = currentTrackUi,
                status = playbackState.status,
                positionMs = playbackState.positionMs,
                durationMs = playbackState.durationMs,
                activeStream = activeStreamUi,
                audioDetails = audioDetailsUi,
                streamInfoBadgeTemplate = settings.streamInfoBadgeTemplate,
                formattedStreamBadge = activeStreamUi?.formattedTemplateLabel.orEmpty(),
                repeatMode = playbackState.queue.repeatMode,
                isShuffled = playbackState.queue.isShuffled,
                queueItems = queueItems,
                playedQueueItems = playedQueueItems,
                upcomingQueueItems = upcomingQueueItems,
                currentQueueIndex = playbackState.queue.currentIndex,
                nextFromHeaderLabel = nextFromHeaderLabel,
                isAutoplayEnabled = isAutoplayEnabled,
                selectedAutoplayMood = selectedAutoplayMood,
                autoplayTracks = if (isAutoplayEnabled) autoplayTracks else persistentListOf(),
                artworkMode = artworkMode,
                isCurrentTrackFavorite = isCurrentTrackFavorite,
                isBitPerfectEnabled = isBitPerfectEnabled,
                isLiveStream = isRadioStream,
                liveNowPlayingLabel = liveNowPlayingLabel,
                radioPlayer = radioPlayerUi,
                sleepTimerMinutes = sleepTimerMinutes,
                playbackOrigin = playbackOriginUi,
                playlists = playlistUiItems,
            )
        }

    @Inject
    constructor(
        stateStore: StateStore,
        playbackController: PlaybackController,
        repositories: PlayerRepositories,
        settingsRepository: TimbreSettingsRepository,
        dispatchers: AppDispatchers,
    ) : this(
        stateStore = stateStore,
        playbackController = playbackController,
        libraryRepository = repositories.library,
        playlistRepository = repositories.playlists,
        settingsRepository = settingsRepository,
        dispatchers = dispatchers,
        radioRepository = repositories.radio,
        scope = null,
    )

    fun onSelectArtworkMode(mode: NowPlayingArtworkMode) {
        if (mode == NowPlayingArtworkMode.VISUAL) return
        stateStore[NowPlayingArtworkModeKey] = mode.name
    }

    fun onToggleFavorite() {
        val trackId = uiState.value.currentTrack?.id ?: return
        if (isRadioTrackId(trackId.value)) {
            val stationId = extractRadioStationId(trackId.value)
            activeScope.launch { radioRepository?.toggleFavoriteStation(stationId) }
        } else {
            activeScope.launch { libraryRepository.toggleFavorite(trackId) }
        }
    }

    fun onToggleBitPerfectMode(enabled: Boolean) {
        stateStore[BitPerfectModeKey] = enabled
    }

    fun onRequestLibraryOriginJump(jump: LibraryOriginJump) {
        stateStore[LibraryOriginJumpKey] = jump
    }

    fun onTogglePlayPause() {
        playbackController.togglePlayPause()
    }

    fun onSkipNext() {
        playbackController.skipNext()
    }

    fun onSkipPrevious() {
        playbackController.skipPrevious()
    }

    fun onSeekTo(positionMs: Long) {
        playbackController.seekTo(positionMs)
    }

    fun onCycleRepeatMode() {
        playbackController.cycleRepeatMode()
    }

    fun onToggleShuffle() {
        playbackController.toggleShuffle()
    }

    fun onPlaylistAction(action: PlayerPlaylistAction) {
        launchPlayerPlaylistAction(
            scope = activeScope,
            dispatchers = dispatchers,
            playlistRepository = playlistRepository,
            currentTrackId = uiState.value.currentTrack?.id,
            action = action,
        )
    }

    fun onQueueAction(action: QueueSheetAction) {
        when (action) {
            is QueueSheetAction.Select -> {
                playbackController.jumpToQueueIndex(action.index)
            }
            is QueueSheetAction.Remove -> {
                playbackController.removeFromQueue(action.index)
            }
            is QueueSheetAction.Move -> {
                playbackController.moveQueueItem(action.fromIndex, action.toIndex)
            }
            is QueueSheetAction.SelectMood -> {
                autoplayMoodState.value = action.mood
            }
            is QueueSheetAction.SetAutoplayEnabled -> {
                activeScope.launch {
                    settingsRepository.update { current ->
                        current.copy(isAutoplayEnabled = action.isEnabled)
                    }
                }
            }
            is QueueSheetAction.AddAutoplay -> {
                libraryTracksById.value[action.trackId]?.let(playbackController::addToQueue)
            }
            is QueueSheetAction.PlayAutoplay -> {
                libraryTracksById.value[action.trackId]?.let(playbackController::playNext)
            }
        }
    }
}

private fun buildQueueTrackUiItems(
    queue: PlaybackQueue,
    currentTrack: Track?,
    tracksById: Map<TrackId, Track>,
): ImmutableList<QueueTrackUi> {
    val occurrences = mutableMapOf<TrackId, Int>()
    return queue.items
        .mapIndexed { index, item ->
            val occurrence = occurrences.getOrElse(item.trackId) { 0 }
            occurrences[item.trackId] = occurrence + 1
            val stableKey =
                if (item.entryId > 0L) {
                    "entry_${item.entryId}"
                } else {
                    "track_${item.trackId.value}_$occurrence"
                }
            val resolvedTrack =
                tracksById[item.trackId]
                    ?: currentTrack?.takeIf { track ->
                        track.id == item.trackId
                    }
            QueueTrackUi(
                index = index,
                trackId = item.trackId,
                title = resolvedTrack?.title ?: item.trackId.value,
                artistDisplayName = resolvedTrack?.artistDisplayName.orEmpty(),
                albumTitle = resolvedTrack?.albumTitle,
                artworkUri = resolvedTrack?.artworkUri,
                durationMs = resolvedTrack?.durationMs ?: UNKNOWN_DURATION_MS,
                isCurrent = index == queue.currentIndex,
                entryKey = stableKey,
            )
        }
        .toImmutableList()
}

private const val RECENT_AUTOPLAY_COOLDOWN = 10

private fun computeAutoplayDomainTracks(
    tracks: List<Track>,
    currentTrack: Track?,
    queueItems: List<QueueTrackUi>,
    mood: AutoplayMood,
): List<Track> {
    val sessionExcludedIds = buildSet {
        currentTrack?.let { add(it.id) }
        queueItems.forEach { add(it.trackId) }
    }
    val fresh =
        rankAutoplayTracks(
            allTracks = tracks,
            currentTrack = currentTrack,
            excludedIds = sessionExcludedIds,
            mood = mood,
        )
    if (fresh.isNotEmpty() || tracks.size <= 1) return fresh

    val cooldownCount = (tracks.size - 1).coerceAtMost(RECENT_AUTOPLAY_COOLDOWN)
    val recentExcludedIds = buildSet {
        currentTrack?.let { add(it.id) }
        for (item in queueItems.asReversed()) {
            if (size >= cooldownCount) break
            add(item.trackId)
        }
    }
    return rankAutoplayTracks(
        allTracks = tracks,
        currentTrack = currentTrack,
        excludedIds = recentExcludedIds,
        mood = mood,
    )
}

private fun buildNextAutoplayContinuation(
    currentTrackId: TrackId?,
    queueTrackIds: Set<TrackId>,
    autoplayQueueState: MutableStateFlow<List<Track>>,
    mood: AutoplayMood,
): AutoplayContinuation? {
    val ranked = autoplayQueueState.value
    val nextTrack =
        ranked.firstOrNull { candidate ->
            candidate.id != currentTrackId && candidate.id !in queueTrackIds
        } ?: ranked.firstOrNull { candidate -> candidate.id != currentTrackId } ?: return null
    autoplayQueueState.value = ranked.filterNot { candidate -> candidate.id == nextTrack.id }
    return AutoplayContinuation(
        tracks = listOf(nextTrack),
        origin = PlaybackOrigin.Autoplay(reason = mood.originReason),
    )
}
