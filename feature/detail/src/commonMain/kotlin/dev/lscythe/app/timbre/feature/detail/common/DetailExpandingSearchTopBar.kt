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

package dev.lscythe.app.timbre.feature.detail.common

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.lscythe.app.timbre.core.designsystem.component.PixelIcon
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.common_action_back
import dev.lscythe.app.timbre.core.i18n.common_cd_clear_search
import dev.lscythe.app.timbre.core.i18n.detail_cd_close_search
import dev.lscythe.app.timbre.core.i18n.detail_cd_search
import dev.lscythe.app.timbre.core.resources.icons.ChevronLeft
import dev.lscythe.app.timbre.core.resources.icons.Close
import dev.lscythe.app.timbre.core.resources.icons.Search
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.yield
import org.jetbrains.compose.resources.stringResource

private const val SEARCH_EXPAND_MS = 320
private const val SEARCH_COLLAPSE_MS = 260
private const val SEARCH_FADE_IN_MS = 180
private const val SEARCH_FADE_OUT_MS = 140
private const val BASE_FADE_RATE = 1.6f
private const val VISIBILITY_EPSILON = 0.01f
private val SearchTopBarButtonSize = 42.dp
private val SearchTopBarGap = 10.dp
private val SearchPillHeight = 44.dp
private val SearchBackOpticalOffsetX = (-1).dp
private val DarkHeroBorderColor = Color(0x3DFFFFFF)

@Composable
internal fun DetailExpandingSearchTopBarRow(
    isSearchOpen: Boolean,
    query: String,
    placeholder: String,
    onQueryChange: (String) -> Unit,
    onOpenSearch: () -> Unit,
    onCloseSearch: () -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    isOnDarkHero: Boolean = false,
    showSearchButton: Boolean = true,
    searchButtonAlpha: Float = 1f,
    centerContent: @Composable () -> Unit = {},
) {
    val searchProgress by
        animateFloatAsState(
            targetValue = if (isSearchOpen) 1f else 0f,
            animationSpec = tween(durationMillis = SEARCH_EXPAND_MS, easing = FastOutSlowInEasing),
            label = "detail_search_expand_progress",
        )
    val baseAlpha = (1f - searchProgress * BASE_FADE_RATE).coerceIn(0f, 1f)
    val isDarkHeroStyle = isOnDarkHero && !isSearchOpen

    Box(modifier = modifier.fillMaxWidth().height(SearchPillHeight)) {
        if (baseAlpha > VISIBILITY_EPSILON) {
            Row(
                modifier = Modifier.fillMaxSize().graphicsLayer { alpha = baseAlpha },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(SearchTopBarGap),
            ) {
                SearchTopBarCircleButton(
                    icon = TimbreIcons.ChevronLeft,
                    contentDescription = stringResource(I18nRes.string.common_action_back),
                    isOnDarkHero = isDarkHeroStyle,
                    iconOffsetX = SearchBackOpticalOffsetX,
                    onClick = onNavigateBack,
                )
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    centerContent()
                }
                Spacer(modifier = Modifier.width(SearchTopBarButtonSize))
            }
        }

        ExpandingSearchOverlayPill(
            isSearchOpen = isSearchOpen,
            query = query,
            placeholder = placeholder,
            onQueryChange = onQueryChange,
            modifier =
                Modifier.fillMaxWidth()
                    .padding(end = SearchTopBarButtonSize + SearchTopBarGap)
                    .align(Alignment.CenterEnd),
        )

        ExpandingSearchTrailingButton(
            isSearchOpen = isSearchOpen,
            showSearchButton = showSearchButton,
            searchButtonAlpha = searchButtonAlpha,
            isOnDarkHero = isDarkHeroStyle,
            onOpenSearch = onOpenSearch,
            onCloseSearch = onCloseSearch,
            modifier = Modifier.align(Alignment.CenterEnd),
        )
    }
}

@Composable
private fun ExpandingSearchOverlayPill(
    isSearchOpen: Boolean,
    query: String,
    placeholder: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.height(SearchPillHeight), contentAlignment = Alignment.CenterEnd) {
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
            ExpandingSearchInputPill(
                query = query,
                placeholder = placeholder,
                onQueryChange = onQueryChange,
            )
        }
    }
}

