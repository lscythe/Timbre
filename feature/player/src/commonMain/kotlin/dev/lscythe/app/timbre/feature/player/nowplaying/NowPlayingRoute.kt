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

package dev.lscythe.app.timbre.feature.player.nowplaying

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.NonRestartableComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.materialkolor.PaletteStyle
import dev.lscythe.app.timbre.core.designsystem.glyph.DEFAULT_HALFTONE_GRID_SIZE
import dev.lscythe.app.timbre.core.designsystem.theme.LocalTimbreDarkTheme
import dev.lscythe.app.timbre.core.designsystem.theme.TimbreTheme
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.player_message_added_to_queue
import dev.lscythe.app.timbre.core.i18n.player_message_album_view_coming_soon
import dev.lscythe.app.timbre.core.i18n.player_message_artist_view_coming_soon
import dev.lscythe.app.timbre.core.i18n.player_message_audio_details_copied
import dev.lscythe.app.timbre.core.i18n.player_message_downloads_coming_soon
import dev.lscythe.app.timbre.core.i18n.player_message_playlists_coming_soon
import dev.lscythe.app.timbre.core.i18n.player_message_share_coming_soon
import dev.lscythe.app.timbre.core.i18n.player_message_song_credits_coming_soon
import dev.lscythe.app.timbre.core.i18n.player_message_speed_dial_coming_soon
import dev.lscythe.app.timbre.core.model.AlbumId
import dev.lscythe.app.timbre.core.model.ArtistId
import dev.lscythe.app.timbre.core.model.PlaylistId
import dev.lscythe.app.timbre.core.ui.glyph.rememberCoverGlyph
import dev.lscythe.app.timbre.core.ui.i18n.rememberUiTextMessageShower
import dev.lscythe.app.timbre.core.ui.model.PlaybackOriginAction
import dev.lscythe.app.timbre.core.ui.model.TrackUi
import dev.lscythe.app.timbre.core.ui.playlist.CreateEditPlaylistSheet
import dev.lscythe.app.timbre.core.ui.playlist.SaveToPlaylistSheet
import dev.lscythe.app.timbre.core.ui.playlist.SaveToPlaylistTargetUi
import dev.lscythe.app.timbre.core.ui.share.rememberTextSharer
import dev.lscythe.app.timbre.core.ui.state.LibraryOriginJump
import dev.lscythe.app.timbre.core.ui.webview.rememberTimbreUrlOpener
import dev.lscythe.app.timbre.feature.player.PlayerPlaylistAction
import dev.lscythe.app.timbre.feature.player.PlayerUiState
import dev.lscythe.app.timbre.feature.player.PlayerViewModel
import dev.lscythe.app.timbre.feature.player.RadioPlayerUiState
import dev.lscythe.app.timbre.feature.player.audiodetails.AudioDetailsSheet
import dev.lscythe.app.timbre.feature.player.lyrics.LyricsRoute
import dev.lscythe.app.timbre.feature.player.miniplayer.PlayerSheetMorphBridge
import dev.lscythe.app.timbre.feature.player.queue.QueueBottomSheet
import dev.lscythe.app.timbre.feature.player.queue.QueueSheetAction
import dev.lscythe.app.timbre.feature.player.radio.RadioCityStationsSheet
import dev.lscythe.app.timbre.feature.player.radio.RadioNowPlayingActions
import dev.lscythe.app.timbre.feature.player.radio.RadioNowPlayingScreen
import dev.lscythe.app.timbre.feature.player.radio.RadioStationOptionsActions
import dev.lscythe.app.timbre.feature.player.radio.RadioStationOptionsSheet
import dev.zacsweers.metrox.viewmodel.metroViewModel
import kotlinx.collections.immutable.toImmutableSet

private const val NOW_PLAYING_COLOR_TRANSITION_MS = 500
private const val LYRICS_SWAP_MS = 420
private const val LYRICS_COVER_FADE_MS = LYRICS_SWAP_MS / 2
private const val LYRICS_COVER_KEY = "lyrics_cover"
// A fade to exactly 1f ends at once and removes the player before the lyrics have covered it.
private const val BARELY_FADED = 0.99f

