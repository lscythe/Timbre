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

package dev.lscythe.app.timbre.core.designsystem.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.window.core.layout.WindowSizeClass
import dev.lscythe.app.timbre.core.designsystem.motion.TimbreMotion
import kotlinx.collections.immutable.ImmutableList

private const val NAV_CHROME_FADE_RATE = 1.4f
private val NavIconSize = 24.dp
private val DefaultNavBarFallbackHeight = 80.dp

private data class ScaffoldChromeConfig(
    val isNavigationChromeVisible: Boolean,
    val isTopSafePaddingApplied: Boolean,
    val slideProgress: () -> Float,
    val isMiniPlayerVisible: Boolean,
)

@Composable
fun TimbreAdaptiveScaffold(
    destinations: ImmutableList<NavigationDestination>,
    modifier: Modifier = Modifier,
    showNavigationChrome: Boolean = true,
    applyTopSafePadding: Boolean = true,
    isPlayerOverlayVisible: Boolean = true,
    navigationChromeSlideProgress: () -> Float = { 0f },
    miniPlayerSlot: (@Composable () -> Unit)? = null,
    playerOverlay: (@Composable (collapsedBottomInset: Dp, collapsedStartInset: Dp) -> Unit)? =
        null,
    content: @Composable () -> Unit,
) {
    val windowSizeClass = currentWindowAdaptiveInfoV2().windowSizeClass
    val isNavigationRailVisible =
        windowSizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)
    val latestContent by rememberUpdatedState(content)
    // Keeps the last mini player on screen while it collapses after its slot is removed.
    val retainedMiniPlayer = remember {
        mutableStateOf(miniPlayerSlot)
    }
        .apply { if (miniPlayerSlot != null) value = miniPlayerSlot }
    val movableContent = remember { movableContentOf { latestContent() } }
    val movableMiniPlayer = remember {
        movableContentOf { retainedMiniPlayer.value?.invoke() }
    }
    var navBarHeightPx by remember { mutableIntStateOf(0) }
    var navRailWidthPx by remember { mutableIntStateOf(0) }
    val chromeConfig =
        ScaffoldChromeConfig(
            isNavigationChromeVisible = showNavigationChrome,
            isTopSafePaddingApplied = applyTopSafePadding,
            slideProgress = navigationChromeSlideProgress,
            isMiniPlayerVisible = miniPlayerSlot != null,
        )

    Box(modifier = modifier.fillMaxSize()) {
        if (isNavigationRailVisible) {
            RailScaffoldLayout(
                destinations = destinations,
                chrome = chromeConfig,
                miniPlayer = movableMiniPlayer,
                onRailWidthChange = { navRailWidthPx = it },
                content = movableContent,
            )
        } else {
            CompactScaffoldLayout(
                destinations = destinations,
                chrome = chromeConfig,
                miniPlayer = movableMiniPlayer,
                onNavBarHeightChange = { navBarHeightPx = it },
                content = movableContent,
            )
        }

        if (playerOverlay != null) {
            AnimatedVisibility(
                visible = isPlayerOverlayVisible,
                enter =
                    slideInVertically(chromeTween()) { height -> height / 2 } +
                        fadeIn(chromeTween()),
                exit =
                    slideOutVertically(chromeTween()) { height -> height / 2 } +
                        fadeOut(chromeTween()),
            ) {
                AdaptivePlayerOverlayHost(
                    isNavigationRailVisible = isNavigationRailVisible,
                    isNavigationChromeVisible = showNavigationChrome,
                    navBarHeightPx = navBarHeightPx,
                    navRailWidthPx = navRailWidthPx,
                    playerOverlay = playerOverlay,
                )
            }
        }
    }
}

