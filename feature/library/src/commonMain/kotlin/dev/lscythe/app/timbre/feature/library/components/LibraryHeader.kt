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

package dev.lscythe.app.timbre.feature.library.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.designsystem.component.PixelIcon
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.common_cd_clear_search
import dev.lscythe.app.timbre.core.i18n.library_cd_close_search
import dev.lscythe.app.timbre.core.i18n.library_cd_history
import dev.lscythe.app.timbre.core.i18n.library_cd_search
import dev.lscythe.app.timbre.core.i18n.library_header_eyebrow
import dev.lscythe.app.timbre.core.i18n.library_header_title
import dev.lscythe.app.timbre.core.i18n.library_search_placeholder
import dev.lscythe.app.timbre.core.resources.icons.Clock
import dev.lscythe.app.timbre.core.resources.icons.Close
import dev.lscythe.app.timbre.core.resources.icons.Search
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import kotlinx.coroutines.flow.drop
import org.jetbrains.compose.resources.stringResource

private val HeaderButtonSize = 44.dp
private val HeaderIconSize = 20.dp
private val HeaderHorizontalPadding = 16.dp

@Composable
internal fun LibraryTopHeader(
    isSearchExpanded: Boolean,
    onToggleSearch: () -> Unit,
    onOpenHistory: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(
                    start = HeaderHorizontalPadding,
                    end = HeaderHorizontalPadding,
                    top = 12.dp,
                    bottom = 10.dp,
                ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = stringResource(I18nRes.string.library_header_eyebrow),
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
            Text(
                text = stringResource(I18nRes.string.library_header_title),
                style = MaterialTheme.typography.displayMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
        CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HeaderCircleButton(
                    icon = TimbreIcons.Clock,
                    contentDescription = stringResource(I18nRes.string.library_cd_history),
                    onClick = onOpenHistory,
                )
                HeaderCircleButton(
                    icon = if (isSearchExpanded) TimbreIcons.Close else TimbreIcons.Search,
                    contentDescription =
                        stringResource(
                            if (isSearchExpanded) {
                                I18nRes.string.library_cd_close_search
                            } else {
                                I18nRes.string.library_cd_search
                            },
                        ),
                    onClick = onToggleSearch,
                )
            }
        }
    }
}

@Composable
private fun HeaderCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.size(HeaderButtonSize),
    ) {
        Box(contentAlignment = Alignment.Center) {
            PixelIcon(
                imageVector = icon,
                contentDescription = contentDescription,
                modifier = Modifier.size(HeaderIconSize),
            )
        }
    }
}

@Composable
internal fun LibraryInlineSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val textFieldState = rememberTextFieldState(initialText = query)
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val latestOnQueryChange by rememberUpdatedState(onQueryChange)
    val colorScheme = MaterialTheme.colorScheme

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

    Surface(
        shape = CircleShape,
        color = colorScheme.surface,
        border = BorderStroke(1.25.dp, colorScheme.onSurface.copy(alpha = 0.65f)),
        modifier = modifier.height(46.dp),
    ) {
        LibrarySearchFieldRow(
            textFieldState = textFieldState,
            interactionSource = interactionSource,
            onClear = {
                textFieldState.clearText()
                latestOnQueryChange("")
            },
        )
    }
}

@Composable
private fun LibrarySearchFieldRow(
    textFieldState: TextFieldState,
    interactionSource: MutableInteractionSource,
    onClear: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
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
            textStyle = MaterialTheme.typography.bodyMedium.copy(color = colorScheme.onSurface),
            cursorBrush = SolidColor(colorScheme.primary),
            modifier = Modifier.weight(1f),
            decorator = { inner ->
                LibrarySearchPlaceholderBox(
                    isEmpty = textFieldState.text.isEmpty(),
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
                    Modifier.size(18.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClick = onClear),
            )
        }
    }
}

@Composable
private fun LibrarySearchPlaceholderBox(
    isEmpty: Boolean,
    innerTextField: @Composable () -> Unit,
) {
    Box(modifier = Modifier.fillMaxWidth()) {
        if (isEmpty) {
            Text(
                text = stringResource(I18nRes.string.library_search_placeholder),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
        innerTextField()
    }
}