private data class PlaybackOriginHandlers(
    val onJumpLibrary: (LibraryOriginJump) -> Unit,
    val onOpenHome: () -> Unit,
    val onOpenArtist: (ArtistId) -> Unit,
    val onOpenAlbum: (AlbumId) -> Unit,
    val onOpenPlaylist: (PlaylistId) -> Unit,
    val onOpenLikedSongs: () -> Unit,
    val onOpenUpNext: () -> Unit,
)

private enum class NowPlayingActiveSheet {
    NONE,
    QUEUE,
    OPTIONS,
    AUDIO_DETAILS,
    SAVE_TO_PLAYLIST,
    CREATE_PLAYLIST,
    RADIO_CITY_STATIONS,
    RADIO_OPTIONS,
}

@Composable
@NonRestartableComposable
fun NowPlayingRoute(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    onNavigateToLibrary: () -> Unit = onNavigateBack,
    onNavigateToHome: () -> Unit = onNavigateBack,
    onNavigateToArtist: (ArtistId) -> Unit = {},
    onNavigateToAlbum: (AlbumId) -> Unit = {},
    onNavigateToPlaylist: (PlaylistId) -> Unit = {},
    onNavigateToLikedSongs: () -> Unit = {},
    onNavigateToRadio: () -> Unit = {},
) {
    NowPlayingRouteContent(
        onNavigateBack = onNavigateBack,
        onNavigateToLibrary = onNavigateToLibrary,
        onNavigateToHome = onNavigateToHome,
        onNavigateToArtist = onNavigateToArtist,
        onNavigateToAlbum = onNavigateToAlbum,
        onNavigateToPlaylist = onNavigateToPlaylist,
        onNavigateToLikedSongs = onNavigateToLikedSongs,
        onNavigateToRadio = onNavigateToRadio,
        morphBridge = null,
        modifier = modifier,
    )
}

