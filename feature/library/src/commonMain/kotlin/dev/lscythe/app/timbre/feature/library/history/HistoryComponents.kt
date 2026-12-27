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

package dev.lscythe.app.timbre.feature.library.history

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.designsystem.component.PixelIcon
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.common_cd_clear_search
import dev.lscythe.app.timbre.core.i18n.history_action_play_all
import dev.lscythe.app.timbre.core.i18n.history_action_shuffle
import dev.lscythe.app.timbre.core.i18n.history_cd_back
import dev.lscythe.app.timbre.core.i18n.history_cd_clear
import dev.lscythe.app.timbre.core.i18n.history_cd_close_search
import dev.lscythe.app.timbre.core.i18n.history_cd_search
import dev.lscythe.app.timbre.core.i18n.history_entry_count_upper
import dev.lscythe.app.timbre.core.i18n.history_eyebrow
import dev.lscythe.app.timbre.core.i18n.history_search_placeholder
import dev.lscythe.app.timbre.core.i18n.history_title
import dev.lscythe.app.timbre.core.resources.icons.ChevronLeft
import dev.lscythe.app.timbre.core.resources.icons.Clock
import dev.lscythe.app.timbre.core.resources.icons.Close
import dev.lscythe.app.timbre.core.resources.icons.PlayFilled
import dev.lscythe.app.timbre.core.resources.icons.Search
import dev.lscythe.app.timbre.core.resources.icons.Shuffle
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import dev.lscythe.app.timbre.core.resources.icons.Trash
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.yield
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private const val TOP_BAR_FADE_MS = 180
private const val SEARCH_EXPAND_MS = 260
private const val SEARCH_COLLAPSE_MS = 220
private const val SEARCH_FADE_IN_MS = 160
private const val SEARCH_FADE_OUT_MS = 120
private val TopBarButtonSize = 44.dp
private val TopBarIconSize = 20.dp
private val BannerBadgeSize = 64.dp
private val ActionPillHeight = 48.dp

@Composable
internal fun HistoryTopBar(
    isSearchOpen: Boolean,
    showTitle: Boolean,
    query: String,
    canClear: Boolean,
    onNavigateBack: () -> Unit,
    onQueryChange: (String) -> Unit,
    onOpenSearch: () -> Unit,
    onCloseSearch: () -> Unit,
    onClearClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
        Row(
            modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            HistoryCircleIconButton(
                icon = TimbreIcons.ChevronLeft,
                contentDescription = stringResource(I18nRes.string.history_cd_back),
                onClick = onNavigateBack,
            )
            HistoryTopBarCenter(
                isSearchOpen = isSearchOpen,
                showTitle = showTitle,
                query = query,
                onQueryChange = onQueryChange,
                modifier = Modifier.weight(1f),
            )
            HistoryTopBarTrailingActions(
                isSearchOpen = isSearchOpen,
                canClear = canClear,
                onOpenSearch = onOpenSearch,
                onCloseSearch = onCloseSearch,
                onClearClick = onClearClick,
            )
        }
    }
}

@Composable
private fun HistoryTopBarCenter(
    isSearchOpen: Boolean,
    showTitle: Boolean,
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.height(TopBarButtonSize), contentAlignment = Alignment.CenterEnd) {
        Crossfade(
            targetState = showTitle && !isSearchOpen,
            animationSpec = tween(TOP_BAR_FADE_MS),
            label = "history_top_bar_title",
            modifier = Modifier.fillMaxWidth(),
        ) { isTitleVisible ->
            if (isTitleVisible) {
                HistoryTopBarTitle()
            } else {
                Spacer(modifier = Modifier.fillMaxWidth())
            }
        }
        AnimatedVisibility(
            visible = isSearchOpen,
            enter =
                expandHorizontally(
                    expandFrom = Alignment.End,
                    animationSpec =
                        tween(durationMillis = SEARCH_EXPAND_MS, easing = FastOutSlowInEasing),
                ) + fadeIn(tween(SEARCH_FADE_IN_MS)),
            exit =
                shrinkHorizontally(
                    shrinkTowards = Alignment.End,
                    animationSpec =
                        tween(durationMillis = SEARCH_COLLAPSE_MS, easing = FastOutSlowInEasing),
                ) + fadeOut(tween(SEARCH_FADE_OUT_MS)),
        ) {
            HistorySearchField(query = query, onQueryChange = onQueryChange)
        }
    }
}