@Composable
private fun AdaptivePlayerOverlayHost(
    isNavigationRailVisible: Boolean,
    isNavigationChromeVisible: Boolean,
    navBarHeightPx: Int,
    navRailWidthPx: Int,
    playerOverlay: @Composable (collapsedBottomInset: Dp, collapsedStartInset: Dp) -> Unit,
) {
    val density = LocalDensity.current
    val systemBottomPadding = WindowInsets.safeDrawing.asPaddingValues().calculateBottomPadding()
    val targetBottomInset =
        when {
            isNavigationRailVisible || !isNavigationChromeVisible -> {
                systemBottomPadding
            }
            navBarHeightPx == 0 -> {
                DefaultNavBarFallbackHeight + systemBottomPadding
            }
            else -> {
                with(density) { navBarHeightPx.toDp() }
            }
        }
    val bottomInset by
        animateDpAsState(targetValue = targetBottomInset, animationSpec = chromeTween())
    val targetStartInset =
        if (isNavigationRailVisible && isNavigationChromeVisible) {
            with(density) { navRailWidthPx.toDp() }
        } else {
            0.dp
        }
    val startInset by
        animateDpAsState(targetValue = targetStartInset, animationSpec = chromeTween())
    playerOverlay(bottomInset, startInset)
}

@Composable
private fun RailScaffoldLayout(
    destinations: ImmutableList<NavigationDestination>,
    chrome: ScaffoldChromeConfig,
    miniPlayer: @Composable () -> Unit,
    onRailWidthChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val safePadding =
        safeDrawingPadding(
            isApplied = chrome.isNavigationChromeVisible || chrome.isMiniPlayerVisible,
            includeTop = chrome.isTopSafePaddingApplied,
        )
    Surface(modifier = modifier.fillMaxSize()) {
        Row(modifier = Modifier.fillMaxSize().padding(safePadding)) {
            AnimatedVisibility(
                visible = chrome.isNavigationChromeVisible,
                enter = expandHorizontally(animationSpec = chromeTween()),
                exit = shrinkHorizontally(animationSpec = chromeTween()),
            ) {
                TimbreNavigationRail(
                    destinations = destinations,
                    modifier =
                        Modifier.fillMaxHeight()
                            .onSizeChanged { size -> onRailWidthChange(size.width) }
                            .graphicsLayer {
                                val fraction = chrome.slideProgress().coerceIn(0f, 1f)
                                translationX = -size.width * fraction
                                alpha = (1f - fraction * NAV_CHROME_FADE_RATE).coerceIn(0f, 1f)
                            },
                )
            }
            Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                Box(modifier = Modifier.weight(1f).fillMaxSize()) { content() }
                VerticalChromeVisibility(isVisible = chrome.isMiniPlayerVisible) { miniPlayer() }
            }
        }
    }
}

@Composable
private fun CompactScaffoldLayout(
    destinations: ImmutableList<NavigationDestination>,
    chrome: ScaffoldChromeConfig,
    miniPlayer: @Composable () -> Unit,
    onNavBarHeightChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val safePadding =
        safeDrawingPadding(
            isApplied = chrome.isNavigationChromeVisible || chrome.isMiniPlayerVisible,
            includeTop = chrome.isTopSafePaddingApplied,
            includeBottom = false,
        )
    Surface(modifier = modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.fillMaxSize().padding(safePadding)) { content() }
            Column(modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
                AnimatedVisibility(
                    visible = chrome.isMiniPlayerVisible,
                    enter = slideInVertically(chromeTween()) { height -> height },
                    exit = slideOutVertically(chromeTween()) { height -> height },
                ) {
                    miniPlayer()
                }
                AnimatedVisibility(
                    visible = chrome.isNavigationChromeVisible,
                    enter =
                        slideInVertically(chromeTween()) { height -> height } +
                            fadeIn(chromeTween()),
                    exit =
                        slideOutVertically(chromeTween()) { height -> height } +
                            fadeOut(chromeTween()),
                ) {
                    TimbreNavigationBar(
                        destinations = destinations,
                        modifier =
                            Modifier.onSizeChanged { size -> onNavBarHeightChange(size.height) }
                                .graphicsLayer {
                                    val fraction = chrome.slideProgress().coerceIn(0f, 1f)
                                    translationY = size.height * fraction
                                    alpha = (1f - fraction * NAV_CHROME_FADE_RATE).coerceIn(0f, 1f)
                                },
                    )
                }
            }
        }
    }
}

