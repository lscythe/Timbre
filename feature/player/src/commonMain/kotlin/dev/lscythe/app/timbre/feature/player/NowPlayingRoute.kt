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

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.materialkolor.PaletteStyle
import dev.lscythe.app.timbre.core.designsystem.glyph.DEFAULT_HALFTONE_GRID_SIZE
import dev.lscythe.app.timbre.core.designsystem.theme.LocalTimbreDarkTheme
import dev.lscythe.app.timbre.core.designsystem.theme.TimbreSeedColor
import dev.lscythe.app.timbre.core.designsystem.theme.TimbreTheme
import dev.lscythe.app.timbre.core.ui.LibraryOriginJump
import dev.lscythe.app.timbre.core.ui.glyph.rememberCoverGlyph
import dev.lscythe.app.timbre.core.ui.model.PlaybackOriginAction
import dev.zacsweers.metrox.viewmodel.metroViewModel
import kotlinx.coroutines.launch

private const val NOW_PLAYING_COLOR_TRANSITION_MS = 500

private enum class NowPlayingActiveSheet {
    NONE,
    QUEUE,
    OPTIONS,
    AUDIO_DETAILS,
}

/**
 * Stateful Now Playing route binding [PlayerViewModel], album-driven dynamic theming, navigation
 * back, and the queue, options, and audio details modal sheets to the stateless [NowPlayingScreen].
 */