@Composable
internal fun NowPlayingRouteContent(
    onNavigateBack: () -> Unit,
    onNavigateToLibrary: () -> Unit,
    onNavigateToHome: () -> Unit,
    onNavigateToArtist: (ArtistId) -> Unit,
    onNavigateToAlbum: (AlbumId) -> Unit,
    onNavigateToPlaylist: (PlaylistId) -> Unit,
    onNavigateToLikedSongs: () -> Unit,
    morphBridge: PlayerSheetMorphBridge?,
    modifier: Modifier = Modifier,
    onNavigateToRadio: () -> Unit = {},
    viewModel: PlayerViewModel = metroViewModel(),
) {
    val uiState by viewModel.uiState
    var activeSheet by rememberSaveable { mutableStateOf(NowPlayingActiveSheet.NONE) }
    val snackbarHostState = remember { SnackbarHostState() }
    val showMessage = rememberUiTextMessageShower(snackbarHostState)
    val lyricsState = rememberLyricsOpenState(isLiveStream = uiState.isLiveStream)

    val radioPlayer = uiState.radioPlayer
    if (uiState.isLiveStream && radioPlayer != null) {
        val shareText = rememberTextSharer()
        val radioActions =
            RadioNowPlayingActions(
                onNavigateBack = onNavigateBack,
                onOpenOptions = { activeSheet = NowPlayingActiveSheet.RADIO_OPTIONS },
                onToggleFavorite = viewModel::onToggleFavorite,
                onCycleSleepTimer = viewModel.radioControls::cycleSleepTimer,
                onTogglePlayPause = viewModel::onTogglePlayPause,
                onNextStation = viewModel::onSkipNext,
                onShareStation = {
                    shareText(radioPlayer.homepageUrl ?: radioPlayer.streamUrl)
                },
                onOpenCityStations = { activeSheet = NowPlayingActiveSheet.RADIO_CITY_STATIONS },
            )
        RadioNowPlayingRouteContent(
            uiState = uiState,
            radio = radioPlayer,
            activeSheet = activeSheet,
            actions = radioActions,
            onSelectSheet = { activeSheet = it },
            onSelectStation = { index -> viewModel.onQueueAction(QueueSheetAction.Select(index)) },
            onNavigateToRadio = onNavigateToRadio,
            snackbarHostState = snackbarHostState,
            morphBridge = morphBridge,
            modifier = modifier,
        )
        return
    }

    val currentTrack = uiState.currentTrack
    val glyphSeed =
        remember(currentTrack?.title, currentTrack?.albumTitle) {
            currentTrack?.title?.takeIf(String::isNotBlank) ?: currentTrack?.albumTitle.orEmpty()
        }
    val coverGlyph =
        rememberCoverGlyph(
            artworkUri = currentTrack?.artworkUri,
            fallbackSeed = glyphSeed,
            gridSize = DEFAULT_HALFTONE_GRID_SIZE,
            keepPreviousWhileLoading = true,
        )
    val seedColor =
        remember(coverGlyph.dominantColorArgb) {
            coverGlyph.dominantColorArgb?.let(::Color)
        }
    val isDarkTheme = LocalTimbreDarkTheme.current
    val openTrackSheet = { sheet: NowPlayingActiveSheet ->
        if (currentTrack != null) activeSheet = sheet
    }

    TimbreTheme(
        isDarkTheme = isDarkTheme,
        seedColor = seedColor,
        isAmoled = isDarkTheme,
        style = PaletteStyle.Content,
        isAnimated = true,
        animationSpec =
            tween(durationMillis = NOW_PLAYING_COLOR_TRANSITION_MS, easing = FastOutSlowInEasing),
    ) {
        Box(modifier = modifier.fillMaxSize()) {
            LyricsSwap(
                isOpen = lyricsState.value && currentTrack != null,
                lyrics = { coverModifier ->
                    LyricsRoute(
                        onNavigateBack = { lyricsState.value = false },
                        onOpenOptions = { openTrackSheet(NowPlayingActiveSheet.OPTIONS) },
                        modifier = Modifier.fillMaxSize(),
                        coverModifier = coverModifier,
                    ) { sectionSpacing, badge ->
                        NowPlayingControls(
                            uiState = uiState,
                            sectionSpacing = sectionSpacing,
                            onSeek = viewModel::onSeekTo,
                            onToggleShuffle = viewModel::onToggleShuffle,
                            onSkipPrevious = viewModel::onSkipPrevious,
                            onTogglePlayPause = viewModel::onTogglePlayPause,
                            onSkipNext = viewModel::onSkipNext,
                            onCycleRepeatMode = viewModel::onCycleRepeatMode,
                            onToggleLyrics = { lyricsState.value = false },
                            onOpenQueue = { activeSheet = NowPlayingActiveSheet.QUEUE },
                            isLyricsOpen = true,
                            badge = badge,
                        )
                    }
                },
            ) { coverModifier ->
                NowPlayingScreenContent(
                    uiState = uiState,
                    coverGlyph = coverGlyph,
                    onSelectArtworkMode = viewModel::onSelectArtworkMode,
                    onSelectQueueItem = { index ->
                        viewModel.onQueueAction(QueueSheetAction.Select(index))
                    },
                    onNavigateBack = onNavigateBack,
                    onOpenPlaybackOrigin = {
                        handlePlaybackOriginAction(
                            action = uiState.playbackOrigin.action,
                            handlers =
                                PlaybackOriginHandlers(
                                    onJumpLibrary = { jump ->
                                        viewModel.onRequestLibraryOriginJump(jump)
                                        onNavigateToLibrary()
                                    },
                                    onOpenHome = onNavigateToHome,
                                    onOpenArtist = onNavigateToArtist,
                                    onOpenAlbum = onNavigateToAlbum,
                                    onOpenPlaylist = onNavigateToPlaylist,
                                    onOpenLikedSongs = onNavigateToLikedSongs,
                                    onOpenUpNext = {
                                        activeSheet = NowPlayingActiveSheet.QUEUE
                                    },
                                ),
                        )
                    },
                    onOpenOptions = { openTrackSheet(NowPlayingActiveSheet.OPTIONS) },
                    onOpenAudioDetails = {
                        openTrackSheet(NowPlayingActiveSheet.AUDIO_DETAILS)
                    },
                    onOpenQueue = { activeSheet = NowPlayingActiveSheet.QUEUE },
                    onOpenLyrics = { lyricsState.value = true },
                    onToggleFavorite = viewModel::onToggleFavorite,
                    onTogglePlayPause = viewModel::onTogglePlayPause,
                    onSkipPrevious = viewModel::onSkipPrevious,
                    onSkipNext = viewModel::onSkipNext,
                    onSeek = viewModel::onSeekTo,
                    onCycleRepeatMode = viewModel::onCycleRepeatMode,
                    onToggleShuffle = viewModel::onToggleShuffle,
                    onOpenArtist =
                        currentTrack?.primaryArtistId?.let { artistId ->
                            { onNavigateToArtist(artistId) }
                        },
                    onOpenAlbum =
                        currentTrack?.albumId?.let { albumId ->
                            { onNavigateToAlbum(albumId) }
                        },
                    morphBridge = morphBridge,
                    modifier = Modifier.fillMaxSize(),
                    coverModifier = coverModifier,
                )
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.align(Alignment.BottomCenter),
            )

            NowPlayingModalSheets(
                activeSheet = activeSheet,
                uiState = uiState,
                onSelectSheet = { activeSheet = it },
                onQueueAction = { action ->
                    viewModel.onQueueAction(action)
                    when (action) {
                        is QueueSheetAction.Select,
                        is QueueSheetAction.PlayAutoplay -> {
                            activeSheet = NowPlayingActiveSheet.NONE
                        }
                        is QueueSheetAction.AddAutoplay -> {
                            showMessage(
                                UiText.Resource(I18nRes.string.player_message_added_to_queue),
                            )
                        }
                        is QueueSheetAction.Remove,
                        is QueueSheetAction.Move,
                        is QueueSheetAction.SelectMood,
                        is QueueSheetAction.SetAutoplayEnabled -> {}
                    }
                },
                onToggleBitPerfectMode = viewModel::onToggleBitPerfectMode,
                onPlaylistAction = viewModel::onPlaylistAction,
                onNavigateToArtist = onNavigateToArtist,
                onNavigateToAlbum = onNavigateToAlbum,
                onShowMessage = showMessage,
                isDarkTheme = isDarkTheme,
            )
        }
    }
}

