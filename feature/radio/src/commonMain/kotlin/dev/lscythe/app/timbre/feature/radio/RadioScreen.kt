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

package dev.lscythe.app.timbre.feature.radio

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.designsystem.component.PixelIcon
import dev.lscythe.app.timbre.core.designsystem.theme.rememberDotoFontFamily
import dev.lscythe.app.timbre.core.designsystem.theme.rememberSpaceMonoFontFamily
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.radio_cd_back
import dev.lscythe.app.timbre.core.i18n.radio_footer_privacy
import dev.lscythe.app.timbre.core.i18n.radio_tab_for_you
import dev.lscythe.app.timbre.core.i18n.radio_tab_world
import dev.lscythe.app.timbre.core.i18n.radio_title
import dev.lscythe.app.timbre.core.resources.icons.ChevronLeft
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import dev.lscythe.app.timbre.domain.radio.RadioMode
import org.jetbrains.compose.resources.stringResource

internal val RadioCardRadius = 36.dp
private const val EXPAND_MS = 520
private val ExpandEasing = CubicBezierEasing(0.3f, 1.05f, 0.4f, 1f)
private val SidePadding = 16.dp
private val SectionGap = 12.dp
private val TopBarHeight = 48.dp
private val MapToolsInset = 66.dp
private val MapScrimHeight = 110.dp

@Composable
fun RadioScreen(
    uiState: RadioUiState,
    actions: RadioScreenActions,
    modifier: Modifier = Modifier,
) {
    val offAir = uiState.offAirState
    if (offAir != null) {
        RadioOffAirScreen(
            offAirState = offAir,
            onBack = actions.onDismissOffAir,
            onTryAgain = actions.onRetryOffAir,
            onListenNow = actions.onListenNowFromRecovery,
            onRandomStation = actions.onRandomStation,
            onSelectNearby = actions.onSelectNearbyStation,
            modifier = modifier.fillMaxSize(),
        )
    } else {
        RadioTunerContent(uiState = uiState, actions = actions, modifier = modifier)
    }
}

@Composable
private fun RadioTunerContent(
    uiState: RadioUiState,
    actions: RadioScreenActions,
    modifier: Modifier = Modifier,
) {
    val expansion by
        animateFloatAsState(
            targetValue = if (uiState.isMapFullscreen) 1f else 0f,
            animationSpec = tween(EXPAND_MS, easing = ExpandEasing),
            label = "mapExpansion",
        )
    var controlsHeightPx by remember { mutableIntStateOf(0) }
    val controlsHeight = with(LocalDensity.current) { controlsHeightPx.toDp() }
    val statusBarHeight = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val cardTop = statusBarHeight + SectionGap + TopBarHeight + SectionGap
    val cardBottom = controlsHeight + SectionGap

    BoxWithConstraints(
        modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
    ) {
        if (controlsHeightPx > 0 && maxHeight > cardTop + cardBottom) {
            RadioStage(
                uiState = uiState,
                actions = actions,
                expansion = expansion.coerceIn(0f, 1f),
                cardPadding =
                    PaddingValues(
                        start = SidePadding,
                        top = cardTop,
                        end = SidePadding,
                        bottom = cardBottom,
                    ),
                toolsInset = minOf(MapToolsInset, (maxHeight - cardTop - cardBottom) / 3),
            )
        }
        if (expansion < 1f) {
            RadioTopBar(
                mode = uiState.mode,
                onBack = actions.onBackClick,
                onModeChange = actions.onModeChange,
                modifier =
                    Modifier.blockTouchesToMapBehind()
                        .padding(
                            start = SidePadding,
                            top = statusBarHeight + SectionGap,
                            end = SidePadding,
                        )
                        .alpha((1f - expansion).coerceIn(0f, 1f)),
            )
        }
        RadioControls(
            uiState = uiState,
            actions = actions,
            modifier =
                Modifier.align(Alignment.BottomCenter).onSizeChanged { size ->
                    controlsHeightPx = size.height
                },
        )
    }
}