private fun <T> chromeTween() =
    tween<T>(durationMillis = TimbreMotion.SHEET_TRANSITION_MS, easing = FastOutSlowInEasing)

@Composable
private fun VerticalChromeVisibility(
    isVisible: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    AnimatedVisibility(
        visible = isVisible,
        modifier = modifier,
        enter = expandVertically(animationSpec = chromeTween()),
        exit = shrinkVertically(animationSpec = chromeTween()),
    ) {
        content()
    }
}

@Composable
private fun safeDrawingPadding(
    isApplied: Boolean,
    includeTop: Boolean = true,
    includeBottom: Boolean = true,
): PaddingValues {
    val insets = WindowInsets.safeDrawing.asPaddingValues()
    val layoutDirection = LocalLayoutDirection.current
    val start by
        animateDpAsState(
            targetValue = if (isApplied) insets.calculateStartPadding(layoutDirection) else 0.dp,
            animationSpec = chromeTween(),
        )
    val top by
        animateDpAsState(
            targetValue = if (includeTop) insets.calculateTopPadding() else 0.dp,
            animationSpec = chromeTween(),
        )
    val end by
        animateDpAsState(
            targetValue = if (isApplied) insets.calculateEndPadding(layoutDirection) else 0.dp,
            animationSpec = chromeTween(),
        )
    val bottom by
        animateDpAsState(
            targetValue = if (isApplied && includeBottom) insets.calculateBottomPadding() else 0.dp,
            animationSpec = chromeTween(),
        )
    return PaddingValues(start = start, top = top, end = end, bottom = bottom)
}

@Composable
private fun TimbreNavigationRail(
    destinations: ImmutableList<NavigationDestination>,
    modifier: Modifier = Modifier,
) {
    val itemColors =
        NavigationRailItemDefaults.colors(
            selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
            selectedTextColor = MaterialTheme.colorScheme.onSurface,
            indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    NavigationRail(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        destinations.forEach { destination ->
            NavigationRailItem(
                selected = destination.isSelected,
                onClick = destination.onClick,
                icon = { DestinationIcon(destination = destination) },
                label = { DestinationLabel(destination = destination) },
                colors = itemColors,
            )
        }
    }
}

@Composable
private fun TimbreNavigationBar(
    destinations: ImmutableList<NavigationDestination>,
    modifier: Modifier = Modifier,
) {
    val itemColors =
        NavigationBarItemDefaults.colors(
            selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
            selectedTextColor = MaterialTheme.colorScheme.onSurface,
            indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    NavigationBar(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        destinations.forEach { destination ->
            NavigationBarItem(
                selected = destination.isSelected,
                onClick = destination.onClick,
                icon = { DestinationIcon(destination = destination) },
                label = { DestinationLabel(destination = destination) },
                colors = itemColors,
            )
        }
    }
}

@Composable
private fun DestinationIcon(
    destination: NavigationDestination,
    modifier: Modifier = Modifier,
) {
    val activeColor = MaterialTheme.colorScheme.onSecondaryContainer
    val inactiveColor = MaterialTheme.colorScheme.onSurfaceVariant
    val waveAccentColor = MaterialTheme.colorScheme.primary
    val waveColors =
        remember(activeColor, inactiveColor, waveAccentColor) {
            NavIconWaveColors(
                active = activeColor,
                inactive = inactiveColor,
                waveAccent = waveAccentColor,
            )
        }
    RadialWaveNavIcon(
        imageVector = destination.icon,
        isSelected = destination.isSelected,
        colors = waveColors,
        contentDescription = destination.label,
        modifier = modifier.size(NavIconSize),
    )
}

@Composable
private fun DestinationLabel(destination: NavigationDestination) {
    Text(
        text = destination.label,
        fontWeight = if (destination.isSelected) FontWeight.Bold else FontWeight.Normal,
    )
}