@Composable
private fun NowPlayingModalSheets(
    activeSheet: NowPlayingActiveSheet,
    uiState: PlayerUiState,
    onSelectSheet: (NowPlayingActiveSheet) -> Unit,
    onQueueAction: (QueueSheetAction) -> Unit,
    onToggleBitPerfectMode: (Boolean) -> Unit,
    onPlaylistAction: (PlayerPlaylistAction) -> Unit,
    onNavigateToArtist: (ArtistId) -> Unit,
    onNavigateToAlbum: (AlbumId) -> Unit,
    onShowMessage: (UiText) -> Unit,
    isDarkTheme: Boolean,
) {
    val track = uiState.currentTrack
    when (activeSheet) {
        NowPlayingActiveSheet.NONE -> {}

        NowPlayingActiveSheet.QUEUE -> {
            QueueBottomSheet(
                currentTrack = track,
                isPlaying = uiState.isPlaying,
                nextFromHeaderLabel = uiState.nextFromHeaderLabel,
                playedQueueItems = uiState.playedQueueItems,
                upcomingQueueItems = uiState.upcomingQueueItems,
                isAutoplayEnabled = uiState.isAutoplayEnabled,
                selectedAutoplayMood = uiState.selectedAutoplayMood,
                autoplayTracks = uiState.autoplayTracks,
                onQueueAction = onQueueAction,
                onDismiss = { onSelectSheet(NowPlayingActiveSheet.NONE) },
            )
        }

        NowPlayingActiveSheet.OPTIONS -> {
            if (track != null) {
                val optionCallbacks =
                    NowPlayingOptionCallbacks(
                        onSelectSheet = onSelectSheet,
                        onNavigateToArtist = onNavigateToArtist,
                        onNavigateToAlbum = onNavigateToAlbum,
                        onShowMessage = onShowMessage,
                    )
                NowPlayingOptionsSheet(
                    track = track,
                    activeStream = uiState.activeStream,
                    onAction = { action ->
                        dispatchOptionAction(
                            action = action,
                            track = track,
                            callbacks = optionCallbacks,
                        )
                    },
                    onDismiss = { onSelectSheet(NowPlayingActiveSheet.NONE) },
                )
            }
        }

        NowPlayingActiveSheet.AUDIO_DETAILS -> {
            val details = uiState.audioDetails
            if (details != null) {
                AudioDetailsSheet(
                    details = details,
                    isPlaying = uiState.isPlaying,
                    isBitPerfectEnabled = uiState.isBitPerfectEnabled,
                    onToggleBitPerfectMode = onToggleBitPerfectMode,
                    onCopyDetails = {
                        onShowMessage(
                            UiText.Resource(I18nRes.string.player_message_audio_details_copied),
                        )
                    },
                    onDismiss = { onSelectSheet(NowPlayingActiveSheet.NONE) },
                )
            }
        }

        NowPlayingActiveSheet.SAVE_TO_PLAYLIST,
        NowPlayingActiveSheet.CREATE_PLAYLIST -> {
            if (track != null) {
                NowPlayingPlaylistSheets(
                    activeSheet = activeSheet,
                    track = track,
                    uiState = uiState,
                    isDarkTheme = isDarkTheme,
                    onSelectSheet = onSelectSheet,
                    onPlaylistAction = onPlaylistAction,
                    onShowMessage = onShowMessage,
                )
            }
        }
        NowPlayingActiveSheet.RADIO_CITY_STATIONS,
        NowPlayingActiveSheet.RADIO_OPTIONS -> {}
    }
}