@Composable
private fun HistoryTopBarTrailingActions(
    isSearchOpen: Boolean,
    canClear: Boolean,
    onOpenSearch: () -> Unit,
    onCloseSearch: () -> Unit,
    onClearClick: () -> Unit,
) {
    if (canClear && !isSearchOpen) {
        HistoryCircleIconButton(
            icon = TimbreIcons.Trash,
            contentDescription = stringResource(I18nRes.string.history_cd_clear),
            onClick = onClearClick,
        )
    }
    HistoryCircleIconButton(
        icon = if (isSearchOpen) TimbreIcons.Close else TimbreIcons.Search,
        contentDescription =
            stringResource(
                if (isSearchOpen) {
                    I18nRes.string.history_cd_close_search
                } else {
                    I18nRes.string.history_cd_search
                },
            ),
        onClick = if (isSearchOpen) onCloseSearch else onOpenSearch,
    )
}

@Composable
private fun HistoryTopBarTitle() {
    Column(
        modifier = Modifier.padding(horizontal = 4.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = stringResource(I18nRes.string.history_eyebrow),
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
        Text(
            text = stringResource(I18nRes.string.history_title),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun HistorySearchField(
    query: String,
    onQueryChange: (String) -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val textFieldState = rememberTextFieldState(initialText = query)
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val latestOnQueryChange by rememberUpdatedState(onQueryChange)
    val focusRequester = remember { FocusRequester() }

    SideEffect {
        if (!isFocused && textFieldState.text.toString() != query) {
            textFieldState.setTextAndPlaceCursorAtEnd(query)
        }
    }
    LaunchedEffect(textFieldState) {
        snapshotFlow { textFieldState.text.toString() }
            .drop(1)
            .collect { value -> latestOnQueryChange(value) }
    }
    LaunchedEffect(Unit) {
        yield()
        runCatching { focusRequester.requestFocus() }
    }

    Surface(
        shape = CircleShape,
        color = colorScheme.surface,
        border = BorderStroke(1.25.dp, colorScheme.onSurface.copy(alpha = 0.72f)),
        modifier = Modifier.fillMaxWidth().height(TopBarButtonSize),
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (textFieldState.text.isEmpty()) {
                    Text(
                        text = stringResource(I18nRes.string.history_search_placeholder),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    state = textFieldState,
                    lineLimits = TextFieldLineLimits.SingleLine,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    textStyle =
                        MaterialTheme.typography.bodyMedium.copy(color = colorScheme.onSurface),
                    interactionSource = interactionSource,
                    cursorBrush = SolidColor(colorScheme.primary),
                    modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                )
            }
            if (textFieldState.text.isNotEmpty()) {
                PixelIcon(
                    imageVector = TimbreIcons.Close,
                    contentDescription = stringResource(I18nRes.string.common_cd_clear_search),
                    tint = colorScheme.onSurfaceVariant,
                    modifier =
                        Modifier.size(16.dp).clip(CircleShape).clickable(role = Role.Button) {
                            textFieldState.clearText()
                            latestOnQueryChange("")
                        },
                )
            }
        }
    }
}

@Composable
private fun HistoryCircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.size(TopBarButtonSize),
    ) {
        Box(contentAlignment = Alignment.Center) {
            PixelIcon(
                imageVector = icon,
                contentDescription = contentDescription,
                modifier = Modifier.size(TopBarIconSize),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun HistoryBanner(
    totalPlayCount: Int,
    modifier: Modifier = Modifier,
) {
    val badgeShape = MaterialShapes.Sunny.toShape()
    val metaLabel =
        pluralStringResource(
            I18nRes.plurals.history_entry_count_upper,
            totalPlayCount,
            totalPlayCount,
        )
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(
            modifier =
                Modifier.size(BannerBadgeSize)
                    .clip(badgeShape)
                    .background(MaterialTheme.colorScheme.onSurface),
            contentAlignment = Alignment.Center,
        ) {
            PixelIcon(
                imageVector = TimbreIcons.Clock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.surface,
                modifier = Modifier.size(26.dp),
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = stringResource(I18nRes.string.history_eyebrow),
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.3.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
            Text(
                text = stringResource(I18nRes.string.history_title),
                style = MaterialTheme.typography.displaySmall.copy(fontSize = 24.sp),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
            Text(
                text = metaLabel,
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
internal fun HistoryActionRow(
    onPlayAll: () -> Unit,
    onShuffleAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            onClick = onPlayAll,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
            contentColor = Color.White,
            modifier = Modifier.weight(1f).height(ActionPillHeight),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            ) {
                PixelIcon(
                    imageVector = TimbreIcons.PlayFilled,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = stringResource(I18nRes.string.history_action_play_all),
                    style =
                        MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                        ),
                )
            }
        }
        Surface(
            onClick = onShuffleAll,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f).height(ActionPillHeight),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            ) {
                PixelIcon(
                    imageVector = TimbreIcons.Shuffle,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp),
                )
                Text(
                    text = stringResource(I18nRes.string.history_action_shuffle),
                    style =
                        MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                        ),
                )
            }
        }
    }
}
