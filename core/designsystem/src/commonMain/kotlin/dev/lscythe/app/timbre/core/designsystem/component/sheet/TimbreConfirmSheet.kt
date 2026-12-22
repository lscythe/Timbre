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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private const val SHEET_CONFIRM_LETTER_SPACING_SP = 0.8f

private val ConfirmSheetHorizontalPadding = 24.dp
private val ConfirmSheetBottomPadding = 24.dp
private val ConfirmSheetButtonShape = RoundedCornerShape(22.dp)
private val ConfirmSheetButtonHeight = 54.dp
private val ConfirmSheetContentSpacing = 16.dp
private val ConfirmSheetHeaderGap = 12.dp
private val ConfirmSheetButtonTopSpacing = 24.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimbreConfirmSheet(
    title: String,
    body: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    isDestructive: Boolean = false,
    headerContent: (@Composable () -> Unit)? = null,
) {
    val colorScheme = MaterialTheme.colorScheme
    TimbreBottomSheet(onDismissRequest = onDismiss, modifier = modifier) {
        Column(
            modifier =
                Modifier.fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(
                        start = ConfirmSheetHorizontalPadding,
                        end = ConfirmSheetHorizontalPadding,
                        bottom = ConfirmSheetBottomPadding,
                    ),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ConfirmSheetHeaderGap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title.uppercase(),
                    style = MaterialTheme.typography.titleLarge,
                    color = colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                SheetCloseButton(onClick = onDismiss)
            }
            if (headerContent != null) {
                Spacer(modifier = Modifier.height(ConfirmSheetContentSpacing))
                headerContent()
            }
            Spacer(modifier = Modifier.height(ConfirmSheetContentSpacing))
            Text(
                text = body,
                style = MaterialTheme.typography.bodyLarge,
                color = colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(ConfirmSheetButtonTopSpacing))
            ConfirmSheetButton(
                label = confirmLabel,
                isDestructive = isDestructive,
                onClick = onConfirm,
            )
        }
    }
}

@Composable
private fun ConfirmSheetButton(
    label: String,
    isDestructive: Boolean,
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = ConfirmSheetButtonShape,
        color = if (isDestructive) colorScheme.error else colorScheme.onSurface,
        contentColor = if (isDestructive) colorScheme.onError else colorScheme.surface,
        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = ConfirmSheetButtonHeight),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
        ) {
            Text(
                text = label.uppercase(),
                style =
                    MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = SHEET_CONFIRM_LETTER_SPACING_SP.sp,
                    ),
            )
        }
    }
}