@Composable
private fun NowPlayingPlaylistSheets(
    activeSheet: NowPlayingActiveSheet,
    track: TrackUi,
    uiState: PlayerUiState,
    isDarkTheme: Boolean,
    onSelectSheet: (NowPlayingActiveSheet) -> Unit,
    onPlaylistAction: (PlayerPlaylistAction) -> Unit,
    onShowMessage: (UiText) -> Unit,
) {
    TimbreTheme(isDarkTheme = isDarkTheme) {
        when (activeSheet) {
            NowPlayingActiveSheet.SAVE_TO_PLAYLIST -> {
                val alreadyContainsIds =
                    remember(uiState.playlists, track.id) {
                        uiState.playlists
                            .filter { playlist -> track.id in playlist.trackIds }
                            .map { playlist -> playlist.id }
                            .toImmutableSet()
                    }
                SaveToPlaylistSheet(
                    target =
                        SaveToPlaylistTargetUi(
                            title = track.title,
                            subtitle = track.artistDisplayName,
                            artworkUri = track.artworkUri,
                            glyphSeed = track.glyphSeed,
                        ),
                    playlists = uiState.playlists,
                    alreadyContainsPlaylistIds = alreadyContainsIds,
                    onDismiss = { onSelectSheet(NowPlayingActiveSheet.NONE) },
                    onCreateNewPlaylist = {
                        onSelectSheet(NowPlayingActiveSheet.CREATE_PLAYLIST)
                    },
                    onSaveToPlaylists = { playlistIds ->
                        onSelectSheet(NowPlayingActiveSheet.NONE)
                        onPlaylistAction(
                            PlayerPlaylistAction.SaveCurrentTrackToPlaylists(
                                playlistIds = playlistIds,
                                onComplete = onShowMessage,
                            ),
                        )
                    },
                )
            }
            NowPlayingActiveSheet.CREATE_PLAYLIST -> {
                CreateEditPlaylistSheet(
                    onDismiss = { onSelectSheet(NowPlayingActiveSheet.NONE) },
                    onSubmit = { draft ->
                        onSelectSheet(NowPlayingActiveSheet.NONE)
                        onPlaylistAction(
                            PlayerPlaylistAction.CreatePlaylistWithCurrentTrack(
                                name = draft.name,
                                description = draft.description,
                                artworkUri = draft.artworkUri,
                                onComplete = onShowMessage,
                            ),
                        )
                    },
                )
            }
            NowPlayingActiveSheet.NONE,
            NowPlayingActiveSheet.QUEUE,
            NowPlayingActiveSheet.OPTIONS,
            NowPlayingActiveSheet.AUDIO_DETAILS,
            NowPlayingActiveSheet.RADIO_CITY_STATIONS,
            NowPlayingActiveSheet.RADIO_OPTIONS -> {}
        }
    }
}

@Composable
private fun RadioNowPlayingRouteContent(
    uiState: PlayerUiState,
    radio: RadioPlayerUiState,
    activeSheet: NowPlayingActiveSheet,
    actions: RadioNowPlayingActions,
    onSelectSheet: (NowPlayingActiveSheet) -> Unit,
    onSelectStation: (Int) -> Unit,
    onNavigateToRadio: () -> Unit,
    snackbarHostState: SnackbarHostState,
    morphBridge: PlayerSheetMorphBridge?,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize()) {
        RadioNowPlayingScreen(
            uiState = uiState,
            radio = radio,
            actions = actions,
            morphBridge = morphBridge,
            modifier = Modifier.fillMaxSize(),
        )
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
        RadioNowPlayingModalSheets(
            activeSheet = activeSheet,
            radio = radio,
            sleepTimerMinutes = uiState.sleepTimerMinutes,
            onSelectSheet = onSelectSheet,
            onSelectStation = onSelectStation,
            onShareStation = actions.onShareStation,
            onCycleSleepTimer = actions.onCycleSleepTimer,
            onNavigateToRadio = onNavigateToRadio,
        )
    }
}

