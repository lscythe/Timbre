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

package dev.lscythe.app.timbre.core.designsystem

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import androidx.window.core.layout.WindowSizeClass
import kotlinx.collections.immutable.ImmutableList

private val NavIconSize = 24.dp

@Composable
fun TimbreAdaptiveScaffold(
    destinations: ImmutableList<NavigationDestination>,
    modifier: Modifier = Modifier,
    showNavigationChrome: Boolean = true,
    miniPlayerSlot: (@Composable () -> Unit)? = null,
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

    if (isNavigationRailVisible) {
        RailScaffoldLayout(
            destinations = destinations,
            showNavigationChrome = showNavigationChrome,
            isMiniPlayerVisible = miniPlayerSlot != null,
            miniPlayer = movableMiniPlayer,
            modifier = modifier,
            content = movableContent,
        )
    } else {
        CompactScaffoldLayout(
            destinations = destinations,
            showNavigationChrome = showNavigationChrome,
            isMiniPlayerVisible = miniPlayerSlot != null,
            miniPlayer = movableMiniPlayer,
            modifier = modifier,
            content = movableContent,
        )
    }
}

@Composable
private fun RailScaffoldLayout(
    destinations: ImmutableList<NavigationDestination>,
    showNavigationChrome: Boolean,
    isMiniPlayerVisible: Boolean,
    miniPlayer: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val safePadding =
        animatedSafeDrawingPadding(isApplied = showNavigationChrome || isMiniPlayerVisible)
    Surface(modifier = modifier.fillMaxSize()) {
        Row(modifier = Modifier.fillMaxSize().padding(safePadding)) {
            AnimatedVisibility(
                visible = showNavigationChrome,
                enter = expandHorizontally(animationSpec = chromeTween()),
                exit = shrinkHorizontally(animationSpec = chromeTween()),
            ) {
                TimbreNavigationRail(
                    destinations = destinations,
                    modifier = Modifier.fillMaxHeight(),
                )
            }
            Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                Box(modifier = Modifier.weight(1f).fillMaxSize()) { content() }
                VerticalChromeVisibility(isVisible = isMiniPlayerVisible) { miniPlayer() }
            }
        }
    }
}

@Composable
private fun CompactScaffoldLayout(
    destinations: ImmutableList<NavigationDestination>,
    showNavigationChrome: Boolean,
    isMiniPlayerVisible: Boolean,
    miniPlayer: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val safePadding =
        animatedSafeDrawingPadding(
            isApplied = showNavigationChrome || isMiniPlayerVisible,
            includeBottom = false,
        )
    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            Column {
                VerticalChromeVisibility(isVisible = isMiniPlayerVisible) { miniPlayer() }
                VerticalChromeVisibility(isVisible = showNavigationChrome) {
                    TimbreNavigationBar(destinations = destinations)
                }
            }
        },
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding).padding(safePadding)) {
            content()
        }
    }
}

private fun <T> chromeTween() = tween<T>(durationMillis = TimbreMotion.SHEET_TRANSITION_MS)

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
private fun animatedSafeDrawingPadding(
    isApplied: Boolean,
    includeBottom: Boolean = true,
): PaddingValues {
    val fraction by
        animateFloatAsState(targetValue = if (isApplied) 1f else 0f, animationSpec = chromeTween())
    val insets = WindowInsets.safeDrawing.asPaddingValues()
    val layoutDirection = LocalLayoutDirection.current
    return PaddingValues(
        start = insets.calculateStartPadding(layoutDirection) * fraction,
        top = insets.calculateTopPadding() * fraction,
        end = insets.calculateEndPadding(layoutDirection) * fraction,
        bottom = if (includeBottom) insets.calculateBottomPadding() * fraction else 0.dp,
    )
}

@Composable
private fun TimbreNavigationRail(
    destinations: ImmutableList<NavigationDestination>,
    modifier: Modifier = Modifier,
) {
    NavigationRail(modifier = modifier) {
        destinations.forEach { destination ->
            NavigationRailItem(
                selected = destination.isSelected,
                onClick = destination.onClick,
                icon = { DestinationIcon(destination = destination) },
                label = { Text(destination.label) },
            )
        }
    }
}

@Composable
private fun TimbreNavigationBar(
    destinations: ImmutableList<NavigationDestination>,
    modifier: Modifier = Modifier,
) {
    NavigationBar(modifier = modifier) {
        destinations.forEach { destination ->
            NavigationBarItem(
                selected = destination.isSelected,
                onClick = destination.onClick,
                icon = { DestinationIcon(destination = destination) },
                label = { Text(destination.label) },
            )
        }
    }
}

@Composable
private fun DestinationIcon(
    destination: NavigationDestination,
    modifier: Modifier = Modifier,
) {
    Icon(
        imageVector = destination.icon,
        contentDescription = destination.label,
        modifier = modifier.size(NavIconSize),
    )
}
