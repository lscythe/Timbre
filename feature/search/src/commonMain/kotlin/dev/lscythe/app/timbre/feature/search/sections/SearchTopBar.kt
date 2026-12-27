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

package dev.lscythe.app.timbre.feature.search.sections

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.lscythe.app.timbre.core.designsystem.component.PixelIcon
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.search_cd_back
import dev.lscythe.app.timbre.core.i18n.search_cd_clear
import dev.lscythe.app.timbre.core.i18n.search_cd_voice
import dev.lscythe.app.timbre.core.i18n.search_placeholder
import dev.lscythe.app.timbre.core.navigation.SharedTransitionHost
import dev.lscythe.app.timbre.core.navigation.sharedSearchBar
import dev.lscythe.app.timbre.core.resources.icons.ChevronLeft
import dev.lscythe.app.timbre.core.resources.icons.Close
import dev.lscythe.app.timbre.core.resources.icons.Mic
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import kotlinx.coroutines.flow.filter
import org.jetbrains.compose.resources.stringResource

private val SearchBarHeight = 56.dp
private val IconSize = 20.dp
private val ClearCircleSize = 40.dp
private val ClearIconSize = 16.dp

@Composable
private fun SyncSearchTextFieldState(
    textFieldState: TextFieldState,
    query: String,
    onQueryChange: (String) -> Unit,
) {
    val latestOnQueryChange by rememberUpdatedState(onQueryChange)
    val sync = remember(textFieldState) { SearchQuerySync(textFieldState.text.toString()) }
    SideEffect(sync, query) {
        if (sync.shouldReplaceText(query)) {
            textFieldState.setTextAndPlaceCursorAtEnd(query)
        }
    }
    LaunchedEffect(sync) {
        snapshotFlow { textFieldState.text.toString() }
            .filter(sync::shouldSend)
            .collect { text -> latestOnQueryChange(text) }
    }
}

@Composable
internal fun SearchTopBar(
    query: String,
    onBackClick: () -> Unit,
    onQueryChange: (String) -> Unit,
    onClearClick: () -> Unit,
    onSubmit: (String) -> Unit,
    onVoiceClick: () -> Unit,
    modifier: Modifier = Modifier,
    sharedTransitionHost: SharedTransitionHost? = null,
) {
    val colorScheme = MaterialTheme.colorScheme
    val borderStroke =
        if (query.isNotEmpty()) {
            BorderStroke(2.dp, colorScheme.onSurface)
        } else {
            BorderStroke(1.dp, colorScheme.outlineVariant)
        }

    val textFieldState = rememberTextFieldState(initialText = query)
    SyncSearchTextFieldState(
        textFieldState = textFieldState,
        query = query,
        onQueryChange = onQueryChange,
    )

    Surface(
        shape = CircleShape,
        color = searchCardSurfaceColor(),
        border = borderStroke,
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = SearchHorizontalPadding, vertical = 8.dp)
                .sharedSearchBar(sharedTransitionHost)
                .height(SearchBarHeight),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            IconButton(onClick = onBackClick) {
                PixelIcon(
                    imageVector = TimbreIcons.ChevronLeft,
                    contentDescription = stringResource(I18nRes.string.search_cd_back),
                    tint = colorScheme.onSurface,
                    modifier = Modifier.size(IconSize),
                )
            }
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (query.isEmpty()) {
                    Text(
                        text = stringResource(I18nRes.string.search_placeholder),
                        style = MaterialTheme.typography.bodyLarge,
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    state = textFieldState,
                    lineLimits = TextFieldLineLimits.SingleLine,
                    textStyle =
                        MaterialTheme.typography.bodyLarge.copy(color = colorScheme.onSurface),
                    cursorBrush = SolidColor(colorScheme.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    onKeyboardAction = { onSubmit(textFieldState.text.toString()) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            SearchFieldTrailingButton(
                hasQuery = query.isNotEmpty(),
                onClearClick = onClearClick,
                onVoiceClick = onVoiceClick,
            )
        }
    }
}

@Composable
private fun SearchFieldTrailingButton(
    hasQuery: Boolean,
    onClearClick: () -> Unit,
    onVoiceClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    if (hasQuery) {
        IconButton(onClick = onClearClick) {
            Box(
                modifier =
                    Modifier.size(ClearCircleSize)
                        .clip(CircleShape)
                        .background(colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center,
            ) {
                PixelIcon(
                    imageVector = TimbreIcons.Close,
                    contentDescription = stringResource(I18nRes.string.search_cd_clear),
                    tint = colorScheme.onSurface,
                    modifier = Modifier.size(ClearIconSize),
                )
            }
        }
    } else {
        IconButton(onClick = onVoiceClick) {
            PixelIcon(
                imageVector = TimbreIcons.Mic,
                contentDescription = stringResource(I18nRes.string.search_cd_voice),
                tint = colorScheme.onSurfaceVariant,
                modifier = Modifier.size(IconSize),
            )
        }
    }
}