@Composable
private fun RadioNowPlayingModalSheets(
    activeSheet: NowPlayingActiveSheet,
    radio: RadioPlayerUiState,
    sleepTimerMinutes: Int?,
    onSelectSheet: (NowPlayingActiveSheet) -> Unit,
    onSelectStation: (Int) -> Unit,
    onShareStation: () -> Unit,
    onCycleSleepTimer: () -> Unit,
    onNavigateToRadio: () -> Unit,
) {
    val openUrl = rememberTimbreUrlOpener()
    when (activeSheet) {
        NowPlayingActiveSheet.RADIO_CITY_STATIONS -> {
            RadioCityStationsSheet(
                cityName = radio.queueCityName,
                stations = radio.cityStations,
                onSelectStation = { index ->
                    onSelectSheet(NowPlayingActiveSheet.NONE)
                    onSelectStation(index)
                },
                onOpenWorldMap = {
                    onSelectSheet(NowPlayingActiveSheet.NONE)
                    onNavigateToRadio()
                },
                onDismiss = { onSelectSheet(NowPlayingActiveSheet.NONE) },
            )
        }
        NowPlayingActiveSheet.RADIO_OPTIONS -> {
            RadioStationOptionsSheet(
                radio = radio,
                sleepTimerMinutes = sleepTimerMinutes,
                actions =
                    RadioStationOptionsActions(
                        onShare = {
                            onSelectSheet(NowPlayingActiveSheet.NONE)
                            onShareStation()
                        },
                        onOpenWebsite = {
                            onSelectSheet(NowPlayingActiveSheet.NONE)
                            radio.homepageUrl?.let(openUrl)
                        },
                        onCycleSleepTimer = onCycleSleepTimer,
                        onShowOnMap = {
                            onSelectSheet(NowPlayingActiveSheet.NONE)
                            onNavigateToRadio()
                        },
                    ),
                onDismiss = { onSelectSheet(NowPlayingActiveSheet.NONE) },
            )
        }
        NowPlayingActiveSheet.NONE,
        NowPlayingActiveSheet.QUEUE,
        NowPlayingActiveSheet.OPTIONS,
        NowPlayingActiveSheet.AUDIO_DETAILS,
        NowPlayingActiveSheet.SAVE_TO_PLAYLIST,
        NowPlayingActiveSheet.CREATE_PLAYLIST -> {}
    }
}

private data class NowPlayingOptionCallbacks(
    val onSelectSheet: (NowPlayingActiveSheet) -> Unit,
    val onNavigateToArtist: (ArtistId) -> Unit,
    val onNavigateToAlbum: (AlbumId) -> Unit,
    val onShowMessage: (UiText) -> Unit,
)

private fun dispatchOptionAction(
    action: NowPlayingOptionAction,
    track: TrackUi,
    callbacks: NowPlayingOptionCallbacks,
) {
    val artistId = track.primaryArtistId
    val albumId = track.albumId
    when {
        action == NowPlayingOptionAction.SAVE_TO_PLAYLIST -> {
            callbacks.onSelectSheet(NowPlayingActiveSheet.SAVE_TO_PLAYLIST)
        }
        action == NowPlayingOptionAction.AUDIO_DETAILS -> {
            callbacks.onSelectSheet(NowPlayingActiveSheet.AUDIO_DETAILS)
        }
        action == NowPlayingOptionAction.GO_TO_ARTIST && artistId != null -> {
            callbacks.onSelectSheet(NowPlayingActiveSheet.NONE)
            callbacks.onNavigateToArtist(artistId)
        }
        action == NowPlayingOptionAction.GO_TO_ALBUM && albumId != null -> {
            callbacks.onSelectSheet(NowPlayingActiveSheet.NONE)
            callbacks.onNavigateToAlbum(albumId)
        }
        else -> {
            callbacks.onSelectSheet(NowPlayingActiveSheet.NONE)
            optionFeedbackMessage(action)?.let(callbacks.onShowMessage)
        }
    }
}

