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

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.window.core.layout.WindowSizeClass
import kotlinx.collections.immutable.ImmutableList

private val NavIconSize = 24.dp

@Composable
fun TimbreAdaptiveScaffold(
    destinations: ImmutableList<NavigationDestination>,
    modifier: Modifier = Modifier,
    miniPlayerSlot: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val windowSizeClass = currentWindowAdaptiveInfoV2().windowSizeClass
    val isNavigationRailVisible =
        windowSizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)
    val latestContent by rememberUpdatedState(content)
    val latestMiniPlayer by rememberUpdatedState(miniPlayerSlot)
    val movableContent = remember { movableContentOf { latestContent() } }
    val movableMiniPlayer = remember { movableContentOf { latestMiniPlayer?.invoke() } }
    val activeMiniPlayer: (@Composable () -> Unit)? =
        if (miniPlayerSlot != null) movableMiniPlayer else null

    if (isNavigationRailVisible) {
        RailScaffoldLayout(
            destinations = destinations,
            miniPlayerSlot = activeMiniPlayer,
            modifier = modifier,
            content = movableContent,
        )
    } else {
        CompactScaffoldLayout(
            destinations = destinations,
            miniPlayerSlot = activeMiniPlayer,
            modifier = modifier,
            content = movableContent,
        )
    }
}

@Composable
private fun RailScaffoldLayout(
    destinations: ImmutableList<NavigationDestination>,
    miniPlayerSlot: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Surface(modifier = modifier.fillMaxSize()) {
        Row(modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            TimbreNavigationRail(destinations = destinations, modifier = Modifier.fillMaxHeight())
            Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                Box(modifier = Modifier.weight(1f).fillMaxSize()) { content() }
                miniPlayerSlot?.invoke()
            }
        }
    }
}

@Composable
private fun CompactScaffoldLayout(
    destinations: ImmutableList<NavigationDestination>,
    miniPlayerSlot: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            Column {
                miniPlayerSlot?.invoke()
                TimbreNavigationBar(destinations = destinations)
            }
        },
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) { content() }
    }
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
