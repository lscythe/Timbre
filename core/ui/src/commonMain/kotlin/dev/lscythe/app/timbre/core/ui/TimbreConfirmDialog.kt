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

package dev.lscythe.app.timbre.core.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import dev.lscythe.app.timbre.core.designsystem.theme.LocalTimbreDarkTheme

private const val EMBLEM_GRID_SIZE = 5
private const val EMBLEM_ACCENT_ROW = 0
private const val EMBLEM_ACCENT_COL = 2
private const val EMBLEM_INACTIVE_ALPHA = 0.35f
private const val EMBLEM_DOT_RADIUS_FRACTION = 0.08f
private const val CONFIRM_LETTER_SPACING_SP = 0.8f

private val DialogShape = RoundedCornerShape(28.dp)
private val DialogContentPadding = 24.dp
private val DialogEmblemSize = 44.dp
private val DialogButtonShape = RoundedCornerShape(20.dp)
private val DialogButtonHorizontalPadding = 28.dp
private val DialogButtonVerticalPadding = 16.dp
private val DialogTitleTopSpacing = 18.dp
private val DialogBodyTopSpacing = 10.dp
private val DialogButtonTopSpacing = 24.dp

private val DialogEmblemActiveDots =
    setOf(
        1 to 0,
        1 to 1,
        1 to 3,
        1 to 4,
        2 to 0,
        2 to 4,
        3 to 0,
        3 to 4,
        4 to 1,
        4 to 2,
        4 to 3,
    )

@Composable
fun TimbreConfirmDialog(
    title: String,
    body: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val isDark = LocalTimbreDarkTheme.current
    val containerColor =
        if (isDark) colorScheme.surfaceContainerLow else colorScheme.surfaceContainerLowest

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = DialogShape,
            color = containerColor,
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(DialogContentPadding)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    DialogDotMatrixEmblem()
                    SheetCloseButton(onClick = onDismiss)
                }
                Spacer(modifier = Modifier.height(DialogTitleTopSpacing))
                Text(
                    text = title,
                    style =
                        MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(DialogBodyTopSpacing))
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyLarge,
                    color = colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(DialogButtonTopSpacing))
                Surface(
                    onClick = onConfirm,
                    shape = DialogButtonShape,
                    color = colorScheme.onSurface,
                    contentColor = colorScheme.surface,
                ) {
                    Text(
                        text = confirmLabel.uppercase(),
                        style =
                            MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = CONFIRM_LETTER_SPACING_SP.sp,
                            ),
                        modifier =
                            Modifier.padding(
                                horizontal = DialogButtonHorizontalPadding,
                                vertical = DialogButtonVerticalPadding,
                            ),
                    )
                }
            }
        }
    }
}

@Composable
private fun DialogDotMatrixEmblem(modifier: Modifier = Modifier) {
    val colorScheme = MaterialTheme.colorScheme
    val activeColor = colorScheme.onSurface
    val inactiveColor = colorScheme.onSurfaceVariant.copy(alpha = EMBLEM_INACTIVE_ALPHA)
    val accentColor = colorScheme.primary

    Canvas(modifier = modifier.size(DialogEmblemSize)) {
        val radius = size.minDimension * EMBLEM_DOT_RADIUS_FRACTION
        val span = size.minDimension - 2f * radius
        val step = span / (EMBLEM_GRID_SIZE - 1)
        for (row in 0 until EMBLEM_GRID_SIZE) {
            val cy = radius + row * step
            for (col in 0 until EMBLEM_GRID_SIZE) {
                val cx = radius + col * step
                val color =
                    when {
                        row == EMBLEM_ACCENT_ROW && col == EMBLEM_ACCENT_COL -> accentColor
                        row to col in DialogEmblemActiveDots -> activeColor
                        else -> inactiveColor
                    }
                drawCircle(color = color, radius = radius, center = Offset(cx, cy))
            }
        }
    }
}