private fun lyricsSwapTransition(isOpening: Boolean): ContentTransform =
    if (isOpening) {
        ContentTransform(
            targetContentEnter = fadeIn(tween(LYRICS_SWAP_MS)),
            initialContentExit = fadeOut(tween(LYRICS_SWAP_MS), targetAlpha = BARELY_FADED),
            targetContentZIndex = 1f,
        )
    } else {
        EnterTransition.None togetherWith fadeOut(tween(LYRICS_SWAP_MS))
    }

@Composable
private fun rememberLyricsOpenState(isLiveStream: Boolean): MutableState<Boolean> {
    val openState = rememberSaveable { mutableStateOf(false) }
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = openState.value,
        onBackCompleted = { openState.value = false },
    )
    if (isLiveStream && openState.value) {
        SideEffect { openState.value = false }
    }
    return openState
}

@Composable
private fun LyricsSwap(
    isOpen: Boolean,
    lyrics: @Composable (coverModifier: Modifier) -> Unit,
    nowPlaying: @Composable (coverModifier: Modifier) -> Unit,
) {
    SharedTransitionLayout {
        AnimatedContent(
            targetState = isOpen,
            transitionSpec = { lyricsSwapTransition(isOpening = targetState) },
        ) { isShowingLyrics ->
            val coverModifier =
                Modifier.sharedBounds(
                    sharedContentState = rememberSharedContentState(LYRICS_COVER_KEY),
                    animatedVisibilityScope = this,
                    enter = fadeIn(tween(LYRICS_COVER_FADE_MS)),
                    exit = fadeOut(tween(LYRICS_COVER_FADE_MS, LYRICS_COVER_FADE_MS)),
                    boundsTransform = { _, _ ->
                        tween(LYRICS_SWAP_MS, easing = FastOutSlowInEasing)
                    },
                    resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
                )
            if (isShowingLyrics) {
                lyrics(coverModifier)
            } else {
                nowPlaying(coverModifier)
            }
        }
    }
}

private fun handlePlaybackOriginAction(
    action: PlaybackOriginAction,
    handlers: PlaybackOriginHandlers,
) {
    when (action) {
        is PlaybackOriginAction.OpenPlaylist -> {
            handlers.onOpenPlaylist(action.playlistId)
        }

        is PlaybackOriginAction.OpenAlbum -> {
            handlers.onOpenAlbum(action.albumId)
        }

        is PlaybackOriginAction.OpenArtist -> {
            handlers.onOpenArtist(action.artistId)
        }

        PlaybackOriginAction.OpenLibrarySongs -> {
            handlers.onJumpLibrary(LibraryOriginJump.Songs)
        }

        PlaybackOriginAction.OpenLikedSongs -> {
            handlers.onOpenLikedSongs()
        }

        PlaybackOriginAction.OpenHome -> {
            handlers.onOpenHome()
        }

        is PlaybackOriginAction.OpenSearch -> {
            handlers.onJumpLibrary(LibraryOriginJump.Search(query = action.query))
        }

        PlaybackOriginAction.OpenUpNext -> {
            handlers.onOpenUpNext()
        }
    }
}

private fun optionFeedbackMessage(action: NowPlayingOptionAction): UiText? =
    when (action) {
        NowPlayingOptionAction.SAVE_TO_PLAYLIST ->
            UiText.Resource(I18nRes.string.player_message_playlists_coming_soon)
        NowPlayingOptionAction.SHARE ->
            UiText.Resource(I18nRes.string.player_message_share_coming_soon)
        NowPlayingOptionAction.DOWNLOAD ->
            UiText.Resource(I18nRes.string.player_message_downloads_coming_soon)
        NowPlayingOptionAction.GO_TO_ALBUM ->
            UiText.Resource(I18nRes.string.player_message_album_view_coming_soon)
        NowPlayingOptionAction.GO_TO_ARTIST ->
            UiText.Resource(I18nRes.string.player_message_artist_view_coming_soon)
        NowPlayingOptionAction.VIEW_SONG_CREDITS ->
            UiText.Resource(I18nRes.string.player_message_song_credits_coming_soon)
        NowPlayingOptionAction.PIN_TO_SPEED_DIAL ->
            UiText.Resource(I18nRes.string.player_message_speed_dial_coming_soon)
        NowPlayingOptionAction.AUDIO_DETAILS -> null
    }
