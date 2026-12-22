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

package dev.lscythe.app.timbre.core.designsystem.component.sheet

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.lscythe.app.timbre.core.designsystem.component.PixelIcon
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.common_cd_drag_handle
import dev.lscythe.app.timbre.core.resources.icons.SheetHandle
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import org.jetbrains.compose.resources.stringResource

private val SheetHandleWidth = 32.dp
private val SheetHandleHeight = 6.dp
private val SheetHandleVerticalPadding = 21.dp

@Composable
fun PixelSheetDragHandle(modifier: Modifier = Modifier) {
    PixelIcon(
        imageVector = TimbreIcons.SheetHandle,
        contentDescription = stringResource(I18nRes.string.common_cd_drag_handle),
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier =
            modifier
                .padding(vertical = SheetHandleVerticalPadding)
                .size(width = SheetHandleWidth, height = SheetHandleHeight),
    )
}