@Composable
private fun RadioStage(
    uiState: RadioUiState,
    actions: RadioScreenActions,
    expansion: Float,
    cardPadding: PaddingValues,
    toolsInset: Dp,
) {
    val statusBarHeight = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val overlayTop = lerp(cardPadding.calculateTopPadding(), statusBarHeight, expansion)
    val overlaySide = lerp(SidePadding, 0.dp, expansion)
    val bottom = cardPadding.calculateBottomPadding()
    Box(modifier = Modifier.fillMaxSize()) {
        RadioGlobe(
            cities = uiState.cities,
            selectedCity = uiState.selectedCity,
            homeCity =
                remember(uiState.cities, uiState.homeCityId) {
                    uiState.cities.firstOrNull { it.id == uiState.homeCityId }
                },
            onSelectCity = actions.onSelectCity,
            contentPadding =
                PaddingValues(
                    start = overlaySide,
                    top = overlayTop + toolsInset,
                    end = overlaySide,
                    bottom = bottom + toolsInset,
                ),
            modifier = Modifier.fillMaxSize(),
        )
        MapScrims(top = overlayTop, bottom = bottom)
        MapFrame(cardPadding = cardPadding, expansion = expansion)
        RadioWorldMapOverlay(
            uiState = uiState,
            actions = actions,
            modifier =
                Modifier.padding(
                    start = overlaySide,
                    top = overlayTop,
                    end = overlaySide,
                    bottom = bottom,
                ),
        )
        AnimatedVisibility(
            visible = uiState.mode == RadioMode.FOR_YOU,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(150)),
            modifier = Modifier.fillMaxSize().padding(cardPadding),
        ) {
            RadioForYouDialCard(
                stations = uiState.stations,
                selectedIndex = uiState.selectedStationIndex,
                onSelectStation = actions.onSelectStationIndex,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun MapScrims(top: Dp, bottom: Dp) {
    val solid = RadioColors.DarkCanvas.copy(alpha = 0.85f)
    val clear = RadioColors.DarkCanvas.copy(alpha = 0f)
    Canvas(modifier = Modifier.fillMaxSize()) {
        val topEdge = top.toPx()
        val bottomEdge = size.height - bottom.toPx()
        val fade = MapScrimHeight.toPx()
        drawRect(
            brush =
                Brush.verticalGradient(
                    listOf(solid, clear),
                    startY = topEdge,
                    endY = topEdge + fade,
                ),
            size = Size(size.width, topEdge + fade),
        )
        drawRect(
            brush =
                Brush.verticalGradient(
                    listOf(clear, solid),
                    startY = bottomEdge - fade,
                    endY = bottomEdge,
                ),
            topLeft = Offset(0f, bottomEdge - fade),
        )
    }
}

@Composable
private fun MapFrame(cardPadding: PaddingValues, expansion: Float) {
    val pageColor = MaterialTheme.colorScheme.background
    Canvas(modifier = Modifier.fillMaxSize()) {
        val inset = 1f - expansion
        val window =
            Rect(
                left = SidePadding.toPx() * inset,
                top = cardPadding.calculateTopPadding().toPx() * inset,
                right = size.width - SidePadding.toPx() * inset,
                bottom = size.height - cardPadding.calculateBottomPadding().toPx() * inset,
            )
        val frame =
            Path().apply {
                fillType = PathFillType.EvenOdd
                addRect(Rect(0f, 0f, size.width, size.height))
                addRoundRect(RoundRect(window, CornerRadius(RadioCardRadius.toPx() * inset)))
            }
        drawPath(frame, pageColor)
    }
}

private fun Modifier.blockTouchesToMapBehind(): Modifier = pointerInput(Unit) {}

@Composable
private fun RadioControls(
    uiState: RadioUiState,
    actions: RadioScreenActions,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .blockTouchesToMapBehind()
                .navigationBarsPadding()
                .padding(start = SidePadding, end = SidePadding, bottom = SectionGap),
        verticalArrangement = Arrangement.spacedBy(SectionGap),
    ) {
        RadioFmTunerStrip(
            stations = uiState.stations,
            selectedIndex = uiState.selectedStationIndex,
            onSelectStation = actions.onSelectStationIndex,
        )
        RadioStationCard(uiState = uiState, actions = actions)
        Text(
            text = stringResource(I18nRes.string.radio_footer_privacy),
            fontFamily = rememberSpaceMonoFontFamily(),
            fontSize = 10.sp,
            letterSpacing = 1.sp,
            color =
                if (uiState.isMapFullscreen) {
                    RadioColors.OnDarkSecondary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun RadioTopBar(
    mode: RadioMode,
    onBack: () -> Unit,
    onModeChange: (RadioMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().height(TopBarHeight),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier =
                Modifier.size(TopBarHeight)
                    .clip(CircleShape)
                    .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                    .clickable(role = Role.Button, onClick = onBack),
            contentAlignment = Alignment.Center,
        ) {
            PixelIcon(
                imageVector = TimbreIcons.ChevronLeft,
                contentDescription = stringResource(I18nRes.string.radio_cd_back),
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(20.dp),
            )
        }
        Text(
            text = stringResource(I18nRes.string.radio_title),
            fontFamily = rememberDotoFontFamily(),
            fontWeight = FontWeight.Bold,
            fontSize = 24.sp,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            modifier = Modifier.weight(1f),
        )
        RadioModeSwitcher(mode = mode, onModeChange = onModeChange)
    }
}

@Composable
private fun RadioModeSwitcher(mode: RadioMode, onModeChange: (RadioMode) -> Unit) {
    Row(
        modifier = Modifier.width(196.dp).height(44.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        ModeSegment(
            label = stringResource(I18nRes.string.radio_tab_world),
            isSelected = mode == RadioMode.WORLD,
            unselectedShape = RoundedCornerShape(22.dp, 6.dp, 6.dp, 22.dp),
            onClick = { onModeChange(RadioMode.WORLD) },
            modifier = Modifier.weight(1f),
        )
        ModeSegment(
            label = stringResource(I18nRes.string.radio_tab_for_you),
            isSelected = mode == RadioMode.FOR_YOU,
            unselectedShape = RoundedCornerShape(6.dp, 22.dp, 22.dp, 6.dp),
            onClick = { onModeChange(RadioMode.FOR_YOU) },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun ModeSegment(
    label: String,
    isSelected: Boolean,
    unselectedShape: RoundedCornerShape,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    Box(
        modifier =
            modifier
                .fillMaxHeight()
                .clip(if (isSelected) CircleShape else unselectedShape)
                .background(
                    if (isSelected) {
                        colorScheme.secondaryContainer
                    } else {
                        colorScheme.surfaceContainerHigh
                    },
                )
                .selectable(selected = isSelected, role = Role.Tab, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            fontFamily = rememberSpaceMonoFontFamily(),
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            letterSpacing = 1.sp,
            color = if (isSelected) colorScheme.onSecondaryContainer else colorScheme.onBackground,
        )
    }
}
