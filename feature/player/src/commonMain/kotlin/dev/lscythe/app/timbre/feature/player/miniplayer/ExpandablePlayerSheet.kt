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

package dev.lscythe.app.timbre.feature.player.miniplayer

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.materialkolor.PaletteStyle
import dev.lscythe.app.timbre.core.designsystem.component.PixelIcon
import dev.lscythe.app.timbre.core.designsystem.glyph.DEFAULT_HALFTONE_GRID_SIZE
import dev.lscythe.app.timbre.core.designsystem.glyph.GlyphCanvas
import dev.lscythe.app.timbre.core.designsystem.glyph.GlyphPattern
import dev.lscythe.app.timbre.core.designsystem.motion.TimbreMotion
import dev.lscythe.app.timbre.core.designsystem.theme.LocalTimbreDarkTheme
import dev.lscythe.app.timbre.core.designsystem.theme.TimbreTheme
import dev.lscythe.app.timbre.core.model.AlbumId
import dev.lscythe.app.timbre.core.model.ArtistId
import dev.lscythe.app.timbre.core.model.ArtworkDisplayStyle
import dev.lscythe.app.timbre.core.model.PlaylistId
import dev.lscythe.app.timbre.core.resources.icons.Pause
import dev.lscythe.app.timbre.core.resources.icons.PlayFilled
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import dev.lscythe.app.timbre.core.ui.artwork.LocalArtworkDisplayStyle
import dev.lscythe.app.timbre.core.ui.artwork.TimbreArtwork
import dev.lscythe.app.timbre.core.ui.glyph.rememberCoverGlyph
import dev.lscythe.app.timbre.core.ui.model.TrackUi
import dev.lscythe.app.timbre.feature.player.NowPlayingArtworkMode
import dev.lscythe.app.timbre.feature.player.PlayerUiState
import dev.lscythe.app.timbre.feature.player.PlayerViewModel
import dev.lscythe.app.timbre.feature.player.nowplaying.NowPlayingRouteContent
import dev.zacsweers.metrox.viewmodel.metroViewModel
import kotlin.math.abs

private const val SHEET_COLOR_TRANSITION_MS = 500
private const val EXPANDED_RENDER_THRESHOLD = 0.005f
private const val BACK_HANDLER_THRESHOLD = 0.05f
private const val DOTS_CROSSFADE_START = 0.25f
private const val GLOBAL_DOTS_FADE_MS = 420
private const val DOTS_CROSSFADE_END = 0.85f
private const val PLAY_COLOR_TRANSITION_START = 0.55f
private const val PLAY_COLOR_TRANSITION_END = 0.96f
private const val MINI_DISC_RING_MAX_ALPHA = 0.16f
private const val MINI_DISC_RING_FADE_RATE = 2f
private const val MINI_DISC_RING_EPSILON = 0.01f
private const val GESTURE_AXIS_NONE = 0
private const val GESTURE_AXIS_HORIZONTAL = 1
private const val GESTURE_AXIS_VERTICAL = 2

private val SheetFlingVelocityThreshold = 420.dp
private val SheetHorizontalSwipeThreshold = 52.dp
private val SheetCollapsedElevation = 0.dp
private val SheetCollapsedBorderWidth = 1.dp
private val MiniPlayIconSize = 20.dp
private val ExpandedPlayIconSize = 26.dp
private val MiniFadeDrift = 8.dp

@Immutable
private data class PlayerSheetContentData(
    val uiState: PlayerUiState,
    val currentTrack: TrackUi,
    val coverGlyph: GlyphPattern,
    val miniPalette: MiniPlayerPalette,
    val miniSwipeDirection: Int,
    val collapsedBottomInset: Dp,
    val collapsedStartInset: Dp,
    val dockProgress: Float,
)

@Immutable
private data class PlayerSheetActions(
    val onTogglePlayPause: () -> Unit,
    val onSkipNext: () -> Unit,
    val onSkipPrevious: () -> Unit,
)

@Immutable
private data class PlayerSheetExpandedColors(
    val surface: Color,
    val onSurface: Color,
    val primary: Color,
    val onPrimary: Color,
)

@Immutable
private data class PlayerSheetDragConfig(
    val totalTravelPx: Float,
    val flingThresholdPx: Float,
    val horizontalSwipeThresholdPx: Float,
)