@Composable
fun NowPlayingRoute(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    onNavigateToLibrary: () -> Unit = onNavigateBack,
    onNavigateToHome: () -> Unit = onNavigateBack,
    viewModel: PlayerViewModel = metroViewModel(),
) {
    val uiState by viewModel.uiState
    var activeSheet by remember { mutableStateOf(NowPlayingActiveSheet.NONE) }
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val showMessage: (String) -> Unit = { message ->
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    val currentTrack = uiState.currentTrack
    val glyphSeed =
        remember(currentTrack?.albumTitle, currentTrack?.title) {
            currentTrack?.albumTitle?.takeIf(String::isNotBlank) ?: currentTrack?.title.orEmpty()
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
            coverGlyph.dominantColorArgb?.let(::Color) ?: TimbreSeedColor
        }
    val isDarkTheme = LocalTimbreDarkTheme.current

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
            NowPlayingScreen(
                uiState = uiState,
                coverGlyph = coverGlyph,
                onSelectArtworkMode = viewModel::onSelectArtworkMode,
                onSelectQueueItem = viewModel::onQueueItemSelected,
                onNavigateBack = onNavigateBack,
                onOpenPlaybackOrigin = {
                    handlePlaybackOriginAction(
                        action = uiState.playbackOrigin.action,
                        onJumpLibrary = { jump ->
                            viewModel.onRequestLibraryOriginJump(jump)
                            onNavigateToLibrary()
                        },
                        onOpenHome = onNavigateToHome,
                        onOpenUpNext = { activeSheet = NowPlayingActiveSheet.QUEUE },
                        onShowMessage = showMessage,
                    )
                },
                onOpenOptions = {
                    if (currentTrack != null) {
                        activeSheet = NowPlayingActiveSheet.OPTIONS
                    }
                },
                onOpenAudioDetails = {
                    if (currentTrack != null) {
                        activeSheet = NowPlayingActiveSheet.AUDIO_DETAILS
                    }
                },
                onOpenQueue = { activeSheet = NowPlayingActiveSheet.QUEUE },
                onOpenLyrics = { showMessage("Synced lyrics coming soon") },
                onToggleFavorite = viewModel::onToggleFavorite,
                onTogglePlayPause = viewModel::onTogglePlayPause,
                onSkipPrevious = viewModel::onSkipPrevious,
                onSkipNext = viewModel::onSkipNext,
                onSeek = viewModel::onSeekTo,
                onCycleRepeatMode = viewModel::onCycleRepeatMode,
                onToggleShuffle = viewModel::onToggleShuffle,
                modifier = Modifier.fillMaxSize(),
            )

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
                            showMessage("Added to queue")
                        }
                        is QueueSheetAction.Remove,
                        is QueueSheetAction.Move,
                        is QueueSheetAction.SelectMood -> {}
                    }
                },
                onToggleBitPerfectMode = viewModel::onToggleBitPerfectMode,
                onShowMessage = showMessage,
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
    onShowMessage: (String) -> Unit,
) {
    val track = uiState.currentTrack
    when (activeSheet) {
        NowPlayingActiveSheet.NONE -> {}

        NowPlayingActiveSheet.QUEUE -> {
            QueueBottomSheet(
                currentTrack = track,
                isPlaying = uiState.isPlaying,
                nextFromHeaderLabel = uiState.nextFromHeaderLabel,
                upcomingQueueItems = uiState.upcomingQueueItems,
                selectedAutoplayMood = uiState.selectedAutoplayMood,
                autoplayTracks = uiState.autoplayTracks,
                onQueueAction = onQueueAction,
                onDismiss = { onSelectSheet(NowPlayingActiveSheet.NONE) },
            )
        }

        NowPlayingActiveSheet.OPTIONS -> {
            if (track != null) {
                NowPlayingOptionsSheet(
                    track = track,
                    activeStream = uiState.activeStream,
                    onAction = { action ->
                        if (action == NowPlayingOptionAction.AUDIO_DETAILS) {
                            onSelectSheet(NowPlayingActiveSheet.AUDIO_DETAILS)
                        } else {
                            onSelectSheet(NowPlayingActiveSheet.NONE)
                            onShowMessage(optionFeedbackMessage(action))
                        }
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
                    onCopyDetails = { onShowMessage("Audio details copied") },
                    onDismiss = { onSelectSheet(NowPlayingActiveSheet.NONE) },
                )
            }
        }
    }
}

private fun handlePlaybackOriginAction(
    action: PlaybackOriginAction,
    onJumpLibrary: (LibraryOriginJump) -> Unit,
    onOpenHome: () -> Unit,
    onOpenUpNext: () -> Unit,
    onShowMessage: (String) -> Unit,
) {
    when (action) {
        is PlaybackOriginAction.OpenPlaylist -> {
            onShowMessage("Playlist detail coming soon")
        }

        is PlaybackOriginAction.OpenAlbum -> {
            onJumpLibrary(LibraryOriginJump.Album(albumId = action.albumId, title = action.title))
        }

        is PlaybackOriginAction.OpenArtist -> {
            onJumpLibrary(LibraryOriginJump.Artist(artistId = action.artistId, name = action.name))
        }

        PlaybackOriginAction.OpenLibrarySongs -> {
            onJumpLibrary(LibraryOriginJump.Songs)
        }

        PlaybackOriginAction.OpenLikedSongs -> {
            onJumpLibrary(LibraryOriginJump.LikedSongs)
        }

        PlaybackOriginAction.OpenHome -> {
            onOpenHome()
        }

        is PlaybackOriginAction.OpenSearch -> {
            onJumpLibrary(LibraryOriginJump.Search(query = action.query))
        }

        PlaybackOriginAction.OpenUpNext -> {
            onOpenUpNext()
        }
    }
}

private fun optionFeedbackMessage(action: NowPlayingOptionAction): String =
    when (action) {
        NowPlayingOptionAction.SAVE_TO_PLAYLIST -> "Playlists coming soon"
        NowPlayingOptionAction.SHARE -> "Share coming soon"
        NowPlayingOptionAction.DOWNLOAD -> "Offline downloads coming soon"
        NowPlayingOptionAction.GO_TO_ALBUM -> "Album view coming soon"
        NowPlayingOptionAction.GO_TO_ARTIST -> "Artist view coming soon"
        NowPlayingOptionAction.VIEW_SONG_CREDITS -> "Song credits coming soon"
        NowPlayingOptionAction.PIN_TO_SPEED_DIAL -> "Speed dial pins coming soon"
        NowPlayingOptionAction.AUDIO_DETAILS -> ""
    }
