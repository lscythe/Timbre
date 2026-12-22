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

package dev.lscythe.app.timbre.core.ui.track

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.lscythe.app.timbre.core.designsystem.component.PixelIcon
import dev.lscythe.app.timbre.core.resources.icons.PlayFilled
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons

private val QuickPlayContainerColor = Color(0xE6141418)
private val QuickPlayBorderColor = Color(0x2EFFFFFF)
private val QuickPlayOpticalOffsetX = 1.dp

@Composable
fun AlbumQuickPlayButton(
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    iconSize: Dp = 15.dp,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = QuickPlayContainerColor,
        contentColor = Color.White,
        border = BorderStroke(1.dp, QuickPlayBorderColor),
        shadowElevation = 4.dp,
        modifier = modifier.size(size),
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            PixelIcon(
                imageVector = TimbreIcons.PlayFilled,
                contentDescription = contentDescription,
                tint = Color.White,
                modifier = Modifier.size(iconSize).offset(x = QuickPlayOpticalOffsetX),
            )
        }
    }
}