@Composable
fun ExpandablePlayerSheet(
    sheetState: ExpandablePlayerSheetState,
    collapsedBottomInset: Dp,
    collapsedStartInset: Dp,
    onNavigateToLibrary: () -> Unit,
    onNavigateToHome: () -> Unit,
    modifier: Modifier = Modifier,
    isDocked: Boolean = false,
    onNavigateToArtist: (ArtistId) -> Unit = {},
    onNavigateToAlbum: (AlbumId) -> Unit = {},
    onNavigateToPlaylist: (PlaylistId) -> Unit = {},
    onNavigateToLikedSongs: () -> Unit = {},
    onNavigateToRadio: () -> Unit = {},
    viewModel: PlayerViewModel = metroViewModel(),
) {
    val uiState by viewModel.uiState
    val currentTrack = uiState.currentTrack ?: return
    val isDarkTheme = LocalTimbreDarkTheme.current
    val miniPalette =
        rememberMiniPlayerPalette(
            isDarkTheme = isDarkTheme,
            isLiveStream = uiState.isLiveStream,
        )
    val dockProgress by
        animateFloatAsState(
            targetValue = if (isDocked) 1f else 0f,
            animationSpec = tween(durationMillis = TimbreMotion.SHEET_TRANSITION_MS),
            label = "mini_player_dock_progress",
        )
    var miniSwipeDirection by remember { mutableIntStateOf(1) }

    val navEventState = rememberNavigationEventState(NavigationEventInfo.None)
    NavigationBackHandler(
        state = navEventState,
        isBackEnabled = sheetState.fraction > BACK_HANDLER_THRESHOLD,
        onBackCompleted = { sheetState.collapse() },
    )

    val glyphSeed =
        remember(currentTrack.title, currentTrack.albumTitle) {
            currentTrack.title.ifBlank { currentTrack.albumTitle.orEmpty() }
        }
    val coverGlyph =
        rememberCoverGlyph(
            artworkUri = currentTrack.artworkUri,
            fallbackSeed = glyphSeed,
            gridSize = DEFAULT_HALFTONE_GRID_SIZE,
            keepPreviousWhileLoading = true,
        )
    val dynamicSeed =
        remember(coverGlyph.dominantColorArgb) {
            coverGlyph.dominantColorArgb?.let(::Color)
        }
    val contentData =
        PlayerSheetContentData(
            uiState = uiState,
            currentTrack = currentTrack,
            coverGlyph = coverGlyph,
            miniPalette = miniPalette,
            miniSwipeDirection = miniSwipeDirection,
            collapsedBottomInset = collapsedBottomInset,
            collapsedStartInset = collapsedStartInset,
            dockProgress = dockProgress,
        )
    val actions =
        PlayerSheetActions(
            onTogglePlayPause = viewModel::onTogglePlayPause,
            onSkipNext = {
                miniSwipeDirection = 1
                viewModel.onSkipNext()
            },
            onSkipPrevious = {
                miniSwipeDirection = -1
                viewModel.onSkipPrevious()
            },
        )

    TimbreTheme(
        isDarkTheme = isDarkTheme,
        seedColor = dynamicSeed,
        isAmoled = isDarkTheme,
        style = PaletteStyle.Content,
        isAnimated = true,
        animationSpec =
            tween(durationMillis = SHEET_COLOR_TRANSITION_MS, easing = FastOutSlowInEasing),
    ) {
        ExpandablePlayerSheetContainer(
            sheetState = sheetState,
            content = contentData,
            actions = actions,
            expandedContent = { morphBridge ->
                NowPlayingRouteContent(
                    onNavigateBack = sheetState::collapse,
                    onNavigateToLibrary = {
                        sheetState.collapse()
                        onNavigateToLibrary()
                    },
                    onNavigateToHome = {
                        sheetState.collapse()
                        onNavigateToHome()
                    },
                    onNavigateToArtist = { artistId ->
                        sheetState.collapse()
                        onNavigateToArtist(artistId)
                    },
                    onNavigateToAlbum = { albumId ->
                        sheetState.collapse()
                        onNavigateToAlbum(albumId)
                    },
                    onNavigateToPlaylist = { playlistId ->
                        sheetState.collapse()
                        onNavigateToPlaylist(playlistId)
                    },
                    onNavigateToLikedSongs = {
                        sheetState.collapse()
                        onNavigateToLikedSongs()
                    },
                    onNavigateToRadio = {
                        sheetState.collapse()
                        onNavigateToRadio()
                    },
                    morphBridge = morphBridge,
                    modifier = Modifier.fillMaxSize(),
                )
            },
            modifier = modifier,
        )
    }
}