@Composable
private fun ExpandingSearchTrailingButton(
    isSearchOpen: Boolean,
    showSearchButton: Boolean,
    searchButtonAlpha: Float,
    isOnDarkHero: Boolean,
    onOpenSearch: () -> Unit,
    onCloseSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val effectiveAlpha = if (isSearchOpen) 1f else searchButtonAlpha
    val isVisible = (showSearchButton || isSearchOpen) && effectiveAlpha > VISIBILITY_EPSILON
    if (!isVisible) return

    Crossfade(
        targetState = isSearchOpen,
        animationSpec = tween(SEARCH_FADE_IN_MS),
        label = "detail_search_button_icon",
        modifier = modifier.graphicsLayer { alpha = effectiveAlpha },
    ) { open ->
        SearchTopBarCircleButton(
            icon = if (open) TimbreIcons.Close else TimbreIcons.Search,
            contentDescription =
                stringResource(
                    if (open) {
                        I18nRes.string.detail_cd_close_search
                    } else {
                        I18nRes.string.detail_cd_search
                    },
                ),
            isOnDarkHero = isOnDarkHero,
            onClick = if (open) onCloseSearch else onOpenSearch,
        )
    }
}

@Composable
private fun ExpandingSearchInputPill(
    query: String,
    placeholder: String,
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
            .collect { latest -> latestOnQueryChange(latest) }
    }

    LaunchedEffect(Unit) {
        yield()
        try {
            focusRequester.requestFocus()
        } catch (_: IllegalStateException) {
            // Focus target detached before animated pill finished expanding.
        }
    }

    Surface(
        shape = CircleShape,
        color = colorScheme.surface,
        border = BorderStroke(1.25.dp, colorScheme.onSurface.copy(alpha = 0.72f)),
        modifier = Modifier.fillMaxWidth().height(SearchPillHeight),
    ) {
        ExpandingSearchInputRow(
            textFieldState = textFieldState,
            interactionSource = interactionSource,
            placeholder = placeholder,
            focusRequester = focusRequester,
            onClear = {
                textFieldState.clearText()
                latestOnQueryChange("")
            },
        )
    }
}

@Composable
private fun ExpandingSearchInputRow(
    textFieldState: TextFieldState,
    interactionSource: MutableInteractionSource,
    placeholder: String,
    focusRequester: FocusRequester,
    onClear: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        PixelIcon(
            imageVector = TimbreIcons.Search,
            contentDescription = null,
            tint = colorScheme.onSurface,
            modifier = Modifier.size(18.dp),
        )
        BasicTextField(
            state = textFieldState,
            interactionSource = interactionSource,
            lineLimits = TextFieldLineLimits.SingleLine,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            textStyle = MaterialTheme.typography.bodyMedium.copy(color = colorScheme.onSurface),
            cursorBrush = SolidColor(colorScheme.primary),
            modifier = Modifier.weight(1f).focusRequester(focusRequester),
            decorator = { inner ->
                ExpandingSearchPlaceholderBox(
                    isEmpty = textFieldState.text.isEmpty(),
                    placeholder = placeholder,
                    innerTextField = inner,
                )
            },
        )
        if (textFieldState.text.isNotEmpty()) {
            PixelIcon(
                imageVector = TimbreIcons.Close,
                contentDescription = stringResource(I18nRes.string.common_cd_clear_search),
                tint = colorScheme.onSurfaceVariant,
                modifier =
                    Modifier.size(16.dp)
                        .clip(CircleShape)
                        .clickable(
                            role = Role.Button,
                            onClick = onClear,
                        ),
            )
        }
    }
}

@Composable
private fun ExpandingSearchPlaceholderBox(
    isEmpty: Boolean,
    placeholder: String,
    innerTextField: @Composable () -> Unit,
) {
    Box(modifier = Modifier.fillMaxWidth()) {
        if (isEmpty) {
            Text(
                text = placeholder,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
        innerTextField()
    }
}

@Composable
private fun SearchTopBarCircleButton(
    icon: ImageVector,
    contentDescription: String,
    isOnDarkHero: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconOffsetX: Dp = 0.dp,
) {
    val containerColor =
        if (isOnDarkHero) Color.Transparent else MaterialTheme.colorScheme.surfaceContainerHigh
    val contentColor = if (isOnDarkHero) Color.White else MaterialTheme.colorScheme.onSurface
    val border = if (isOnDarkHero) BorderStroke(1.dp, DarkHeroBorderColor) else null

    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = containerColor,
        contentColor = contentColor,
        border = border,
        modifier = modifier.size(SearchTopBarButtonSize),
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            PixelIcon(
                imageVector = icon,
                contentDescription = contentDescription,
                modifier = Modifier.size(20.dp).offset(x = iconOffsetX),
            )
        }
    }
}