@Composable
private fun ExpandablePlayerSheetContainer(
    sheetState: ExpandablePlayerSheetState,
    content: PlayerSheetContentData,
    actions: PlayerSheetActions,
    expandedContent: @Composable (PlayerSheetMorphBridge) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val systemBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val morphBridge = remember { PlayerSheetMorphBridge() }
    val expandedColors =
        PlayerSheetExpandedColors(
            surface =
                if (content.uiState.isLiveStream) {
                    Color.Black
                } else {
                    MaterialTheme.colorScheme.background
                },
            onSurface =
                if (content.uiState.isLiveStream) {
                    Color.White
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
            primary =
                if (content.uiState.isLiveStream) {
                    RadioLiveAccentRed
                } else {
                    MaterialTheme.colorScheme.primary
                },
            onPrimary =
                if (content.uiState.isLiveStream) {
                    Color.White
                } else {
                    MaterialTheme.colorScheme.onPrimary
                },
        )

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val metrics =
            computePlayerSheetMorphMetrics(
                fraction = sheetState.fraction,
                input =
                    PlayerSheetLayoutInput(
                        viewportWidth = maxWidth,
                        viewportHeight = maxHeight,
                        collapsedBottomInset = content.collapsedBottomInset,
                        collapsedStartInset = content.collapsedStartInset,
                        statusBarTopInset = statusBarTop,
                        isPlaybackActive = content.uiState.isPlaybackActive,
                        dockProgress = content.dockProgress,
                        systemBottomInset = systemBottomInset,
                        expandedArtworkRect = morphBridge.expandedArtworkRect,
                        expandedPlayRect = morphBridge.expandedPlayRect,
                        isLiveStream = content.uiState.isLiveStream,
                    ),
            )
        morphBridge.isHidingSharedElements = metrics.isMorphing
        val dragConfig =
            PlayerSheetDragConfig(
                totalTravelPx =
                    with(density) {
                        (maxHeight - content.collapsedBottomInset - MiniPlayerCapsuleHeight)
                            .coerceAtLeast(1.dp)
                            .toPx()
                    },
                flingThresholdPx = with(density) { SheetFlingVelocityThreshold.toPx() },
                horizontalSwipeThresholdPx = with(density) { SheetHorizontalSwipeThreshold.toPx() },
            )

        if (metrics.backdropAlpha > 0f) {
            Box(
                modifier =
                    Modifier.fillMaxSize()
                        .background(Color.Black.copy(alpha = metrics.backdropAlpha)),
            )
        }

        ExpandablePlayerSurface(
            metrics = metrics,
            sheetState = sheetState,
            content = content,
            expandedColors = expandedColors,
            dragConfig = dragConfig,
            actions = actions,
            expandedContent = { expandedContent(morphBridge) },
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

@Composable
private fun ExpandablePlayerSurface(
    metrics: PlayerSheetMorphMetrics,
    sheetState: ExpandablePlayerSheetState,
    content: PlayerSheetContentData,
    expandedColors: PlayerSheetExpandedColors,
    dragConfig: PlayerSheetDragConfig,
    actions: PlayerSheetActions,
    expandedContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val containerColor =
        lerp(content.miniPalette.container, expandedColors.surface, metrics.fraction)
    val borderColor =
        content.miniPalette.border
            ?.takeIf { metrics.borderAlpha > 0.01f }
            ?.copy(alpha = metrics.borderAlpha.coerceIn(0f, 1f))
    val dockedDividerAlpha = content.dockProgress * (1f - metrics.fraction)
    val elevation = lerp(SheetCollapsedElevation, 0.dp, metrics.fraction)
    val miniDriftPx = with(LocalDensity.current) { MiniFadeDrift.toPx() }
    var surfaceWindowTopY by remember { mutableFloatStateOf(0f) }

    Surface(
        shape =
            RoundedCornerShape(
                topStart = metrics.topCornerRadius,
                topEnd = metrics.topCornerRadius,
                bottomStart = metrics.bottomCornerRadius,
                bottomEnd = metrics.bottomCornerRadius,
            ),
        color = containerColor,
        border = borderColor?.let { BorderStroke(SheetCollapsedBorderWidth, it) },
        shadowElevation = elevation,
        modifier =
            modifier
                .fillMaxWidth()
                .padding(
                    start = metrics.startInset,
                    end = metrics.endInset,
                    bottom = metrics.bottomOffset,
                )
                .height(metrics.sheetHeight)
                .onPlaced { coords -> surfaceWindowTopY = coords.positionInWindow().y }
                .playerSheetGesture(
                    sheetState = sheetState,
                    dragConfig = dragConfig,
                    actions = actions,
                    windowTopYProvider = { surfaceWindowTopY },
                ),
    ) {
        Box(modifier = Modifier.fillMaxSize().clipToBounds()) {
            if (dockedDividerAlpha > 0.01f && content.miniPalette.border != null) {
                HorizontalDivider(
                    color = content.miniPalette.border.copy(alpha = dockedDividerAlpha),
                    thickness = 0.75.dp,
                    modifier = Modifier.align(Alignment.TopCenter),
                )
            }
            if (metrics.fraction > EXPANDED_RENDER_THRESHOLD) {
                Box(
                    modifier =
                        Modifier.align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .wrapContentHeight(align = Alignment.Top, unbounded = true)
                            .height(metrics.expandedViewportHeight)
                            .graphicsLayer { alpha = metrics.expandedContentAlpha },
                ) {
                    expandedContent()
                }
            }

            if (metrics.miniContentAlpha > 0f) {
                Box(
                    modifier =
                        Modifier.align(Alignment.TopCenter).fillMaxWidth().graphicsLayer {
                            alpha = metrics.miniContentAlpha
                            translationY = -(1f - metrics.miniContentAlpha) * miniDriftPx
                        },
                ) {
                    EmbeddedMiniPlayerBar(
                        state = content.uiState,
                        palette = content.miniPalette,
                        transitionDirection = content.miniSwipeDirection,
                        isHidingSharedElements = metrics.isMorphing,
                        onTogglePlayPause = actions.onTogglePlayPause,
                        onOpenNowPlaying = sheetState::expand,
                    )
                }
            }

            if (metrics.isMorphing) {
                SharedPlayerMorphLayer(
                    metrics = metrics,
                    content = content,
                    expandedColors = expandedColors,
                )
            }
        }
    }
}

/**
 * Persistent sheet gesture modifier using window-space Y coordinates so expanding/collapsing the
 * sheet never introduces a local-coordinate feedback loop or cancels an in-flight drag.
 */
@Composable
private fun Modifier.playerSheetGesture(
    sheetState: ExpandablePlayerSheetState,
    dragConfig: PlayerSheetDragConfig,
    actions: PlayerSheetActions,
    windowTopYProvider: () -> Float,
): Modifier {
    val latestDragConfig by rememberUpdatedState(dragConfig)
    val latestActions by rememberUpdatedState(actions)
    return this.pointerInput(sheetState) {
        detectPlayerSheetGestures(
            sheetState = sheetState,
            dragConfigProvider = { latestDragConfig },
            actionsProvider = { latestActions },
            windowTopYProvider = windowTopYProvider,
        )
    }
}

private class SheetGestureTracker(
    val isCollapsedAtStart: Boolean,
    var lastX: Float,
    var lastWindowY: Float,
) {
    var totalX: Float = 0f
    var totalY: Float = 0f
    var axis: Int = GESTURE_AXIS_NONE

    fun onMove(
        x: Float,
        windowY: Float,
        touchSlop: Float,
        sheetState: ExpandablePlayerSheetState,
        totalTravelPx: Float,
    ): Boolean {
        val dx = x - lastX
        val dy = windowY - lastWindowY
        lastX = x
        lastWindowY = windowY
        totalX += dx
        totalY += dy
        return when (axis) {
            GESTURE_AXIS_HORIZONTAL -> {
                true
            }
            GESTURE_AXIS_VERTICAL -> {
                sheetState.dragBy(dy, totalTravelPx)
                true
            }
            else -> {
                resolveAxisAndDispatch(touchSlop, sheetState, totalTravelPx)
            }
        }
    }

    private fun resolveAxisAndDispatch(
        touchSlop: Float,
        sheetState: ExpandablePlayerSheetState,
        totalTravelPx: Float,
    ): Boolean {
        val absX = abs(totalX)
        val absY = abs(totalY)
        if (absX <= touchSlop && absY <= touchSlop) return false
        val isVerticalExpand = isCollapsedAtStart && absY > absX && totalY < 0f
        val isVerticalCollapse = !isCollapsedAtStart && absY > absX && totalY > 0f
        val isMiniHorizontalSwipe = isCollapsedAtStart && absX >= absY
        return when {
            isVerticalExpand || isVerticalCollapse -> {
                axis = GESTURE_AXIS_VERTICAL
                sheetState.startDrag()
                sheetState.dragBy(totalY, totalTravelPx)
                true
            }
            isMiniHorizontalSwipe -> {
                axis = GESTURE_AXIS_HORIZONTAL
                true
            }
            else -> {
                false
            }
        }
    }
}

private suspend fun PointerInputScope.detectPlayerSheetGestures(
    sheetState: ExpandablePlayerSheetState,
    dragConfigProvider: () -> PlayerSheetDragConfig,
    actionsProvider: () -> PlayerSheetActions,
    windowTopYProvider: () -> Float,
) {
    val touchSlop = viewConfiguration.touchSlop
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        val startWindowY = windowTopYProvider() + down.position.y
        val velocityTracker = VelocityTracker()
        velocityTracker.addPosition(down.uptimeMillis, Offset(down.position.x, startWindowY))
        val tracker =
            SheetGestureTracker(
                isCollapsedAtStart = sheetState.isCollapsed,
                lastX = down.position.x,
                lastWindowY = startWindowY,
            )
        var isTracking = true
        while (isTracking) {
            val event = awaitPointerEvent()
            val change = event.changes.firstOrNull { pointer -> pointer.id == down.id }
            if (change == null || !change.pressed) {
                finishPlayerSheetGesture(
                    tracker = tracker,
                    velocityY = velocityTracker.calculateVelocity().y,
                    sheetState = sheetState,
                    dragConfig = dragConfigProvider(),
                    actions = actionsProvider(),
                )
                isTracking = false
            } else if (change.isConsumed && tracker.axis == GESTURE_AXIS_NONE) {
                isTracking = false
            } else {
                val windowY = windowTopYProvider() + change.position.y
                velocityTracker.addPosition(change.uptimeMillis, Offset(change.position.x, windowY))
                val config = dragConfigProvider()
                val isGestureConsumed =
                    tracker.onMove(
                        x = change.position.x,
                        windowY = windowY,
                        touchSlop = touchSlop,
                        sheetState = sheetState,
                        totalTravelPx = config.totalTravelPx,
                    )
                if (isGestureConsumed) {
                    change.consume()
                }
            }
        }
    }
}

private fun finishPlayerSheetGesture(
    tracker: SheetGestureTracker,
    velocityY: Float,
    sheetState: ExpandablePlayerSheetState,
    dragConfig: PlayerSheetDragConfig,
    actions: PlayerSheetActions,
) {
    when (tracker.axis) {
        GESTURE_AXIS_VERTICAL -> {
            sheetState.finishDrag(velocityY, dragConfig.flingThresholdPx)
        }
        GESTURE_AXIS_HORIZONTAL -> {
            when {
                tracker.totalX >= dragConfig.horizontalSwipeThresholdPx -> actions.onSkipPrevious()
                tracker.totalX <= -dragConfig.horizontalSwipeThresholdPx -> actions.onSkipNext()
            }
        }
    }
}

@Composable
private fun SharedPlayerMorphLayer(
    metrics: PlayerSheetMorphMetrics,
    content: PlayerSheetContentData,
    expandedColors: PlayerSheetExpandedColors,
    modifier: Modifier = Modifier,
) {
    val colorProgress =
        ((metrics.fraction - PLAY_COLOR_TRANSITION_START) /
                (PLAY_COLOR_TRANSITION_END - PLAY_COLOR_TRANSITION_START))
            .coerceIn(0f, 1f)
    val playButtonColor = lerp(content.miniPalette.accent, expandedColors.primary, colorProgress)
    val playIconColor = lerp(content.miniPalette.onAccent, expandedColors.onPrimary, colorProgress)

    Box(modifier = modifier.fillMaxSize()) {
        SharedMorphArtwork(
            metrics = metrics,
            content = content,
            expandedColors = expandedColors,
            accentColor = playButtonColor,
        )
        SharedMorphPlayButton(
            metrics = metrics,
            isPlaybackActive = content.uiState.isPlaybackActive,
            containerColor = playButtonColor,
            contentColor = playIconColor,
        )
    }
}

@Composable
private fun SharedMorphArtwork(
    metrics: PlayerSheetMorphMetrics,
    content: PlayerSheetContentData,
    expandedColors: PlayerSheetExpandedColors,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val track = content.currentTrack
    val uiState = content.uiState
    val collapsedDotsAmount by
        animateFloatAsState(
            targetValue =
                if (LocalArtworkDisplayStyle.current == ArtworkDisplayStyle.DOTS) 1f else 0f,
            animationSpec = tween(durationMillis = GLOBAL_DOTS_FADE_MS),
            label = "mini_player_global_dots",
        )
    val expandedDotsAmount = if (uiState.artworkMode == NowPlayingArtworkMode.DOTS) 1f else 0f
    val crossfadeProgress =
        ((metrics.fraction - DOTS_CROSSFADE_START) / (DOTS_CROSSFADE_END - DOTS_CROSSFADE_START))
            .coerceIn(0f, 1f)
    val dotsCrossfadeAlpha =
        collapsedDotsAmount + (expandedDotsAmount - collapsedDotsAmount) * crossfadeProgress
    val glyphAccentColor =
        content.coverGlyph.dominantColorArgb?.let(::Color) ?: expandedColors.primary
    val glyphContainerColor =
        lerp(
            MaterialTheme.colorScheme.surfaceContainerHigh,
            expandedColors.surface,
            metrics.fraction,
        )

    val artworkShape = RoundedCornerShape(metrics.sharedArtworkCornerRadius)
    val collapsedRingAlpha =
        (1f - metrics.fraction * MINI_DISC_RING_FADE_RATE).coerceIn(0f, 1f) *
            MINI_DISC_RING_MAX_ALPHA

    Box(
        modifier =
            modifier
                .offset(x = metrics.sharedArtworkX, y = metrics.sharedArtworkY)
                .size(metrics.sharedArtworkSize)
                .clip(artworkShape)
                .then(
                    if (collapsedRingAlpha > MINI_DISC_RING_EPSILON) {
                        Modifier.border(
                            width = 1.dp,
                            color = Color.White.copy(alpha = collapsedRingAlpha),
                            shape = artworkShape,
                        )
                    } else {
                        Modifier
                    },
                ),
    ) {
        if (uiState.isLiveStream) {
            MiniPlayerLeadingBadge(
                isLiveStream = true,
                title = track.title,
                artworkUri = track.artworkUri,
                accentColor = accentColor,
                modifier = Modifier.fillMaxSize(),
            )
            return@Box
        }
        if (dotsCrossfadeAlpha < 1f) {
            TimbreArtwork(
                artworkUri = track.artworkUri,
                contentDescription = null,
                glyphSeed = track.glyphSeed,
                displayStyleOverride = ArtworkDisplayStyle.COVER,
                modifier = Modifier.fillMaxSize(),
            )
        }
        if (dotsCrossfadeAlpha > 0f) {
            GlyphCanvas(
                pattern = content.coverGlyph,
                dotColor = expandedColors.onSurface,
                accentColor = glyphAccentColor,
                containerColor = glyphContainerColor,
                isCached = false,
                modifier = Modifier.fillMaxSize().graphicsLayer { alpha = dotsCrossfadeAlpha },
            )
        }
    }
}

@Composable
private fun SharedMorphPlayButton(
    metrics: PlayerSheetMorphMetrics,
    isPlaybackActive: Boolean,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
) {
    val iconSize = lerp(MiniPlayIconSize, ExpandedPlayIconSize, metrics.fraction)
    Surface(
        shape = RoundedCornerShape(metrics.sharedPlayCornerRadius),
        color = containerColor,
        contentColor = contentColor,
        modifier =
            modifier
                .offset(x = metrics.sharedPlayX, y = metrics.sharedPlayY)
                .size(width = metrics.sharedPlayWidth, height = metrics.sharedPlayHeight),
    ) {
        Box(contentAlignment = Alignment.Center) {
            PixelIcon(
                imageVector = if (isPlaybackActive) TimbreIcons.Pause else TimbreIcons.PlayFilled,
                contentDescription = null,
                modifier = Modifier.size(iconSize),
            )
        }
    }
}
